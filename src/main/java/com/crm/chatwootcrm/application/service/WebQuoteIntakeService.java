package com.crm.chatwootcrm.application.service;

import com.crm.chatwootcrm.application.port.in.WebQuoteIntakeUseCase;
import com.crm.chatwootcrm.application.port.out.ChatwootPort;
import com.crm.chatwootcrm.application.port.out.LeadRepository;
import com.crm.chatwootcrm.application.port.out.PdfGeneratorPort;
import com.crm.chatwootcrm.domain.model.ChatwootConversation;
import com.crm.chatwootcrm.domain.model.ChatwootConversationLink;
import com.crm.chatwootcrm.domain.model.ChatwootMessage;
import com.crm.chatwootcrm.domain.model.Lead;
import com.crm.chatwootcrm.domain.model.LeadClassification;
import com.crm.chatwootcrm.domain.model.LeadPriority;
import com.crm.chatwootcrm.domain.model.LeadStatus;
import com.crm.chatwootcrm.domain.model.Quote;
import com.crm.chatwootcrm.domain.model.QuoteLineItem;
import com.crm.chatwootcrm.domain.model.SellerRole;
import com.crm.chatwootcrm.domain.model.UrgencyLevel;
import com.crm.chatwootcrm.domain.model.WebQuoteIntakeDetails;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Caso de uso para formularios web.
 *
 * <p>Toma una solicitud externa, la convierte en un lead interno y le adjunta
 * una cotización inicial estimativa.
 */
@Service
public class WebQuoteIntakeService implements WebQuoteIntakeUseCase {

    private final LeadRepository leadRepository;
    private final PdfGeneratorPort pdfGeneratorPort;
    private final ChatwootPort chatwootPort;

    public WebQuoteIntakeService(LeadRepository leadRepository, PdfGeneratorPort pdfGeneratorPort, ChatwootPort chatwootPort) {
        this.leadRepository = leadRepository;
        this.pdfGeneratorPort = pdfGeneratorPort;
        this.chatwootPort = chatwootPort;
    }

