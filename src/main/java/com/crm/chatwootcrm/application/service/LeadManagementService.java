package com.crm.chatwootcrm.application.service;

import com.crm.chatwootcrm.application.port.in.LeadManagementUseCase;
import com.crm.chatwootcrm.application.port.out.ChatwootPort;
import com.crm.chatwootcrm.application.port.out.LeadMessagingPort;
import com.crm.chatwootcrm.application.port.out.LeadRepository;
import com.crm.chatwootcrm.application.port.out.UserRepository;
import com.crm.chatwootcrm.domain.model.AppUser;
import com.crm.chatwootcrm.application.port.out.PdfGeneratorPort;
import com.crm.chatwootcrm.domain.model.Lead;
import com.crm.chatwootcrm.domain.model.LeadClassification;
import com.crm.chatwootcrm.domain.model.LeadPriority;
import com.crm.chatwootcrm.domain.model.LeadStatus;
import com.crm.chatwootcrm.domain.model.Quote;
import com.crm.chatwootcrm.domain.model.SellerRole;
import com.crm.chatwootcrm.domain.model.UrgencyLevel;
import com.crm.chatwootcrm.domain.model.UserRole;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Caso de uso principal del panel comercial.
 *
 * <p>Desde acá se listan leads, se edita la cotización, se genera PDF, se toma
 * o libera un chat, se asigna a otra persona y se responde por Chatwoot.
 */
@Service
public class LeadManagementService implements LeadManagementUseCase {

    private final LeadRepository leadRepository;
    private final PdfGeneratorPort pdfGeneratorPort;
    private final ChatwootPort chatwootPort;
    private final LeadMessagingPort leadMessagingPort;
    private final UserRepository userRepository;

    public LeadManagementService(LeadRepository leadRepository, PdfGeneratorPort pdfGeneratorPort, ChatwootPort chatwootPort, LeadMessagingPort leadMessagingPort, UserRepository userRepository) {
        this.leadRepository = leadRepository;
        this.pdfGeneratorPort = pdfGeneratorPort;
        this.chatwootPort = chatwootPort;
        this.leadMessagingPort = leadMessagingPort;
        this.userRepository = userRepository;
    }

    @Override
    public List<Lead> list(AppUser currentUser) {
        // La visibilidad la decide el propio dominio según el rol del usuario.
        return leadRepository.findAll().stream()
                .filter(lead -> lead.isVisibleTo(currentUser))
                .toList();
    }

    @Override
    public Optional<Lead> get(UUID leadId, AppUser currentUser) {
        return leadRepository.findById(leadId)
                .filter(lead -> lead.isVisibleTo(currentUser));
    }

    @Override
    public Lead updateQuote(UUID leadId, AppUser currentUser, Quote quote, LeadStatus status, UrgencyLevel urgency, LeadClassification classification, LeadPriority priority) {
        Lead lead = getVisibleLead(leadId, currentUser);
        // Editar presupuesto también recalcula el PDF y la metadata asociada.
        lead.updateQuote(quote);
        lead.updateClassification(status, urgency, classification, priority);
        byte[] pdf = pdfGeneratorPort.generate(lead);
        lead.attachPdf("quote-" + lead.id() + ".pdf", pdf);
        leadRepository.save(lead);
        syncChatwootMetadataSafely(lead);
        return lead;
    }

    @Override
    public byte[] regeneratePdf(UUID leadId, AppUser currentUser) {
        Lead lead = getVisibleLead(leadId, currentUser);
        byte[] pdf = pdfGeneratorPort.generate(lead);
        lead.attachPdf("quote-" + lead.id() + ".pdf", pdf);
        leadRepository.save(lead);
        return pdf;
    }

    @Override
    public Lead claim(UUID leadId, AppUser currentUser) {
        Lead lead = getVisibleLead(leadId, currentUser);
        if (!lead.canBeClaimedBy(currentUser)) {
            throw new IllegalStateException("Lead cannot be claimed by current user");
        }
        lead.claim(currentUser.id(), currentUser.fullName(), toSellerRole(currentUser.role()));
        leadRepository.save(lead);
        syncChatwootMetadataSafely(lead);
        return lead;
    }

    @Override
    public Lead release(UUID leadId, AppUser currentUser) {
        Lead lead = getVisibleLead(leadId, currentUser);
        boolean isOwner = lead.assignedUserId() != null && lead.assignedUserId().equals(currentUser.id());
        if (currentUser.role() != UserRole.ADMIN && !isOwner) {
            throw new IllegalStateException("Only admin or current owner can release the lead");
        }
        lead.releaseToSharedPool();
        leadRepository.save(lead);
        syncChatwootMetadataSafely(lead);
        return lead;
    }

