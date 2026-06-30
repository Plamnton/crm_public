package com.crm.chatwootcrm.adapter.out.chatwoot;

import com.crm.chatwootcrm.application.port.out.ChatwootPort;
import com.crm.chatwootcrm.domain.model.ChatwootConversation;
import com.crm.chatwootcrm.domain.model.ChatwootConversationLink;
import com.crm.chatwootcrm.domain.model.ChatwootMessage;
import com.crm.chatwootcrm.domain.model.Lead;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
public class ChatwootRestAdapter implements ChatwootPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(ChatwootRestAdapter.class);

    private final RestTemplate restTemplate;
    private final ChatwootProperties properties;

    public ChatwootRestAdapter(RestTemplateBuilder restTemplateBuilder, ChatwootProperties properties) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(10))
                .setReadTimeout(Duration.ofSeconds(20))
                .build();
        this.properties = properties;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Optional<ChatwootConversationLink> createConversationForWebLead(
            String customerName,
            String customerPhone,
            String customerEmail,
            String summary
    ) {
        if (!supportsWebLeadConversationCreation()) {
            return Optional.empty();
        }

        try {
            String normalizedPhone = normalizePhoneNumberForChatwoot(customerPhone);
            Map<String, Object> contactRequest = new LinkedHashMap<>();
            contactRequest.put("inbox_id", properties.inboxId());
            contactRequest.put("name", customerName);
            contactRequest.put("phone_number", normalizedPhone);
            if (StringUtils.hasText(customerEmail)) {
                contactRequest.put("email", customerEmail);
            }
            contactRequest.put("identifier", normalizedIdentifier(normalizedPhone));
            contactRequest.put("additional_attributes", Map.of("source", "crm-web-lead"));

            ResponseEntity<Map> contactResponse = restTemplate.exchange(
                    properties.baseUrl() + "/api/v1/accounts/" + properties.accountId() + "/contacts",
                    HttpMethod.POST,
                    new HttpEntity<>(contactRequest, headers()),
                    Map.class
            );

            Map<String, Object> contactBody = contactResponse.getBody() == null ? Map.of() : contactResponse.getBody();
            long contactId = longValue(firstNonNull(contactBody.get("id"), firstPayloadValue(contactBody, "id")));
            if (contactId <= 0) {
                return Optional.empty();
            }

            String sourceId = stringValue(firstContactInboxValue(contactBody, "source_id"));
            if (!StringUtils.hasText(sourceId)) {
                sourceId = normalizedIdentifier(normalizedPhone);
            }

            Map<String, Object> conversationRequest = new LinkedHashMap<>();
            conversationRequest.put("source_id", sourceId);
            conversationRequest.put("inbox_id", properties.inboxId());
            conversationRequest.put("contact_id", contactId);
            conversationRequest.put("status", "open");
            conversationRequest.put("additional_attributes", Map.of("source", "crm-web-lead"));
            conversationRequest.put("custom_attributes", Map.of(
                    "origin", "crm-web-lead",
                    "lead_summary", truncate(summary)
            ));

            ResponseEntity<Map> conversationResponse = restTemplate.exchange(
                    properties.baseUrl() + "/api/v1/accounts/" + properties.accountId() + "/conversations",
                    HttpMethod.POST,
                    new HttpEntity<>(conversationRequest, headers()),
                    Map.class
            );

            Map<String, Object> conversationBody = conversationResponse.getBody() == null ? Map.of() : conversationResponse.getBody();
            long conversationId = longValue(conversationBody.get("id"));
            if (conversationId <= 0) {
                return Optional.empty();
            }

            sendInitialIncomingMessage(conversationId, summary);

            return Optional.of(new ChatwootConversationLink(
                    properties.accountId(),
                    conversationId,
                    firstNonBlank(stringValue(conversationBody.get("status")), "open"),
                    Set.of("crm-web")
            ));
        } catch (RestClientResponseException exception) {
            String message = String.format(
                    "Chatwoot rechazo la creacion del lead web. status=%s body=%s accountId=%s inboxId=%s baseUrl=%s",
                    exception.getRawStatusCode(),
                    truncateForError(exception.getResponseBodyAsString()),
                    properties.accountId(),
                    properties.inboxId(),
                    properties.baseUrl()
            );
            LOGGER.warn(message, exception);
            throw new IllegalStateException(message, exception);
        } catch (Exception exception) {
            String message = String.format(
                    "No se pudo crear una conversación de Chatwoot para el lead web. accountId=%s inboxId=%s baseUrl=%s errorType=%s cause=%s",
                    properties.accountId(),
                    properties.inboxId(),
                    properties.baseUrl(),
                    exception.getClass().getSimpleName(),
                    exception.getMessage()
            );
            LOGGER.warn(message, exception);
            throw new IllegalStateException(message, exception);
        }
    }

    private void sendInitialIncomingMessage(long conversationId, String summary) {
        String normalizedSummary = StringUtils.hasText(summary)
                ? summary.trim()
                : "Nueva solicitud desde formulario web";

        Map<String, Object> messageRequest = new LinkedHashMap<>();
        messageRequest.put("content", normalizedSummary);
        messageRequest.put("message_type", "incoming");
        messageRequest.put("private", false);

        restTemplate.exchange(
                properties.baseUrl() + "/api/v1/accounts/" + properties.accountId() + "/conversations/" + conversationId + "/messages",
                HttpMethod.POST,
                new HttpEntity<>(messageRequest, headers()),
                Map.class
        );
    }

    @Override
    @SuppressWarnings("unchecked")
    public ChatwootConversation fetchConversation(long accountId, long conversationId) {
        if (!properties.enabled()) {
            return mockConversation(accountId, conversationId);
        }

        ResponseEntity<Map> conversationResponse = restTemplate.exchange(
                properties.baseUrl() + "/api/v1/accounts/" + accountId + "/conversations/" + conversationId,
                HttpMethod.GET,
                new HttpEntity<>(headers()),
                Map.class
        );

        ResponseEntity<Map> messagesResponse = restTemplate.exchange(
                properties.baseUrl() + "/api/v1/accounts/" + accountId + "/conversations/" + conversationId + "/messages",
                HttpMethod.GET,
                new HttpEntity<>(headers()),
                Map.class
        );

        Map<String, Object> conversationBody = conversationResponse.getBody() == null ? Map.of() : conversationResponse.getBody();
        Map<String, Object> contactInbox = (Map<String, Object>) conversationBody.getOrDefault("meta", Map.of());
        String contactName = stringValue(conversationBody.get("contact_name"));
        String contactPhone = stringValue(conversationBody.get("phone_number"));
        Set<String> labels = new LinkedHashSet<>((List<String>) conversationBody.getOrDefault("labels", List.of()));
        Map<String, Object> customAttributes = new LinkedHashMap<>((Map<String, Object>) conversationBody.getOrDefault("custom_attributes", Map.of()));

        List<Map<String, Object>> payload = (List<Map<String, Object>>) messagesResponse.getBody().getOrDefault("payload", List.of());
        List<ChatwootMessage> messages = payload.stream()
                .map(this::toMessage)
                .toList();

        return new ChatwootConversation(
                accountId,
                conversationId,
                stringValue(conversationBody.get("status")),
                firstNonBlank(contactName, stringValue(contactInbox.get("sender_name"))),
                firstNonBlank(contactPhone, stringValue(contactInbox.get("phone_number"))),
                messages,
                labels,
                customAttributes
        );
    }

    @Override
    public void syncLeadMetadata(Lead lead) {
        if (!properties.enabled() || lead.chatwootAccountId() <= 0 || lead.chatwootConversationId() <= 0) {
            return;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("priority", lead.priority().name().toLowerCase());
        body.put("labels", new ArrayList<>(lead.labels()));

        Map<String, Object> customAttributes = new LinkedHashMap<>();
        customAttributes.put("lead_id", lead.id().toString());
        customAttributes.put("lead_status", lead.status().name());
        customAttributes.put("lead_urgency", lead.urgency().name());
        customAttributes.put("lead_classification", lead.classification().name());
        customAttributes.put("seller_role", lead.sellerRole().name());
        customAttributes.put("assigned_user_name", lead.assignedUserName());
        customAttributes.put("responded", lead.responded());
        customAttributes.put("quote_total", lead.quote().total());
        customAttributes.put("quote_currency", lead.quote().currency());
        customAttributes.put("project_type", lead.quote().projectType());
        customAttributes.put("square_meters", lead.quote().squareMeters());
        customAttributes.put("location", lead.quote().location());
        customAttributes.put("freight", lead.quote().freight());
        customAttributes.put("quote_pdf_file_name", lead.pdfFileName());
        body.put("custom_attributes", customAttributes);

        restTemplate.exchange(
                properties.baseUrl() + "/api/v1/accounts/" + lead.chatwootAccountId() + "/conversations/" + lead.chatwootConversationId(),
                HttpMethod.PUT,
                new HttpEntity<>(body, headers()),
                Void.class
        );
    }

    @Override
    public void sendMessage(Lead lead, String content) {
        if (!properties.enabled()) {
            throw new IllegalStateException(
                    "El canal activo es Chatwoot, pero CHATWOOT_ENABLED está apagado. " +
                            "Si querés enviar por WhatsApp directo, revisá APP_MESSAGING_PROVIDER=twilio en producción."
            );
        }
        if (lead.chatwootAccountId() <= 0 || lead.chatwootConversationId() <= 0) {
            throw new IllegalStateException(
                    "El canal activo es Chatwoot, pero este lead no tiene conversación válida de Chatwoot. " +
                            "Si este chat debería salir por WhatsApp directo, revisá APP_MESSAGING_PROVIDER=twilio."
            );
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("content", content);
        body.put("message_type", "outgoing");
        try {
            restTemplate.exchange(
                    properties.baseUrl() + "/api/v1/accounts/" + lead.chatwootAccountId() + "/conversations/" + lead.chatwootConversationId() + "/messages",
                    HttpMethod.POST,
                    new HttpEntity<>(body, headers()),
                    Void.class
            );
        } catch (RestClientResponseException exception) {
            String message = String.format(
                    "Chatwoot rechazo el envío del mensaje. status=%s body=%s accountId=%s conversationId=%s baseUrl=%s",
                    exception.getRawStatusCode(),
                    truncateForError(exception.getResponseBodyAsString()),
                    lead.chatwootAccountId(),
                    lead.chatwootConversationId(),
                    properties.baseUrl()
            );
            LOGGER.warn(message, exception);
            throw new IllegalStateException(message, exception);
        } catch (Exception exception) {
            String message = String.format(
                    "No se pudo enviar el mensaje a Chatwoot. accountId=%s conversationId=%s baseUrl=%s errorType=%s cause=%s",
                    lead.chatwootAccountId(),
                    lead.chatwootConversationId(),
                    properties.baseUrl(),
                    exception.getClass().getSimpleName(),
                    exception.getMessage()
            );
            LOGGER.warn(message, exception);
            throw new IllegalStateException(message, exception);
        }
    }

    @Override
    public void sendPdf(Lead lead, byte[] pdfBytes, String fileName, String caption) {
        if (!properties.enabled()) {
            throw new IllegalStateException(
                    "El canal activo es Chatwoot, pero CHATWOOT_ENABLED está apagado. " +
                            "Si querés enviar por WhatsApp directo, revisá APP_MESSAGING_PROVIDER=twilio en producción."
            );
        }
        if (lead.chatwootAccountId() <= 0 || lead.chatwootConversationId() <= 0) {
            throw new IllegalStateException(
                    "El canal activo es Chatwoot, pero este lead no tiene conversación válida de Chatwoot. " +
                            "Si este chat debería salir por WhatsApp directo, revisá APP_MESSAGING_PROVIDER=twilio."
            );
        }
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new IllegalStateException("No hay PDF generado para enviar a Chatwoot");
        }

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("content", StringUtils.hasText(caption) ? caption.trim() : "Te comparto el presupuesto en PDF.");
        body.add("message_type", "outgoing");
        body.add("file_type", "file");
        body.add("attachments[]", pdfResource(pdfBytes, fileName));

        try {
            restTemplate.exchange(
                    properties.baseUrl() + "/api/v1/accounts/" + lead.chatwootAccountId() + "/conversations/" + lead.chatwootConversationId() + "/messages",
                    HttpMethod.POST,
                    new HttpEntity<>(body, multipartHeaders()),
                    Void.class
            );
        } catch (RestClientResponseException exception) {
            String message = String.format(
                    "Chatwoot rechazo el envío del PDF. status=%s body=%s accountId=%s conversationId=%s baseUrl=%s",
                    exception.getRawStatusCode(),
                    truncateForError(exception.getResponseBodyAsString()),
                    lead.chatwootAccountId(),
                    lead.chatwootConversationId(),
                    properties.baseUrl()
            );
            LOGGER.warn(message, exception);
            throw new IllegalStateException(message, exception);
        } catch (Exception exception) {
            String message = String.format(
                    "No se pudo enviar el PDF a Chatwoot. accountId=%s conversationId=%s baseUrl=%s errorType=%s cause=%s",
                    lead.chatwootAccountId(),
                    lead.chatwootConversationId(),
                    properties.baseUrl(),
                    exception.getClass().getSimpleName(),
                    exception.getMessage()
            );
            LOGGER.warn(message, exception);
            throw new IllegalStateException(message, exception);
        }
    }

    private HttpHeaders headers() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (StringUtils.hasText(properties.apiToken())) {
            headers.set("api_access_token", properties.apiToken());
        }
        return headers;
    }

    private HttpHeaders multipartHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        if (StringUtils.hasText(properties.apiToken())) {
            headers.set("api_access_token", properties.apiToken());
        }
        return headers;
    }

    private boolean supportsWebLeadConversationCreation() {
        return properties.enabled()
                && StringUtils.hasText(properties.baseUrl())
                && StringUtils.hasText(properties.apiToken())
                && properties.accountId() > 0
                && properties.inboxId() > 0;
    }

    private Object firstPayloadValue(Map<String, Object> body, String key) {
        Object payload = body.get("payload");
        if (payload instanceof List<?> payloadList && !payloadList.isEmpty() && payloadList.get(0) instanceof Map<?, ?> firstPayload) {
            return firstPayload.get(key);
        }
        return null;
    }

    private Object firstContactInboxValue(Map<String, Object> body, String key) {
        Object inboxes = firstNonNull(body.get("contact_inboxes"), firstPayloadValue(body, "contact_inboxes"));
        if (inboxes instanceof List<?> inboxList && !inboxList.isEmpty() && inboxList.get(0) instanceof Map<?, ?> firstInbox) {
            return firstInbox.get(key);
        }
        return null;
    }

    private ChatwootMessage toMessage(Map<String, Object> raw) {
        long id = raw.get("id") == null ? 0L : Long.parseLong(raw.get("id").toString());
        String content = stringValue(raw.get("content"));
        String direction = raw.get("message_type") == null ? "incoming" : raw.get("message_type").toString();
        Instant createdAt = raw.get("created_at") == null
                ? Instant.now()
                : Instant.ofEpochSecond(Long.parseLong(raw.get("created_at").toString()));
        return new ChatwootMessage(id, content, direction, createdAt);
    }

    private ChatwootConversation mockConversation(long accountId, long conversationId) {
        Instant now = Instant.now();
        List<ChatwootMessage> messages = List.of(
                new ChatwootMessage(1L, "nombre: Cliente de ejemplo\ntelefono: +59800000000\nemail: cliente@ejemplo.test\nproducto: Seguro de auto\ncantidad: 1\nprecio: 1200\nurgencia: alta\nnotas: necesita cobertura completa", "incoming", now.minusSeconds(600)),
                new ChatwootMessage(2L, "Perfecto, en breve te envio el presupuesto.", "outgoing", now.minusSeconds(120))
        ).stream().sorted(Comparator.comparing(ChatwootMessage::createdAt)).toList();
        return new ChatwootConversation(
                accountId,
                conversationId,
                "open",
                "Cliente de ejemplo",
                "+59800000000",
                messages,
                Set.of("whatsapp", "nuevo"),
                Map.of("source", "mock-chatwoot")
        );
    }

    private String stringValue(Object value) {
        return value == null ? null : value.toString();
    }

    private long longValue(Object value) {
        if (value == null) {
            return 0L;
        }
        return Long.parseLong(value.toString());
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }

    private Object firstNonNull(Object... values) {
        for (Object value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private String normalizedIdentifier(String customerPhone) {
        String digits = customerPhone == null ? "" : customerPhone.replaceAll("[^0-9]", "");
        if (StringUtils.hasText(digits)) {
            return digits;
        }
        return UUID.randomUUID().toString();
    }

    private HttpEntity<ByteArrayResource> pdfResource(byte[] pdfBytes, String fileName) {
        ByteArrayResource resource = new ByteArrayResource(pdfBytes) {
            @Override
            public String getFilename() {
                return fileName == null ? "quote.pdf" : fileName;
            }
        };

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(resource.getFilename()).build());
        return new HttpEntity<>(resource, headers);
    }

    private String normalizePhoneNumberForChatwoot(String customerPhone) {
        String raw = customerPhone == null ? "" : customerPhone.trim();
        if (!StringUtils.hasText(raw)) {
            throw new IllegalStateException("Chatwoot requiere un phone_number en formato E.164 y el lead llegó sin teléfono");
        }

        if (raw.matches("^\\+[1-9][0-9]{7,14}$")) {
            return raw;
        }

        String digits = raw.replaceAll("[^0-9]", "");
        if (!StringUtils.hasText(digits)) {
            throw new IllegalStateException("Chatwoot requiere un phone_number en formato E.164 y el teléfono recibido no contiene dígitos válidos");
        }

        if (digits.startsWith("00") && digits.length() > 2) {
            String international = "+" + digits.substring(2);
            if (international.matches("^\\+[1-9][0-9]{7,14}$")) {
                return international;
            }
        }

        if (digits.length() >= 8 && digits.length() <= 15) {
            String withPlus = "+" + digits;
            if (withPlus.matches("^\\+[1-9][0-9]{7,14}$")) {
                return withPlus;
            }
        }

        throw new IllegalStateException(
                "Chatwoot requiere un phone_number en formato E.164. Valor recibido: " + raw
        );
    }

    private String truncate(String summary) {
        String normalized = summary == null ? "" : summary.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= 160) {
            return normalized;
        }
        return normalized.substring(0, 157) + "...";
    }

    private String truncateForError(String value) {
        String normalized = value == null ? "" : value.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= 400) {
            return normalized;
        }
        return normalized.substring(0, 397) + "...";
    }
}
