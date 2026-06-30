package com.crm.chatwootcrm.application.port.out;

import com.crm.chatwootcrm.domain.model.Lead;

public interface LeadMessagingPort {

    String channelName();

    void sendMessage(Lead lead, String content);

    void sendPdf(Lead lead, byte[] pdfBytes, String fileName, String caption);
}
