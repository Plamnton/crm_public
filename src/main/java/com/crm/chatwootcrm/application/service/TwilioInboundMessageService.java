package com.crm.chatwootcrm.application.service;

import com.crm.chatwootcrm.application.port.out.LeadRepository;
import com.crm.chatwootcrm.domain.model.Lead;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class TwilioInboundMessageService {

    private final LeadRepository leadRepository;

    public TwilioInboundMessageService(LeadRepository leadRepository) {
        this.leadRepository = leadRepository;
    }

    public void registerInboundMessage(String fromPhone, String body) {
        if (!StringUtils.hasText(fromPhone) || !StringUtils.hasText(body)) {
            return;
        }
        Lead lead = leadRepository.findByCustomerPhone(fromPhone)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró un lead para el teléfono " + fromPhone));
        lead.registerCustomerMessage(body.trim());
        leadRepository.save(lead);
    }
}
