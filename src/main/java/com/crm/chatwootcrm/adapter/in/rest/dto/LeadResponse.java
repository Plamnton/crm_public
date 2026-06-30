package com.crm.chatwootcrm.adapter.in.rest.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record LeadResponse(
        UUID id,
        long chatwootAccountId,
        long chatwootConversationId,
        String customerName,
        String customerPhone,
        String customerEmail,
        String productName,
        String projectType,
        String location,
        Integer squareMeters,
        BigDecimal freight,
        String notes,
        String currency,
        List<QuoteLineItemResponse> items,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal total,
        String status,
        String urgency,
        String classification,
        String priority,
        String sellerRole,
        String assignedToUserId,
        String assignedToUserName,
        boolean responded,
        String conversationStatus,
        String lastMessagePreview,
        Set<String> labels,
        List<String> rawMessages,
        String pdfFileName,
        WebQuoteDetailsResponse webQuoteDetails,
        Instant createdAt,
        Instant updatedAt
) {
}
