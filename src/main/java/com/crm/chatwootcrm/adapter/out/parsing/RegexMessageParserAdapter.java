package com.crm.chatwootcrm.adapter.out.parsing;

import com.crm.chatwootcrm.application.port.out.MessageParserPort;
import com.crm.chatwootcrm.domain.model.ChatwootConversation;
import com.crm.chatwootcrm.domain.model.LeadClassification;
import com.crm.chatwootcrm.domain.model.LeadPriority;
import com.crm.chatwootcrm.domain.model.LeadStatus;
import com.crm.chatwootcrm.domain.model.ParsedQuoteData;
import com.crm.chatwootcrm.domain.model.Quote;
import com.crm.chatwootcrm.domain.model.QuoteLineItem;
import com.crm.chatwootcrm.domain.model.UrgencyLevel;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class RegexMessageParserAdapter implements MessageParserPort {

    private static final Pattern FIELD_PATTERN = Pattern.compile("(?im)^(nombre|cliente|email|correo|telefono|tel|celular|producto|servicio|tipo de proyecto|proyecto|ubicacion|ubicación|metros cuadrados|m2|mts2|cantidad|qty|precio|price|urgencia|prioridad|nivel de urgencia|notas|detalle|moneda|descuento|flete)\\s*[:=-]\\s*(.+)$");

    @Override
    public ParsedQuoteData parse(ChatwootConversation conversation) {
        List<String> inboundMessages = conversation.messages().stream()
                .filter(message -> message.inbound() && message.content() != null && !message.content().isBlank())
                .map(message -> message.content().trim())
                .toList();

        String customerName = firstNonBlank(extractField(inboundMessages, "nombre", "cliente"), conversation.contactName());
        String phone = firstNonBlank(extractField(inboundMessages, "telefono", "tel", "celular"), conversation.contactPhone());
        String email = extractField(inboundMessages, "email", "correo");
        String projectType = extractField(inboundMessages, "tipo de proyecto", "proyecto", "producto", "servicio");
        String location = extractField(inboundMessages, "ubicacion", "ubicación");
        Integer squareMeters = parseNullableInt(extractField(inboundMessages, "metros cuadrados", "m2", "mts2"));
        String productName = projectType;
        String notes = extractField(inboundMessages, "notas", "detalle");
        int quantity = parseInt(extractField(inboundMessages, "cantidad", "qty"), 1);
        BigDecimal price = parseDecimal(extractField(inboundMessages, "precio", "price"), BigDecimal.ZERO);
        BigDecimal discount = parseDecimal(extractField(inboundMessages, "descuento"), BigDecimal.ZERO);
        BigDecimal freight = parseDecimal(extractField(inboundMessages, "flete"), BigDecimal.ZERO);
        String currency = firstNonBlank(extractField(inboundMessages, "moneda"), "USD");

        UrgencyLevel urgency = parseUrgency(extractField(inboundMessages, "urgencia", "prioridad", "nivel de urgencia"));
        LeadPriority priority = switch (urgency) {
            case LOW -> LeadPriority.LOW;
            case MEDIUM -> LeadPriority.MEDIUM;
            case HIGH -> LeadPriority.HIGH;
            case CRITICAL -> LeadPriority.URGENT;
        };
        LeadClassification classification = switch (urgency) {
            case LOW -> LeadClassification.COLD;
            case MEDIUM -> LeadClassification.WARM;
            case HIGH, CRITICAL -> LeadClassification.HOT;
        };

        Set<String> labels = new LinkedHashSet<>(conversation.labels());
        labels.add("quote");
        labels.add("whatsapp");
        labels.add("urgency:" + urgency.name().toLowerCase(Locale.ROOT));
        if (productName != null && !productName.isBlank()) {
            labels.add("product:" + slug(productName));
        }

        Quote quote = new Quote(
                customerName == null ? "Cliente sin nombre" : customerName,
                phone,
                email,
                productName == null ? "Producto por definir" : productName,
                projectType,
                location,
                squareMeters,
                freight,
                notes,
                List.of(new QuoteLineItem(productName == null ? "Producto por definir" : productName, quantity, price)),
                discount,
                currency
        );

        return new ParsedQuoteData(
                quote,
                LeadStatus.PROPOSAL_READY,
                urgency,
                classification,
                priority,
                labels,
                new ArrayList<>(inboundMessages)
        );
    }

    private String extractField(List<String> messages, String... keys) {
        for (String message : messages) {
            Matcher matcher = FIELD_PATTERN.matcher(message);
            while (matcher.find()) {
                String candidateKey = matcher.group(1).toLowerCase(Locale.ROOT);
                for (String key : keys) {
                    if (candidateKey.equals(key)) {
                        return matcher.group(2).trim();
                    }
                }
            }
        }
        return null;
    }

    private UrgencyLevel parseUrgency(String value) {
        if (value == null) {
            return UrgencyLevel.MEDIUM;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "low", "baja" -> UrgencyLevel.LOW;
            case "high", "alta" -> UrgencyLevel.HIGH;
            case "critical", "critica", "crítica", "urgent", "urgente" -> UrgencyLevel.CRITICAL;
            default -> UrgencyLevel.MEDIUM;
        };
    }

    private int parseInt(String value, int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.replaceAll("[^0-9-]", ""));
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private Integer parseNullableInt(String value) {
        if (value == null) {
            return null;
        }
        try {
            String normalized = value.replaceAll("[^0-9-]", "");
            return normalized.isBlank() ? null : Integer.parseInt(normalized);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private BigDecimal parseDecimal(String value, BigDecimal fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            String normalized = value.replace(",", ".").replaceAll("[^0-9.\\-]", "");
            if (normalized.isBlank()) {
                return fallback;
            }
            return new BigDecimal(normalized);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private String firstNonBlank(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                return candidate;
            }
        }
        return null;
    }

    private String slug(String value) {
        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }
}
