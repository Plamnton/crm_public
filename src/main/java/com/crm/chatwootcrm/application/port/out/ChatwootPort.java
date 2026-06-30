package com.crm.chatwootcrm.application.port.out;

import com.crm.chatwootcrm.domain.model.ChatwootConversation;
import com.crm.chatwootcrm.domain.model.ChatwootConversationLink;
import com.crm.chatwootcrm.domain.model.Lead;

import java.util.Optional;

public interface ChatwootPort {

    ChatwootConversation fetchConversation(long accountId, long conversationId);

    Optional<ChatwootConversationLink> createConversationForWebLead(
            String customerName,
            String customerPhone,
            String customerEmail,
            String summary
    );

    void syncLeadMetadata(Lead lead);

    void sendMessage(Lead lead, String content);

    void sendPdf(Lead lead, byte[] pdfBytes, String fileName, String caption);
}
