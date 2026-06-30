package com.crm.chatwootcrm.application.port.out;

import com.crm.chatwootcrm.domain.model.ChatwootConversation;
import com.crm.chatwootcrm.domain.model.ParsedQuoteData;

public interface MessageParserPort {

    ParsedQuoteData parse(ChatwootConversation conversation);
}
