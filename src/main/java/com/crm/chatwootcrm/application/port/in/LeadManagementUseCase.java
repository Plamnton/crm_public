package com.crm.chatwootcrm.application.port.in;

import com.crm.chatwootcrm.domain.model.Lead;
import com.crm.chatwootcrm.domain.model.LeadClassification;
import com.crm.chatwootcrm.domain.model.LeadPriority;
import com.crm.chatwootcrm.domain.model.LeadStatus;
import com.crm.chatwootcrm.domain.model.Quote;
import com.crm.chatwootcrm.domain.model.UrgencyLevel;
import com.crm.chatwootcrm.domain.model.AppUser;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeadManagementUseCase {

    List<Lead> list(AppUser currentUser);

    Optional<Lead> get(UUID leadId, AppUser currentUser);

    Lead updateQuote(UUID leadId, AppUser currentUser, Quote quote, LeadStatus status, UrgencyLevel urgency, LeadClassification classification, LeadPriority priority);

    byte[] regeneratePdf(UUID leadId, AppUser currentUser);

    Lead claim(UUID leadId, AppUser currentUser);

    Lead release(UUID leadId, AppUser currentUser);

    Lead assign(UUID leadId, AppUser currentUser, UUID assigneeUserId);

    Lead reply(UUID leadId, AppUser currentUser, String content);

    Lead sendPdfToChat(UUID leadId, AppUser currentUser);

    void delete(UUID leadId, AppUser currentUser);
}
