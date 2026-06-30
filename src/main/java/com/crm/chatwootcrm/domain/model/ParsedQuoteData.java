package com.crm.chatwootcrm.domain.model;

import java.util.List;
import java.util.Set;

public record ParsedQuoteData(
        Quote quote,
        LeadStatus status,
        UrgencyLevel urgency,
        LeadClassification classification,
        LeadPriority priority,
        Set<String> labels,
        List<String> rawMessages
) {
}
