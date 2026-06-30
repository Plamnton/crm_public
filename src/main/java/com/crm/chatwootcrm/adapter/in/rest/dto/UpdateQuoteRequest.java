package com.crm.chatwootcrm.adapter.in.rest.dto;

import com.crm.chatwootcrm.domain.model.LeadClassification;
import com.crm.chatwootcrm.domain.model.LeadPriority;
import com.crm.chatwootcrm.domain.model.LeadStatus;
import com.crm.chatwootcrm.domain.model.UrgencyLevel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.math.BigDecimal;
import java.util.List;

public record UpdateQuoteRequest(
        @NotBlank String customerName,
        String customerPhone,
        String customerEmail,
        @NotBlank String productName,
        String projectType,
        String location,
        Integer squareMeters,
        BigDecimal freight,
        String notes,
        @NotEmpty List<@Valid QuoteLineItemRequest> items,
        BigDecimal discount,
        String currency,
        LeadStatus status,
        UrgencyLevel urgency,
        LeadClassification classification,
        LeadPriority priority
) {
}
