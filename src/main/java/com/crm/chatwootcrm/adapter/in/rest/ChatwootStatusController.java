package com.crm.chatwootcrm.adapter.in.rest;

import com.crm.chatwootcrm.adapter.out.chatwoot.ChatwootProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chatwoot")
public class ChatwootStatusController {

    private final ChatwootProperties chatwootProperties;

    public ChatwootStatusController(ChatwootProperties chatwootProperties) {
        this.chatwootProperties = chatwootProperties;
    }

    @GetMapping("/status")
    public ChatwootStatusResponse status() {
        return new ChatwootStatusResponse(chatwootProperties.enabled());
    }

    public record ChatwootStatusResponse(boolean enabled) {
    }
}
