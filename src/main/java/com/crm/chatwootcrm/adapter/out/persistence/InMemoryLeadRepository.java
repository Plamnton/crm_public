package com.crm.chatwootcrm.adapter.out.persistence;

import com.crm.chatwootcrm.application.port.out.LeadRepository;
import com.crm.chatwootcrm.domain.model.Lead;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
@ConditionalOnProperty(name = "app.persistence.mode", havingValue = "file", matchIfMissing = true)
public class InMemoryLeadRepository implements LeadRepository {

    private final ConcurrentMap<UUID, Lead> storage = new ConcurrentHashMap<>();

    @Override
    public Lead save(Lead lead) {
        storage.put(lead.id(), lead);
        return lead;
    }

    @Override
    public Optional<Lead> findById(UUID leadId) {
        return Optional.ofNullable(storage.get(leadId));
    }

    @Override
    public Optional<Lead> findByConversation(long accountId, long conversationId) {
        return storage.values().stream()
                .filter(lead -> lead.chatwootAccountId() == accountId && lead.chatwootConversationId() == conversationId)
                .findFirst();
    }

    @Override
    public List<Lead> findAll() {
        return storage.values().stream()
                .sorted(Comparator.comparing(Lead::updatedAt).reversed())
                .toList();
    }

    @Override
    public void deleteById(UUID leadId) {
        storage.remove(leadId);
    }
}
