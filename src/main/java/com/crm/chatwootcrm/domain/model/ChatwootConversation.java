package com.crm.chatwootcrm.domain.model;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record ChatwootConversation(
        long accountId,
        long conversationId,
        String status,
        String contactName,
        String contactPhone,
        List<ChatwootMessage> messages,
        Set<String> labels,
        Map<String, Object> customAttributes
) {
}
