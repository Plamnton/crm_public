package com.crm.chatwootcrm.application.service;

import com.crm.chatwootcrm.application.port.in.AuthUseCase;
import com.crm.chatwootcrm.application.port.out.LeadRepository;
import com.crm.chatwootcrm.application.port.out.UserInvitationRepository;
import com.crm.chatwootcrm.application.port.out.UserRepository;
import com.crm.chatwootcrm.domain.model.AppUser;
import com.crm.chatwootcrm.domain.model.UserInvitation;
import com.crm.chatwootcrm.domain.model.UserRole;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

/**
 * Caso de uso de autenticación y alta de usuarios.
 *
 * <p>Administra bootstrap inicial, registro, invitaciones y borrado de la
 * cuenta propia.
 */
@Service
public class AuthService implements AuthUseCase {

    private final UserRepository userRepository;
    private final UserInvitationRepository invitationRepository;
    private final LeadRepository leadRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserRepository userRepository,
            UserInvitationRepository invitationRepository,
            LeadRepository leadRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.invitationRepository = invitationRepository;
        this.leadRepository = leadRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public boolean requiresBootstrap() {
        // Si no existe ningún usuario, el sistema todavía no fue inicializado y
        // debe crear su primer administrador.
        return !userRepository.existsAny();
    }

    @Override
    public AppUser bootstrapAdmin(String fullName, String email, String password) {
        if (!requiresBootstrap()) {
            throw new IllegalStateException("Bootstrap already completed");
        }
        validateRegistration(fullName, email, password);
        AppUser admin = AppUser.create(fullName, email, passwordEncoder.encode(password), UserRole.ADMIN);
        return userRepository.save(admin);
    }

    @Override
    public AppUser register(String fullName, String email, String password) {
        validateRegistration(fullName, email, password);
        String normalizedEmail = email.toLowerCase().trim();
        Optional<AppUser> existingUser = userRepository.findByEmail(normalizedEmail);

        if (existingUser.filter(AppUser::active).isPresent()) {
            throw new IllegalStateException("User already exists");
        }

        if (requiresBootstrap()) {
            // El primer usuario del sistema nace como admin automáticamente.
            return bootstrapAdmin(fullName, normalizedEmail, password);
        }

        UserInvitation invitation = invitationRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("Email is not authorized by an admin"));

        if (invitation.isUsed()) {
            throw new IllegalStateException("Invitation already used");
        }
        if (invitation.isExpired()) {
            throw new IllegalStateException("Invitation expired");
        }

        AppUser user = existingUser
                .filter(existing -> !existing.active())
                // Si había un usuario desactivado con ese mail, se recicla el
                // mismo id y simplemente se reactiva.
                .map(existing -> existing.reactivate(fullName, passwordEncoder.encode(password), invitation.role()))
                .orElseGet(() -> AppUser.create(fullName, normalizedEmail, passwordEncoder.encode(password), invitation.role()));
        invitationRepository.save(invitation.markUsed());
        return userRepository.save(user);
    }

    @Override
    public Optional<AppUser> findByEmail(String email) {
        return userRepository.findByEmail(email == null ? null : email.toLowerCase().trim());
    }

    @Override
    public Optional<AppUser> findById(String userId) {
        if (!StringUtils.hasText(userId)) {
            return Optional.empty();
        }
        return userRepository.findById(UUID.fromString(userId));
    }

    @Override
    public UserInvitation createInvitation(String email, UserRole role, AppUser invitedBy) {
        if (invitedBy.role() != UserRole.ADMIN) {
            throw new IllegalArgumentException("Only admins can create invitations");
        }
        if (!StringUtils.hasText(email)) {
            throw new IllegalArgumentException("Email is required");
        }
        String normalizedEmail = email.toLowerCase().trim();
        if (userRepository.findByEmail(normalizedEmail).filter(AppUser::active).isPresent()) {
            throw new IllegalStateException("A user with that email already exists");
        }
        invitationRepository.findByEmail(normalizedEmail)
                .filter(existing -> !existing.isUsed() && !existing.isExpired())
                .ifPresent(existing -> {
                    throw new IllegalStateException("That email already has a pending approval");
                });

        UserInvitation invitation = UserInvitation.create(
                normalizedEmail,
                role,
                invitedBy.id(),
                Instant.now().plus(7, ChronoUnit.DAYS)
        );
        invitationRepository.save(invitation);
        return invitation;
    }

    @Override
    public void deleteOwnAccount(AppUser user) {
        // Antes de borrar una cuenta se valida que no deje al sistema sin admin
        // y se liberan los leads que la persona tenía tomados.
        long activeUsers = userRepository.findAll().stream()
                .filter(AppUser::active)
                .count();
        long activeAdminCount = userRepository.findAll().stream()
                .filter(AppUser::active)
                .filter(appUser -> appUser.role() == UserRole.ADMIN)
                .count();

        if (user.role() == UserRole.ADMIN && activeAdminCount <= 1 && activeUsers > 1) {
            throw new IllegalStateException("No podés eliminar la última cuenta admin mientras existan otros usuarios activos");
        }

        leadRepository.findAll().stream()
                .filter(lead -> user.id().equals(lead.assignedUserId()))
                .forEach(lead -> {
                    lead.releaseToSharedPool();
                    leadRepository.save(lead);
                });

        userRepository.deleteById(user.id());
    }

    private void validateRegistration(String fullName, String email, String password) {
        // Validación básica de negocio previa a cualquier alta.
        if (!StringUtils.hasText(fullName)) {
            throw new IllegalArgumentException("Full name is required");
        }
        if (!StringUtils.hasText(email)) {
            throw new IllegalArgumentException("Email is required");
        }
        if (!passwordStrongEnough(password)) {
            throw new IllegalArgumentException("Password must have at least 8 characters");
        }
    }

    private boolean passwordStrongEnough(String password) {
        return StringUtils.hasText(password) && password.trim().length() >= 8;
    }
}
