package com.crm.chatwootcrm.domain.model;

import java.time.Instant;

public record ChatwootMessage(
        long id,
        String content,
        String direction,
        Instant createdAt
) {

    public boolean inbound() {
        return "incoming".equalsIgnoreCase(direction)
                || "inbound".equalsIgnoreCase(direction)
                || "0".equals(direction);
    }

    public boolean outbound() {
        return "outgoing".equalsIgnoreCase(direction)
                || "outbound".equalsIgnoreCase(direction)
                || "1".equals(direction);
    }
}
