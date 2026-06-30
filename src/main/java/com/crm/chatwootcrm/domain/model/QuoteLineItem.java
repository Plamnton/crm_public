package com.crm.chatwootcrm.domain.model;

import java.math.BigDecimal;
import java.util.Objects;

public record QuoteLineItem(
        String description,
        int quantity,
        BigDecimal unitPrice
) {

    public QuoteLineItem {
        Objects.requireNonNull(description, "description is required");
        Objects.requireNonNull(unitPrice, "unitPrice is required");
    }

    public BigDecimal subtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
