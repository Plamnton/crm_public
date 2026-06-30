package com.crm.chatwootcrm.adapter.out.twilio;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "twilio")
public record TwilioProperties(
        boolean enabled,
        String accountSid,
        String authToken,
        String whatsappFrom,
        String defaultCountryCode,
        String apiBaseUrl
) {
}
