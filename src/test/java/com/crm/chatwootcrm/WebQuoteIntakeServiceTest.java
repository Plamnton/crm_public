package com.crm.chatwootcrm;

import com.crm.chatwootcrm.application.port.out.ChatwootPort;
import com.crm.chatwootcrm.application.port.out.LeadRepository;
import com.crm.chatwootcrm.application.service.WebQuoteIntakeService;
import com.crm.chatwootcrm.domain.model.ChatwootConversation;
import com.crm.chatwootcrm.domain.model.ChatwootConversationLink;
import com.crm.chatwootcrm.domain.model.Lead;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebQuoteIntakeServiceTest {

    @Test
    void shouldCreateLeadFromWebQuoteIntake() {
        InMemoryLeadRepository repository = new InMemoryLeadRepository();
        WebQuoteIntakeService service = new WebQuoteIntakeService(
                repository,
                lead -> "pdf".getBytes(StandardCharsets.UTF_8),
                new NoOpChatwootPort()
        );

        Lead lead = service.intake(
                "Ana Perez",
                "+59899111222",
                80,
                "Montevideo",
                "alta",
                "Instalacion interior",
                new BigDecimal("1000"),
                new BigDecimal("1500"),
                "Compra solicitada",
                null
        );

        assertEquals("Ana Perez", lead.quote().customerName());
        assertEquals("Montevideo", lead.quote().location());
        assertEquals("HIGH", lead.urgency().name());
        assertEquals("SENIOR", lead.sellerRole().name());
        assertEquals("web_form", lead.conversationStatus());
        assertNotNull(lead.pdfBytes());
        assertTrue(repository.findById(lead.id()).isPresent());
    }

    @Test
    void shouldLinkWebLeadToChatwootWhenConversationWasCreated() {
        InMemoryLeadRepository repository = new InMemoryLeadRepository();
        WebQuoteIntakeService service = new WebQuoteIntakeService(
                repository,
                lead -> "pdf".getBytes(StandardCharsets.UTF_8),
                new StubChatwootPort()
        );

        Lead lead = service.intake(
                "Ana Perez",
                "+59899111222",
                80,
                "Montevideo",
                "alta",
                "Instalacion interior",
                new BigDecimal("1000"),
                new BigDecimal("1500"),
                "Compra solicitada",
                null
        );

        assertEquals(7L, lead.chatwootAccountId());
        assertEquals(99L, lead.chatwootConversationId());
        assertEquals("open", lead.conversationStatus());
        assertTrue(lead.labels().contains("crm-web"));
    }

    private static final class InMemoryLeadRepository implements LeadRepository {
        private final List<Lead> leads = new ArrayList<>();

        @Override
        public Lead save(Lead lead) {
            leads.removeIf(existing -> existing.id().equals(lead.id()));
            leads.add(lead);
            return lead;
        }

        @Override
        public Optional<Lead> findById(UUID leadId) {
            return leads.stream().filter(lead -> lead.id().equals(leadId)).findFirst();
        }

        @Override
        public Optional<Lead> findByConversation(long accountId, long conversationId) {
            return leads.stream()
                    .filter(lead -> lead.chatwootAccountId() == accountId && lead.chatwootConversationId() == conversationId)
                    .findFirst();
        }

        @Override
        public List<Lead> findAll() {
            return leads.stream().sorted(Comparator.comparing(Lead::updatedAt).reversed()).toList();
        }

        @Override
        public void deleteById(UUID leadId) {
            leads.removeIf(lead -> lead.id().equals(leadId));
        }
    }

    private static class NoOpChatwootPort implements ChatwootPort {
        @Override
        public ChatwootConversation fetchConversation(long accountId, long conversationId) {
            return new ChatwootConversation(accountId, conversationId, "open", null, null, List.of(), Set.of(), Map.of());
        }

        @Override
        public Optional<ChatwootConversationLink> createConversationForWebLead(String customerName, String customerPhone, String customerEmail, String summary) {
            return Optional.empty();
        }

        @Override
        public void syncLeadMetadata(Lead lead) {
        }

        @Override
        public void sendMessage(Lead lead, String content) {
        }

        @Override
        public void sendPdf(Lead lead, byte[] pdfBytes, String fileName, String caption) {
        }
    }

    private static final class StubChatwootPort extends NoOpChatwootPort {
        @Override
        public Optional<ChatwootConversationLink> createConversationForWebLead(String customerName, String customerPhone, String customerEmail, String summary) {
            return Optional.of(new ChatwootConversationLink(7L, 99L, "open", Set.of("crm-web")));
        }
    }
}
