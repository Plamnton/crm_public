package com.crm.chatwootcrm.adapter.in.rest;

import com.crm.chatwootcrm.adapter.in.rest.dto.LeadResponse;
import com.crm.chatwootcrm.adapter.in.rest.dto.UpdateQuoteRequest;
import com.crm.chatwootcrm.adapter.in.rest.dto.WebQuoteDetailsResponse;
import com.crm.chatwootcrm.domain.model.Lead;
import com.crm.chatwootcrm.domain.model.Quote;
import com.crm.chatwootcrm.domain.model.QuoteLineItem;
import org.springframework.stereotype.Component;

public class LeadMapper {

    private LeadMapper() {
    }

    public static LeadResponse toResponse(Lead lead) {
        return new LeadResponse(
                lead.id(),
                lead.chatwootAccountId(),
                lead.chatwootConversationId(),
                lead.quote().customerName(),
                lead.quote().customerPhone(),
                lead.quote().customerEmail(),
                lead.quote().productName(),
                lead.quote().projectType(),
                lead.quote().location(),
                lead.quote().squareMeters(),
                lead.quote().freight(),
                lead.quote().notes(),
                lead.quote().currency(),
                lead.quote().items().stream()
                        .map(item -> new com.crm.chatwootcrm.adapter.in.rest.dto.QuoteLineItemResponse(
                                item.description(),
                                item.quantity(),
                                item.unitPrice(),
                                item.subtotal()
                        ))
                        .toList(),
                lead.quote().subtotal(),
                lead.quote().discount(),
                lead.quote().total(),
                lead.status().name(),
                lead.urgency().name(),
                lead.classification().name(),
                lead.priority().name(),
                lead.sellerRole().name(),
                lead.assignedUserId() == null ? null : lead.assignedUserId().toString(),
                lead.assignedUserName(),
                lead.responded(),
                lead.conversationStatus(),
                lead.lastMessagePreview(),
                lead.labels(),
                lead.rawMessages(),
                lead.pdfFileName(),
                WebQuoteDetailsResponse.from(lead.webQuoteDetails()),
                lead.createdAt(),
                lead.updatedAt()
        );
    }

    public static Quote toQuote(UpdateQuoteRequest request) {
        return new Quote(
                request.customerName(),
                request.customerPhone(),
                request.customerEmail(),
                request.productName(),
                request.projectType(),
                request.location(),
                request.squareMeters(),
                request.freight(),
                request.notes(),
                request.items().stream()
                        .map(item -> new QuoteLineItem(item.description(), item.quantity(), item.unitPrice()))
                        .toList(),
                request.discount(),
                request.currency()
        );
    }
}
