package com.crm.chatwootcrm;

import com.crm.chatwootcrm.application.port.out.LeadRepository;
import com.crm.chatwootcrm.application.port.out.UserInvitationRepository;
import com.crm.chatwootcrm.application.port.out.UserRepository;
import com.crm.chatwootcrm.application.service.AuthService;
import com.crm.chatwootcrm.domain.model.AppUser;
import com.crm.chatwootcrm.domain.model.UserInvitation;
import com.crm.chatwootcrm.domain.model.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest {

    private final InMemoryUserRepository userRepository = new InMemoryUserRepository();
    private final InMemoryInvitationRepository invitationRepository = new InMemoryInvitationRepository();
    private final InMemoryLeadRepository leadRepository = new InMemoryLeadRepository();
    private final AuthService authService = new AuthService(userRepository, invitationRepository, leadRepository, new BCryptPasswordEncoder());

    @Test
    void shouldRegisterAuthorizedUser() {
        AppUser admin = authService.register("Admin Uno", "admin@test.com", "password123");
        UserInvitation invitation = authService.createInvitation("nuevo@test.com", UserRole.JUNIOR, admin);

        AppUser registered = authService.register("Nuevo User", "nuevo@test.com", "password123");

        assertEquals("nuevo@test.com", registered.email());
        assertEquals(UserRole.JUNIOR, registered.role());
        assertTrue(invitationRepository.findByEmail("nuevo@test.com").orElseThrow().isUsed());
    }

    @Test
    void shouldReactivateInactiveUserWhenAuthorizedAgain() {
        AppUser admin = authService.register("Admin Uno", "admin@test.com", "password123");
        authService.createInvitation("nuevo@test.com", UserRole.JUNIOR, admin);
        AppUser firstUser = authService.register("Nuevo User", "nuevo@test.com", "password123");

        userRepository.deactivate(firstUser.id());

        UserInvitation secondInvitation = authService.createInvitation("nuevo@test.com", UserRole.SENIOR, admin);
        AppUser reactivated = authService.register("Nuevo Reactivado", "nuevo@test.com", "password123");

        assertEquals(firstUser.id(), reactivated.id());
        assertEquals(UserRole.SENIOR, reactivated.role());
        assertTrue(reactivated.active());
        assertTrue(secondInvitation.email().equals(reactivated.email()));
        assertTrue(invitationRepository.findByEmail("nuevo@test.com").orElseThrow().isUsed());
    }

    private static final class InMemoryUserRepository implements UserRepository {
        private final List<AppUser> users = new ArrayList<>();

        @Override
        public AppUser save(AppUser user) {
            users.removeIf(existing -> existing.id().equals(user.id()));
            users.add(user);
            return user;
        }

        @Override
        public Optional<AppUser> findByEmail(String email) {
            return users.stream()
                    .filter(user -> user.email().equalsIgnoreCase(email))
                    .findFirst();
        }

        @Override
        public Optional<AppUser> findById(UUID userId) {
            return users.stream()
                    .filter(user -> user.id().equals(userId))
                    .findFirst();
        }

        @Override
        public List<AppUser> findAll() {
            return new ArrayList<>(users);
        }

        @Override
        public boolean existsAny() {
            return !users.isEmpty();
        }

        @Override
        public AppUser deactivate(UUID userId) {
            AppUser user = findById(userId).orElseThrow();
            return save(user.deactivate());
        }

        @Override
        public void deleteById(UUID userId) {
            users.removeIf(user -> user.id().equals(userId));
        }
    }

    private static final class InMemoryLeadRepository implements LeadRepository {
        @Override
        public com.crm.chatwootcrm.domain.model.Lead save(com.crm.chatwootcrm.domain.model.Lead lead) {
            return lead;
        }

        @Override
        public Optional<com.crm.chatwootcrm.domain.model.Lead> findById(UUID leadId) {
            return Optional.empty();
        }

        @Override
        public Optional<com.crm.chatwootcrm.domain.model.Lead> findByConversation(long accountId, long conversationId) {
            return Optional.empty();
        }

        @Override
        public List<com.crm.chatwootcrm.domain.model.Lead> findAll() {
            return List.of();
        }

        @Override
        public void deleteById(UUID leadId) {
            // no-op
        }
    }

    private static final class InMemoryInvitationRepository implements UserInvitationRepository {
        private final List<UserInvitation> invitations = new ArrayList<>();

        @Override
        public UserInvitation save(UserInvitation invitation) {
            invitations.removeIf(existing -> existing.id().equals(invitation.id()));
            invitations.add(invitation);
            return invitation;
        }

        @Override
        public Optional<UserInvitation> findByEmail(String email) {
            return invitations.stream()
                    .filter(invitation -> invitation.email().equalsIgnoreCase(email))
                    .sorted(Comparator.comparing(UserInvitation::createdAt).reversed())
                    .findFirst();
        }

        @Override
        public List<UserInvitation> findAll() {
            return new ArrayList<>(invitations);
        }

        @Override
        public void deleteByEmail(String email) {
            if (email == null) {
                return;
            }
            invitations.removeIf(invitation -> invitation.email().equalsIgnoreCase(email));
        }
    }
}
