package com.crm.chatwootcrm.application.port.out;

import com.crm.chatwootcrm.domain.model.Lead;
import com.crm.chatwootcrm.domain.util.PhoneNumberNormalizer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeadRepository {

    Lead save(Lead lead);

    Optional<Lead> findById(UUID leadId);

    Optional<Lead> findByConversation(long accountId, long conversationId);

    default Optional<Lead> findByCustomerPhone(String phone) {
        String normalizedPhone = PhoneNumberNormalizer.normalize(phone);
        if (normalizedPhone == null) {
            return Optional.empty();
        }
        return findAll().stream()
                .filter(lead -> normalizedPhone.equals(PhoneNumberNormalizer.normalize(lead.quote().customerPhone())))
                .findFirst();
    }

    List<Lead> findAll();

    void deleteById(UUID leadId);
}
