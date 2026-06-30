package com.crm.chatwootcrm.adapter.in.rest;

import java.util.UUID;

public class LeadNotFoundException extends RuntimeException {

    public LeadNotFoundException(UUID leadId) {
        super("Lead not found: " + leadId);
    }
}
