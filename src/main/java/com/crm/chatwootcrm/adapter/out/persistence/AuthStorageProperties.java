package com.crm.chatwootcrm.adapter.out.persistence;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.auth.storage")
public record AuthStorageProperties(
        String usersFile,
        String invitationsFile
) {
}
