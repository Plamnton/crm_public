package com.crm.chatwootcrm.adapter.in.rest;

import com.crm.chatwootcrm.adapter.in.rest.dto.LeadResponse;
import com.crm.chatwootcrm.adapter.in.rest.dto.UpdateQuoteRequest;
import com.crm.chatwootcrm.application.port.in.LeadManagementUseCase;
import com.crm.chatwootcrm.domain.model.Lead;
import com.crm.chatwootcrm.domain.model.AppUser;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.NO_CONTENT;

/**
 * API REST del panel de leads.
 *
 * <p>Es la fachada HTTP del trabajo comercial diario: listar, ver, editar,
 * responder, asignar y descargar PDFs.
 */
@RestController
@RequestMapping("/api/v1/leads")
public class LeadController {

    private final LeadManagementUseCase leadManagementUseCase;
    private final CurrentUserResolver currentUserResolver;

    public LeadController(LeadManagementUseCase leadManagementUseCase, CurrentUserResolver currentUserResolver) {
        this.leadManagementUseCase = leadManagementUseCase;
        this.currentUserResolver = currentUserResolver;
    }

    @GetMapping
    public List<LeadResponse> list(Principal principal) {
        AppUser currentUser = currentUserResolver.require(principal);
        return leadManagementUseCase.list(currentUser).stream()
                .map(LeadMapper::toResponse)
                .toList();
    }

    @GetMapping("/{leadId}")
    public LeadResponse get(@PathVariable UUID leadId, Principal principal) {
        AppUser currentUser = currentUserResolver.require(principal);
        return leadManagementUseCase.get(leadId, currentUser)
                .map(LeadMapper::toResponse)
                .orElseThrow(() -> new LeadNotFoundException(leadId));
    }

    @PutMapping("/{leadId}/quote")
    public LeadResponse updateQuote(@PathVariable UUID leadId, @Valid @RequestBody UpdateQuoteRequest request, Principal principal) {
        AppUser currentUser = currentUserResolver.require(principal);
        // Si algunos campos de clasificación no vienen, se completan con
        // defaults seguros para no dejar el lead inconsistente.
        Lead lead = leadManagementUseCase.updateQuote(
                leadId,
                currentUser,
                LeadMapper.toQuote(request),
                request.status() == null ? com.crm.chatwootcrm.domain.model.LeadStatus.PROPOSAL_READY : request.status(),
                request.urgency() == null ? com.crm.chatwootcrm.domain.model.UrgencyLevel.MEDIUM : request.urgency(),
                request.classification() == null ? com.crm.chatwootcrm.domain.model.LeadClassification.WARM : request.classification(),
                request.priority() == null ? com.crm.chatwootcrm.domain.model.LeadPriority.MEDIUM : request.priority()
        );
        return LeadMapper.toResponse(lead);
    }

    @PostMapping("/{leadId}/pdf/regenerate")
    public ResponseEntity<byte[]> regeneratePdf(@PathVariable UUID leadId, Principal principal) {
        AppUser currentUser = currentUserResolver.require(principal);
        Lead lead = leadManagementUseCase.get(leadId, currentUser).orElseThrow(() -> new LeadNotFoundException(leadId));
        byte[] pdf = leadManagementUseCase.regeneratePdf(leadId, currentUser);
        return pdfResponse(lead.pdfFileName(), pdf);
    }

    @GetMapping("/{leadId}/pdf")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable UUID leadId, Principal principal) {
        AppUser currentUser = currentUserResolver.require(principal);
        Lead lead = leadManagementUseCase.get(leadId, currentUser).orElseThrow(() -> new LeadNotFoundException(leadId));
        if (lead.pdfBytes() == null) {
            throw new IllegalStateException("PDF not generated for lead " + leadId);
        }
        return pdfResponse(lead.pdfFileName(), lead.pdfBytes());
    }

    @PostMapping("/{leadId}/claim")
    public LeadResponse claim(@PathVariable UUID leadId, Principal principal) {
        AppUser currentUser = currentUserResolver.require(principal);
        return LeadMapper.toResponse(leadManagementUseCase.claim(leadId, currentUser));
    }

    @PostMapping("/{leadId}/release")
    public LeadResponse release(@PathVariable UUID leadId, Principal principal) {
        AppUser currentUser = currentUserResolver.require(principal);
        return LeadMapper.toResponse(leadManagementUseCase.release(leadId, currentUser));
    }

    @PostMapping("/{leadId}/assign")
    public LeadResponse assign(@PathVariable UUID leadId, @RequestBody AssignLeadRequest request, Principal principal) {
        AppUser currentUser = currentUserResolver.require(principal);
        return LeadMapper.toResponse(leadManagementUseCase.assign(leadId, currentUser, request.assigneeUserId()));
    }

    @PostMapping("/{leadId}/reply")
    public LeadResponse reply(@PathVariable UUID leadId, @RequestBody ReplyLeadRequest request, Principal principal) {
        AppUser currentUser = currentUserResolver.require(principal);
        return LeadMapper.toResponse(leadManagementUseCase.reply(leadId, currentUser, request.content()));
    }

    @PostMapping("/{leadId}/pdf/send-to-chat")
    public LeadResponse sendPdfToChat(@PathVariable UUID leadId, Principal principal) {
        AppUser currentUser = currentUserResolver.require(principal);
        return LeadMapper.toResponse(leadManagementUseCase.sendPdfToChat(leadId, currentUser));
    }

    @DeleteMapping("/{leadId}")
    @ResponseStatus(NO_CONTENT)
    public void delete(@PathVariable UUID leadId, Principal principal) {
        AppUser currentUser = currentUserResolver.require(principal);
        leadManagementUseCase.delete(leadId, currentUser);
    }

    private ResponseEntity<byte[]> pdfResponse(String fileName, byte[] pdf) {
        // Se devuelve inline para que el navegador pueda abrirlo directamente en
        // una pestaña, en vez de forzar descarga obligatoria.
        return ResponseEntity.status(HttpStatus.OK)
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(fileName == null ? "quote.pdf" : fileName).build().toString())
                .body(pdf);
    }

    public record AssignLeadRequest(UUID assigneeUserId) {
    }

    public record ReplyLeadRequest(String content) {
    }
}
