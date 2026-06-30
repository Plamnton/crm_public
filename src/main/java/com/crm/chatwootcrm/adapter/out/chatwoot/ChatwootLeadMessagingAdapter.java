package com.crm.chatwootcrm.adapter.out.chatwoot;

import com.crm.chatwootcrm.application.port.out.ChatwootPort;
import com.crm.chatwootcrm.application.port.out.LeadMessagingPort;
import com.crm.chatwootcrm.domain.model.Lead;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.messaging.provider", havingValue = "chatwoot", matchIfMissing = true)
public class ChatwootLeadMessagingAdapter implements LeadMessagingPort {

    private final ChatwootPort chatwootPort;

    public ChatwootLeadMessagingAdapter(ChatwootPort chatwootPort) {
        this.chatwootPort = chatwootPort;
    }

    @Override
    public String channelName() {
        return "Chatwoot";
    }

    @Override
    public void sendMessage(Lead lead, String content) {
        chatwootPort.sendMessage(lead, content);
    }

    @Override
    public void sendPdf(Lead lead, byte[] pdfBytes, String fileName, String caption) {
        chatwootPort.sendPdf(lead, pdfBytes, fileName, caption);
    }
}
