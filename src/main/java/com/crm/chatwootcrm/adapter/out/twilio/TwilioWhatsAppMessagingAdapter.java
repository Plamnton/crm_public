package com.crm.chatwootcrm.adapter.out.twilio;

import com.crm.chatwootcrm.application.port.out.LeadMessagingPort;
import com.crm.chatwootcrm.domain.model.Lead;
import com.crm.chatwootcrm.domain.util.PhoneNumberNormalizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

@Component
@ConditionalOnProperty(name = "app.messaging.provider", havingValue = "twilio")
public class TwilioWhatsAppMessagingAdapter implements LeadMessagingPort {

    private final RestTemplate restTemplate;
    private final TwilioProperties properties;
    private final String publicBaseUrl;

    public TwilioWhatsAppMessagingAdapter(
            RestTemplateBuilder restTemplateBuilder,
            TwilioProperties properties,
            @Value("${app.public-base-url:}") String publicBaseUrl
    ) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(10))
                .setReadTimeout(Duration.ofSeconds(20))
                .build();
        this.properties = properties;
        this.publicBaseUrl = publicBaseUrl;
    }

    @Override
    public String channelName() {
        return "Twilio WhatsApp";
    }

    @Override
    public void sendMessage(Lead lead, String content) {
        if (!properties.enabled()) {
            throw new IllegalStateException(
                    "El canal activo es Twilio, pero TWILIO_ENABLED está apagado. " +
                            "Revisá la configuración del servicio en producción."
            );
        }
        if (!StringUtils.hasText(properties.accountSid())
                || !StringUtils.hasText(properties.authToken())
                || !StringUtils.hasText(properties.whatsappFrom())) {
            throw new IllegalStateException(
                    "El canal activo es Twilio, pero faltan credenciales o el remitente de WhatsApp. " +
                            "Verificá TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN y TWILIO_WHATSAPP_FROM."
            );
        }
        String to = formatWhatsAppDestination(lead.quote().customerPhone());
        if (!StringUtils.hasText(to)) {
            throw new IllegalStateException(
                    "No se pudo normalizar el teléfono del lead para enviar por Twilio. " +
                            "Valor recibido: " + lead.quote().customerPhone()
            );
        }

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("From", properties.whatsappFrom());
        body.add("To", to);
        body.add("Body", content);
        postMessage(body);
    }

    @Override
    public void sendPdf(Lead lead, byte[] pdfBytes, String fileName, String caption) {
        if (!properties.enabled()) {
            throw new IllegalStateException(
                    "El canal activo es Twilio, pero TWILIO_ENABLED está apagado. " +
                            "Revisá la configuración del servicio en producción."
            );
        }
        if (!StringUtils.hasText(properties.accountSid())
                || !StringUtils.hasText(properties.authToken())
                || !StringUtils.hasText(properties.whatsappFrom())) {
            throw new IllegalStateException(
                    "El canal activo es Twilio, pero faltan credenciales o el remitente de WhatsApp. " +
                            "Verificá TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN y TWILIO_WHATSAPP_FROM."
            );
        }
        if (!StringUtils.hasText(publicBaseUrl)) {
            throw new IllegalStateException(
                    "Falta APP_PUBLIC_BASE_URL para construir la URL pública del PDF que Twilio necesita."
            );
        }

        String to = formatWhatsAppDestination(lead.quote().customerPhone());
        if (!StringUtils.hasText(to)) {
            throw new IllegalStateException(
                    "No se pudo normalizar el teléfono del lead para enviar el PDF por Twilio. " +
                            "Valor recibido: " + lead.quote().customerPhone()
            );
        }

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("From", properties.whatsappFrom());
        body.add("To", to);
        body.add("Body", StringUtils.hasText(caption) ? caption.trim() : "Te comparto el presupuesto en PDF.");
        body.add("MediaUrl", publicPdfUrl(lead.id().toString()));
        postMessage(body);
    }

    private void postMessage(MultiValueMap<String, String> body) {
        try {
            restTemplate.postForEntity(
                    baseUrl() + "/2010-04-01/Accounts/" + properties.accountSid() + "/Messages.json",
                    new HttpEntity<>(body, headers()),
                    String.class
            );
        } catch (RestClientResponseException exception) {
            throw new IllegalStateException(
                    "Twilio rechazó el envío del mensaje. status=%s body=%s".formatted(
                            exception.getRawStatusCode(),
                            exception.getResponseBodyAsString()
                    ),
                    exception
            );
        } catch (Exception exception) {
            throw new IllegalStateException("No se pudo enviar el mensaje a Twilio: " + exception.getMessage(), exception);
        }
    }

    private HttpHeaders headers() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        String credentials = properties.accountSid() + ":" + properties.authToken();
        String basicAuth = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        headers.set(HttpHeaders.AUTHORIZATION, "Basic " + basicAuth);
        return headers;
    }

    private String baseUrl() {
        return StringUtils.hasText(properties.apiBaseUrl())
                ? properties.apiBaseUrl().trim()
                : "https://api.twilio.com";
    }

    private String publicPdfUrl(String leadId) {
        String normalizedBaseUrl = publicBaseUrl.trim().replaceAll("/+$", "");
        return normalizedBaseUrl + "/api/public/leads/" + leadId + "/pdf";
    }

    private String formatWhatsAppDestination(String phone) {
        if (!StringUtils.hasText(phone)) {
            return null;
        }
        String candidate = phone.trim();
        if (candidate.regionMatches(true, 0, "whatsapp:", 0, "whatsapp:".length())) {
            candidate = candidate.substring("whatsapp:".length());
        }
        String cleaned = candidate.replaceAll("[^\\d+]", "");
        if (cleaned.isBlank()) {
            return null;
        }

        String normalizedPhone;
        if (cleaned.startsWith("+")) {
            normalizedPhone = PhoneNumberNormalizer.normalize(cleaned);
        } else {
            String digits = cleaned.replaceAll("\\D", "");
            if (digits.isBlank()) {
                return null;
            }

            String defaultCountryCode = normalizeCountryCode(properties.defaultCountryCode());
            if (StringUtils.hasText(defaultCountryCode)) {
                digits = digits.replaceFirst("^0+", "");
                normalizedPhone = PhoneNumberNormalizer.normalize(defaultCountryCode + digits);
            } else {
                normalizedPhone = PhoneNumberNormalizer.normalize("+" + digits);
            }
        }

        if (!StringUtils.hasText(normalizedPhone) || !normalizedPhone.matches("^\\+[1-9]\\d{7,14}$")) {
            return null;
        }
        return "whatsapp:" + normalizedPhone;
    }

    private String normalizeCountryCode(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String normalized = value.trim().replaceAll("[^\\d+]", "");
        if (normalized.isBlank()) {
            return null;
        }
        if (!normalized.startsWith("+")) {
            normalized = "+" + normalized.replaceFirst("^0+", "");
        }
        return normalized;
    }
}
