package com.crm.chatwootcrm.application.service;

import com.crm.chatwootcrm.application.port.in.ProcessConversationUseCase;
import com.crm.chatwootcrm.application.port.out.ChatwootPort;
import com.crm.chatwootcrm.application.port.out.LeadRepository;
import com.crm.chatwootcrm.application.port.out.MessageParserPort;
import com.crm.chatwootcrm.application.port.out.PdfGeneratorPort;
import com.crm.chatwootcrm.domain.model.ChatwootConversation;
import com.crm.chatwootcrm.domain.model.Lead;
import com.crm.chatwootcrm.domain.model.ParsedQuoteData;
import com.crm.chatwootcrm.domain.model.SellerRole;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/**
 * Caso de uso que convierte una conversación de Chatwoot en un lead CRM.
 *
 * <p>Este servicio resume un flujo completo:
 *
 * <ol>
 *   <li>Trae la conversación</li>
 *   <li>La parsea a datos estructurados</li>
 *   <li>Crea o actualiza el lead</li>
 *   <li>Genera PDF</li>
 *   <li>Sincroniza metadata de vuelta a Chatwoot</li>
 * </ol>
 */
@Service
public class ProcessConversationService implements ProcessConversationUseCase {

    private final ChatwootPort chatwootPort;
    private final LeadRepository leadRepository;
    private final MessageParserPort messageParserPort;
    private final PdfGeneratorPort pdfGeneratorPort;

    public ProcessConversationService(
            ChatwootPort chatwootPort,
            LeadRepository leadRepository,
            MessageParserPort messageParserPort,
            PdfGeneratorPort pdfGeneratorPort
    ) {
        this.chatwootPort = chatwootPort;
        this.leadRepository = leadRepository;
        this.messageParserPort = messageParserPort;
        this.pdfGeneratorPort = pdfGeneratorPort;
    }

    @Override
    public Lead process(long accountId, long conversationId) {
        ChatwootConversation conversation = chatwootPort.fetchConversation(accountId, conversationId);
        ParsedQuoteData parsed = messageParserPort.parse(conversation);
        // La transcripción queda normalizada para que el panel la muestre como
        // un historial simple de leer.
        List<String> transcript = conversation.messages().stream()
                .filter(message -> message.content() != null && !message.content().isBlank())
                .sorted(Comparator.comparing(message -> message.createdAt() == null ? java.time.Instant.EPOCH : message.createdAt()))
                .map(message -> (message.outbound() ? "Asesor: " : "Cliente: ") + message.content().trim())
                .toList();
        // "responded" indica si el último mensaje visible salió desde el lado
        // del asesor.
        boolean responded = conversation.messages().stream()
                .filter(message -> message.content() != null && !message.content().isBlank())
                .max(Comparator.comparing(message -> message.createdAt() == null ? java.time.Instant.EPOCH : message.createdAt()))
                .map(message -> message.outbound())
                .orElse(false);
        String lastMessagePreview = conversation.messages().stream()
                .filter(message -> message.content() != null && !message.content().isBlank())
                .max(Comparator.comparing(message -> message.createdAt() == null ? java.time.Instant.EPOCH : message.createdAt()))
                .map(message -> truncate(message.content()))
                .orElse("Sin mensajes");

        Lead lead = leadRepository.findByConversation(accountId, conversationId)
                .map(existing -> {
                    // Si ya existía, se refresca con la información más nueva.
                    existing.updateQuote(parsed.quote());
                    existing.updateClassification(parsed.status(), parsed.urgency(), parsed.classification(), parsed.priority());
                    existing.refreshConversationSnapshot(transcript, responded, conversation.status(), lastMessagePreview);
                    existing.replaceLabels(parsed.labels());
                    return existing;
                })
                .orElseGet(() -> Lead.create(
                        // Si no existía, nace como lead nuevo del CRM.
                        accountId,
                        conversationId,
                        transcript,
                        parsed.quote(),
                        parsed.status(),
                        parsed.urgency(),
                        parsed.classification(),
                        parsed.priority(),
                        SellerRole.JUNIOR,
                        null,
                        null,
                        responded,
                        conversation.status(),
                        lastMessagePreview,
                        parsed.labels()
                ));

        byte[] pdf = pdfGeneratorPort.generate(lead);
        lead.attachPdf("quote-" + lead.id() + ".pdf", pdf);
        leadRepository.save(lead);
        syncChatwootMetadataSafely(lead);
        return lead;
    }

    private void syncChatwootMetadataSafely(Lead lead) {
        try {
            chatwootPort.syncLeadMetadata(lead);
        } catch (RuntimeException ignored) {
            // Si se está procesando una conversación ya descargada, una caída
            // posterior de Chatwoot no debería impedir guardar el lead local.
        }
    }

    private String truncate(String value) {
        // Se usa para previews cortas dentro del panel.
        String normalized = value.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= 120) {
            return normalized;
        }
        return normalized.substring(0, 117) + "...";
    }
}