    @Override
    public Lead intake(
            String customerName,
            String customerPhone,
            Integer squareMeters,
            String location,
            String urgency,
            String installation,
            BigDecimal estimatedMinimumUsd,
            BigDecimal estimatedMaximumUsd,
            String rawMessage,
            WebQuoteIntakeDetails details
    ) {
        // El formulario web no llega con las mismas señales que Chatwoot, así
        // que este servicio infiere prioridad, clasificación y rol sugerido.
        UrgencyLevel urgencyLevel = mapUrgency(urgency);
        LeadPriority priority = mapPriority(urgencyLevel);
        SellerRole sellerRole = urgencyLevel == UrgencyLevel.HIGH || urgencyLevel == UrgencyLevel.CRITICAL
                ? SellerRole.SENIOR
                : SellerRole.JUNIOR;

        BigDecimal minimum = estimatedMinimumUsd == null ? BigDecimal.ZERO : estimatedMinimumUsd;
        BigDecimal maximum = estimatedMaximumUsd == null ? minimum : estimatedMaximumUsd;
        String normalizedInstallation = normalizeInstallation(installation);
        String normalizedLocation = StringUtils.hasText(location) ? location.trim() : "Sin ubicación";
        String normalizedMessage = StringUtils.hasText(rawMessage)
                ? rawMessage.trim()
                : null;

        String notes = buildNotes(squareMeters, normalizedLocation, urgencyLevel, normalizedInstallation, minimum, maximum, normalizedMessage);
        String messagePreview = StringUtils.hasText(normalizedMessage) ? normalizedMessage : "Solicitud desde formulario web";

        String productName = resolveProductName(normalizedMessage, details);
        ChatwootConversationLink chatwootLink = null;
        String chatwootError = null;
        try {
            chatwootLink = chatwootPort.createConversationForWebLead(
                    customerName,
                    customerPhone,
                    null,
                    messagePreview
            ).orElse(null);
        } catch (IllegalStateException exception) {
            chatwootError = exception.getMessage();
        }
        ChatwootConversation syncedConversation = fetchCreatedConversation(chatwootLink);

        Quote quote = new Quote(
                customerName,
                customerPhone,
                null,
                productName,
                null,
                normalizedLocation,
                squareMeters,
                BigDecimal.ZERO,
                notes,
                List.of(new QuoteLineItem("Estimación", 1, maximum)),
                BigDecimal.ZERO,
                "USD"
        );
        List<String> transcript = syncedConversation == null
                ? List.of("Cliente: " + messagePreview)
                : conversationTranscript(syncedConversation, messagePreview);
        boolean responded = syncedConversation != null && lastVisibleMessage(syncedConversation)
                .map(ChatwootMessage::outbound)
                .orElse(false);
        String conversationStatus = syncedConversation == null
                ? (chatwootLink == null ? "web_form" : chatwootLink.status())
                : syncedConversation.status();
        String lastMessagePreview = syncedConversation == null
                ? truncate(messagePreview)
                : lastVisibleMessage(syncedConversation)
                        .map(ChatwootMessage::content)
                        .filter(StringUtils::hasText)
                        .map(this::truncate)
                        .orElse(truncate(messagePreview));
        Set<String> labels = new java.util.LinkedHashSet<>();
        if (chatwootLink == null) {
            labels.add("web-form");
            labels.add("cotizacion");
        } else {
            labels.addAll(chatwootLink.labels());
        }
        if (syncedConversation != null) {
            labels.addAll(syncedConversation.labels());
        }
        if (chatwootError != null) {
            labels.add("chatwoot-error");
        }

        Lead lead = Lead.create(
                chatwootLink == null ? 0L : chatwootLink.accountId(),
                chatwootLink == null ? syntheticConversationId() : chatwootLink.conversationId(),
                transcript,
                quote,
                LeadStatus.NEW,
                urgencyLevel,
                mapClassification(urgencyLevel),
                priority,
                sellerRole,
                null,
                null,
                responded,
                conversationStatus,
                lastMessagePreview,
                labels
        );

        if (details != null) {
            lead.attachWebQuoteDetails(details);
        }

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
            // El intake web del CRM no debe depender de que Chatwoot esté
            // disponible para guardar el lead y generar el presupuesto.
        }
    }

    private ChatwootConversation fetchCreatedConversation(ChatwootConversationLink chatwootLink) {
        if (chatwootLink == null) {
            return null;
        }
        try {
            return chatwootPort.fetchConversation(chatwootLink.accountId(), chatwootLink.conversationId());
        } catch (Exception ignored) {
            return null;
        }
    }

    private List<String> conversationTranscript(ChatwootConversation conversation, String fallbackMessage) {
        List<String> transcript = conversation.messages().stream()
                .filter(message -> StringUtils.hasText(message.content()))
                .sorted(Comparator.comparing(message -> message.createdAt() == null ? Instant.EPOCH : message.createdAt()))
                .map(message -> (message.outbound() ? "Asesor: " : "Cliente: ") + message.content().trim())
                .toList();
        if (!transcript.isEmpty()) {
            return transcript;
        }
        return List.of("Cliente: " + fallbackMessage);
    }

    private Optional<ChatwootMessage> lastVisibleMessage(ChatwootConversation conversation) {
        return conversation.messages().stream()
                .filter(message -> StringUtils.hasText(message.content()))
                .max(Comparator.comparing(message -> message.createdAt() == null ? Instant.EPOCH : message.createdAt()));
    }

    private long syntheticConversationId() {
        // Se genera un id sintético porque acá no existe una conversación real
        // de Chatwoot asociada.
        return Math.max(1L, Instant.now().toEpochMilli());
    }

    private String resolveProductName(String rawMessage, WebQuoteIntakeDetails details) {
        if (details != null && StringUtils.hasText(details.tipoSolicitud())) {
            String normalized = details.tipoSolicitud().trim().toLowerCase();
            if (normalized.equals("cotizacion_isopanel")) {
                return "Cotización Isopanel";
            }
        }

        String lowerMessage = rawMessage == null ? "" : rawMessage.toLowerCase();
        if (lowerMessage.contains("cotizacion_isopanel") || lowerMessage.contains("isopanel")) {
            return "Cotización Isopanel";
        }
        return "Cotización web";
    }

    private UrgencyLevel mapUrgency(String urgency) {
        if (!StringUtils.hasText(urgency)) {
            return UrgencyLevel.MEDIUM;
        }
        String normalized = urgency.trim().toLowerCase();
        return switch (normalized) {
            case "critica", "crítica", "critico", "crítico", "critical", "urgente", "muy alta" -> UrgencyLevel.CRITICAL;
            case "alta", "high", "agil", "ágil" -> UrgencyLevel.HIGH;
            case "baja", "low" -> UrgencyLevel.LOW;
            case "normal", "media" -> UrgencyLevel.MEDIUM;
            default -> UrgencyLevel.MEDIUM;
        };
    }

    private LeadPriority mapPriority(UrgencyLevel urgencyLevel) {
        return switch (urgencyLevel) {
            case CRITICAL -> LeadPriority.URGENT;
            case HIGH -> LeadPriority.HIGH;
            case LOW -> LeadPriority.LOW;
            default -> LeadPriority.MEDIUM;
        };
    }

    private LeadClassification mapClassification(UrgencyLevel urgencyLevel) {
        return switch (urgencyLevel) {
            case CRITICAL -> LeadClassification.VIP;
            case HIGH -> LeadClassification.HOT;
            case LOW -> LeadClassification.COLD;
            default -> LeadClassification.WARM;
        };
    }

    private String buildNotes(
            Integer squareMeters,
            String location,
            UrgencyLevel urgency,
            String installation,
            BigDecimal minimum,
            BigDecimal maximum,
            String rawMessage
    ) {
        // Las notas reúnen en un bloque humano la información que llegó desde el
        // formulario para que el vendedor entienda el contexto rápido.
        StringBuilder builder = new StringBuilder();
        builder.append("Solicitud desde formulario web\n");
        if (squareMeters != null) {
            builder.append("Metros cuadrados: ").append(squareMeters).append("\n");
        }
        if (StringUtils.hasText(location)) {
            builder.append("Ubicación: ").append(location.trim()).append("\n");
        }
        builder.append("Urgencia: ").append(toLabel(urgency)).append("\n");
        builder.append("Instalación: ").append(installation).append("\n");
        builder.append("Estimación: USD ").append(minimum).append(" - USD ").append(maximum);
        return builder.toString();
    }

    private String normalizeInstallation(String installation) {
        if (!StringUtils.hasText(installation)) {
            return "Sin datos";
        }
        String normalized = installation.trim().toLowerCase();
        return switch (normalized) {
            case "si", "sí", "con" -> "Sí";
            case "no", "sin" -> "No";
            default -> installation.trim();
        };
    }

    private String toLabel(UrgencyLevel urgency) {
        return switch (urgency) {
            case LOW -> "Baja";
            case HIGH -> "Alta";
            case CRITICAL -> "Crítica";
            default -> "Media";
        };
    }

    private String truncate(String value) {
        String normalized = value.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= 120) {
            return normalized;
        }
        return normalized.substring(0, 117) + "...";
    }
}
