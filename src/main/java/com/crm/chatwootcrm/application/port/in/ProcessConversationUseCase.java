package com.crm.chatwootcrm.application.port.in;

import com.crm.chatwootcrm.domain.model.Lead;

public interface ProcessConversationUseCase {

    Lead process(long accountId, long conversationId);
}
