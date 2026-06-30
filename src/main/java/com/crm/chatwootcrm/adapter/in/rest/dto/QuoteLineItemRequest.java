package com.crm.chatwootcrm.adapter.in.rest.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record QuoteLineItemRequest(
        @NotBlank String description,
        @Min(1) int quantity,
        @NotNull BigDecimal unitPrice
) {
}
