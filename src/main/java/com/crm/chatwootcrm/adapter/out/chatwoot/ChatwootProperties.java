package com.crm.chatwootcrm.adapter.out.chatwoot;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "chatwoot")
public record ChatwootProperties(
        String baseUrl,
        String apiToken,
        boolean enabled,
        String inboxName,
        long accountId,
        long inboxId
) {
}
