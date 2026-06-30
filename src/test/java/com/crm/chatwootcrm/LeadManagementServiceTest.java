package com.crm.chatwootcrm;

import com.crm.chatwootcrm.application.port.out.ChatwootPort;
import com.crm.chatwootcrm.application.port.out.LeadMessagingPort;
import com.crm.chatwootcrm.application.port.out.LeadRepository;
import com.crm.chatwootcrm.application.port.out.PdfGeneratorPort;
import com.crm.chatwootcrm.application.port.out.UserRepository;
import com.crm.chatwootcrm.application.service.LeadManagementService;
import com.crm.chatwootcrm.domain.model.AppUser;
import com.crm.chatwootcrm.domain.model.ChatwootConversation;
import com.crm.chatwootcrm.domain.model.ChatwootConversationLink;
import com.crm.chatwootcrm.domain.model.Lead;
import com.crm.chatwootcrm.domain.model.LeadClassification;
import com.crm.chatwootcrm.domain.model.LeadPriority;
import com.crm.chatwootcrm.domain.model.LeadStatus;
import com.crm.chatwootcrm.domain.model.Quote;
import com.crm.chatwootcrm.domain.model.QuoteLineItem;
import com.crm.chatwootcrm.domain.model.SellerRole;
import com.crm.chatwootcrm.domain.model.UrgencyLevel;
import com.crm.chatwootcrm.domain.model.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LeadManagementServiceTest {

    private final InMemoryLeadRepository leadRepository = new InMemoryLeadRepository();
    private final InMemoryUserRepository userRepository = new InMemoryUserRepository();
    private final LeadManagementService service = new LeadManagementService(
            leadRepository,
            lead -> new byte[0],
            new NoOpChatwootPort(),
            new NoOpLeadMessagingPort(),
            userRepository
    );

    @Test
    void seniorCanTakeBackLeadAssignedToJunior() {
        AppUser senior = saveUser("Senior Uno", "senior@test.com", UserRole.SENIOR);
        AppUser junior = saveUser("Junior Uno", "junior@test.com", UserRole.JUNIOR);
        Lead lead = saveLeadAssignedTo(senior);

        service.assign(lead.id(), senior, junior.id());
        Lead reassignedLead = service.assign(lead.id(), senior, senior.id());

        assertEquals(senior.id(), reassignedLead.assignedUserId());
        assertEquals(SellerRole.SENIOR, reassignedLead.sellerRole());
    }

    @Test
    void seniorCannotAssignLeadToAnotherSenior() {
        AppUser currentSenior = saveUser("Senior Uno", "senior1@test.com", UserRole.SENIOR);
        AppUser otherSenior = saveUser("Senior Dos", "senior2@test.com", UserRole.SENIOR);
        Lead lead = saveLeadAssignedTo(currentSenior);

        assertThrows(AccessDeniedException.class, () -> service.assign(lead.id(), currentSenior, otherSenior.id()));
    }

    private AppUser saveUser(String fullName, String email, UserRole role) {
        AppUser user = AppUser.create(fullName, email, "hash", role);
        userRepository.save(user);
        return user;
    }

    private Lead saveLeadAssignedTo(AppUser user) {
        Lead lead = Lead.create(
                1L,
                1L,
                List.of("mensaje"),
                sampleQuote(),
                LeadStatus.NEW,
                UrgencyLevel.MEDIUM,
                LeadClassification.WARM,
                LeadPriority.MEDIUM,
                SellerRole.SENIOR,
                user.id(),
                user.fullName(),
                false,
                "open",
                "mensaje",
                Set.of("nuevo")
        );
        return leadRepository.save(lead);
    }

    private Quote sampleQuote() {
        return new Quote(
                "Cliente Demo",
                "+59899111222",
                "cliente@test.com",
                "Producto",
                "Proyecto",
                "Montevideo",
                10,
                BigDecimal.ZERO,
                "Notas",
                List.of(new QuoteLineItem("Item", 1, BigDecimal.TEN)),
                BigDecimal.ZERO,
                "USD"
        );
    }

    private static final class InMemoryLeadRepository implements LeadRepository {
        private final Map<UUID, Lead> leads = new LinkedHashMap<>();

        @Override
        public Lead save(Lead lead) {
            leads.put(lead.id(), lead);
            return lead;
        }

        @Override
        public Optional<Lead> findById(UUID leadId) {
            return Optional.ofNullable(leads.get(leadId));
        }

        @Override
        public Optional<Lead> findByConversation(long accountId, long conversationId) {
            return leads.values().stream()
                    .filter(lead -> lead.chatwootAccountId() == accountId && lead.chatwootConversationId() == conversationId)
                    .findFirst();
        }

        @Override
        public List<Lead> findAll() {
            return new ArrayList<>(leads.values());
        }

        @Override
        public void deleteById(UUID leadId) {
            leads.remove(leadId);
        }
    }

    private static final class InMemoryUserRepository implements UserRepository {
        private final Map<UUID, AppUser> users = new LinkedHashMap<>();

        @Override
        public AppUser save(AppUser user) {
            users.put(user.id(), user);
            return user;
        }

        @Override
        public Optional<AppUser> findByEmail(String email) {
            return users.values().stream()
                    .filter(user -> user.email().equalsIgnoreCase(email))
                    .findFirst();
        }

        @Override
        public Optional<AppUser> findById(UUID userId) {
            return Optional.ofNullable(users.get(userId));
        }

        @Override
        public List<AppUser> findAll() {
            return new ArrayList<>(users.values());
        }

        @Override
        public boolean existsAny() {
            return !users.isEmpty();
        }

        @Override
        public AppUser deactivate(UUID userId) {
            AppUser user = users.get(userId);
            if (user == null) {
                throw new IllegalArgumentException("User not found: " + userId);
            }
            AppUser deactivated = user.deactivate();
            users.put(userId, deactivated);
            return deactivated;
        }

        @Override
        public void deleteById(UUID userId) {
            users.remove(userId);
        }
    }

    private static final class NoOpChatwootPort implements ChatwootPort {
        @Override
        public ChatwootConversation fetchConversation(long accountId, long conversationId) {
            throw new UnsupportedOperationException("Not used in tests");
        }

        @Override
        public Optional<ChatwootConversationLink> createConversationForWebLead(String customerName, String customerPhone, String customerEmail, String summary) {
            return Optional.empty();
        }

        @Override
        public void syncLeadMetadata(Lead lead) {
            // no-op
        }

        @Override
        public void sendMessage(Lead lead, String content) {
            // no-op
        }

        @Override
        public void sendPdf(Lead lead, byte[] pdfBytes, String fileName, String caption) {
            // no-op
        }
    }

    private static final class NoOpLeadMessagingPort implements LeadMessagingPort {
        @Override
        public String channelName() {
            return "mock";
        }

        @Override
        public void sendMessage(Lead lead, String content) {
            // no-op
        }

        @Override
        public void sendPdf(Lead lead, byte[] pdfBytes, String fileName, String caption) {
            // no-op
        }
    }
}
