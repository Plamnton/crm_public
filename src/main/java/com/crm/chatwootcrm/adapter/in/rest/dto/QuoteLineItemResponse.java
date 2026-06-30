package com.crm.chatwootcrm.adapter.in.rest.dto;

import java.math.BigDecimal;

public record QuoteLineItemResponse(
        String description,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal
) {
}
