package com.crm.chatwootcrm.adapter.in.rest;

import com.crm.chatwootcrm.application.service.TwilioInboundMessageService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/webhooks/twilio")
public class TwilioWebhookController {

    private final TwilioInboundMessageService twilioInboundMessageService;

    public TwilioWebhookController(TwilioInboundMessageService twilioInboundMessageService) {
        this.twilioInboundMessageService = twilioInboundMessageService;
    }

    @PostMapping(
            path = "/inbound",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_XML_VALUE
    )
    public ResponseEntity<String> inbound(
            @RequestParam(name = "From", required = false) String from,
            @RequestParam(name = "Body", required = false) String body
    ) {
        try {
            twilioInboundMessageService.registerInboundMessage(from, body);
        } catch (IllegalArgumentException ignored) {
            // Twilio hace retry si devolvemos error. Para este MVP preferimos
            // aceptar el webhook aunque todavía no exista un lead asociado.
        }
        return ResponseEntity.ok("<Response></Response>");
    }
}
