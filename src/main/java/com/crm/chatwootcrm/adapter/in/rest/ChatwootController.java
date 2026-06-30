package com.crm.chatwootcrm.adapter.in.rest;

import com.crm.chatwootcrm.adapter.in.rest.dto.LeadResponse;
import com.crm.chatwootcrm.application.port.in.ProcessConversationUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chatwoot")
public class ChatwootController {

    private final ProcessConversationUseCase processConversationUseCase;

    public ChatwootController(ProcessConversationUseCase processConversationUseCase) {
        this.processConversationUseCase = processConversationUseCase;
    }

    @PostMapping("/accounts/{accountId}/conversations/{conversationId}/sync")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public LeadResponse syncConversation(@PathVariable long accountId, @PathVariable long conversationId) {
        return LeadMapper.toResponse(processConversationUseCase.process(accountId, conversationId));
    }

    @PostMapping("/webhooks/messages")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public LeadResponse syncFromWebhook(@RequestBody ChatwootWebhookRequest request) {
        return LeadMapper.toResponse(processConversationUseCase.process(request.accountId(), request.conversationId()));
    }

    public record ChatwootWebhookRequest(long accountId, long conversationId) {
    }
}