    @Override
    public Lead assign(UUID leadId, AppUser currentUser, UUID assigneeUserId) {
        // La asignación tiene reglas más finas porque senior y admin no tienen
        // el mismo alcance sobre la bandeja.
        if (currentUser.role() != UserRole.ADMIN && currentUser.role() != UserRole.SENIOR) {
            throw new org.springframework.security.access.AccessDeniedException("Solo admin o senior pueden asignar leads");
        }

        Lead lead = getVisibleLead(leadId, currentUser);
        if (currentUser.role() == UserRole.SENIOR) {
            boolean ownsLead = lead.assignedUserId() != null && lead.assignedUserId().equals(currentUser.id());
            boolean assignedToJunior = lead.assignedUserId() != null && lead.sellerRole() == SellerRole.JUNIOR;
            if (lead.assignedUserId() != null && !ownsLead && !assignedToJunior) {
                throw new org.springframework.security.access.AccessDeniedException("Un senior solo puede reasignar leads sin asignar, asignados a sí mismo o asignados a un junior");
            }
        }

        AppUser assignee = userRepository.findById(assigneeUserId)
                .orElseThrow(() -> new IllegalArgumentException("Assignee not found: " + assigneeUserId));

        if (currentUser.role() == UserRole.SENIOR
                && assignee.role() != UserRole.JUNIOR
                && assignee.role() != UserRole.SENIOR) {
            throw new org.springframework.security.access.AccessDeniedException("Un senior solo puede asignar leads a usuarios junior o reasignarlos a sí mismo");
        }
        if (currentUser.role() == UserRole.SENIOR
                && assignee.role() == UserRole.SENIOR
                && !assignee.id().equals(currentUser.id())) {
            throw new org.springframework.security.access.AccessDeniedException("Un senior no puede asignar leads a otro senior");
        }

        lead.claim(assignee.id(), assignee.fullName(), toSellerRole(assignee.role()));
        leadRepository.save(lead);
        syncChatwootMetadataSafely(lead);
        return lead;
    }

    @Override
    public Lead reply(UUID leadId, AppUser currentUser, String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Reply content is required");
        }
        Lead lead = getVisibleLead(leadId, currentUser);
        // Primero se manda a Chatwoot y luego se refleja localmente para que el
        // panel muestre la conversación actualizada.
        leadMessagingPort.sendMessage(lead, content.trim());
        lead.registerReply(currentUser.fullName(), content.trim());
        leadRepository.save(lead);
        syncChatwootMetadataSafely(lead);
        return lead;
    }

    @Override
    public Lead sendPdfToChat(UUID leadId, AppUser currentUser) {
        Lead lead = getVisibleLead(leadId, currentUser);
        if (lead.pdfBytes() == null) {
            byte[] pdf = pdfGeneratorPort.generate(lead);
            lead.attachPdf("quote-" + lead.id() + ".pdf", pdf);
            leadRepository.save(lead);
        }

        String caption = "Te comparto el presupuesto en PDF para que lo tengas a mano.";
        leadMessagingPort.sendPdf(
                lead,
                lead.pdfBytes(),
                lead.pdfFileName() == null ? "quote.pdf" : lead.pdfFileName(),
                caption
        );

        lead.registerPdfReply(
                currentUser.fullName(),
                lead.pdfFileName() == null ? "quote.pdf" : lead.pdfFileName(),
                caption
        );
        leadRepository.save(lead);
        syncChatwootMetadataSafely(lead);
        return lead;
    }

    private void syncChatwootMetadataSafely(Lead lead) {
        try {
            chatwootPort.syncLeadMetadata(lead);
        } catch (RuntimeException ignored) {
            // La salida principal del vendedor no debe romperse si falla una
            // sincronización secundaria de metadata con Chatwoot.
        }
    }

    private Lead getVisibleLead(UUID leadId, AppUser currentUser) {
        // Helper para centralizar la validación "existe y además este usuario
        // puede verlo".
        return get(leadId, currentUser)
                .orElseThrow(() -> new IllegalArgumentException("Lead not found or not accessible: " + leadId));
    }

    @Override
    public void delete(UUID leadId, AppUser currentUser) {
        if (currentUser.role() != UserRole.ADMIN) {
            throw new org.springframework.security.access.AccessDeniedException("Solo admin puede eliminar leads");
        }
        leadRepository.findById(leadId)
                .orElseThrow(() -> new IllegalArgumentException("Lead not found: " + leadId));
        leadRepository.deleteById(leadId);
    }

    private SellerRole toSellerRole(UserRole role) {
        return SellerRole.valueOf(role.name());
    }
}
