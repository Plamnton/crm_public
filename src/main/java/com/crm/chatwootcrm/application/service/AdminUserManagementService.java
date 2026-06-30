package com.crm.chatwootcrm.application.service;

import com.crm.chatwootcrm.application.port.in.AdminUserManagementUseCase;
import com.crm.chatwootcrm.application.port.out.LeadRepository;
import com.crm.chatwootcrm.application.port.out.UserInvitationRepository;
import com.crm.chatwootcrm.application.port.out.UserRepository;
import com.crm.chatwootcrm.domain.model.AppUser;
import com.crm.chatwootcrm.domain.model.UserInvitation;
import com.crm.chatwootcrm.domain.model.UserRole;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Caso de uso administrativo para gestionar usuarios e invitaciones.
 */
@Service
public class AdminUserManagementService implements AdminUserManagementUseCase {

    private final UserRepository userRepository;
    private final UserInvitationRepository invitationRepository;
    private final LeadRepository leadRepository;

    public AdminUserManagementService(
            UserRepository userRepository,
            UserInvitationRepository invitationRepository,
            LeadRepository leadRepository
    ) {
        this.userRepository = userRepository;
        this.invitationRepository = invitationRepository;
        this.leadRepository = leadRepository;
    }

    @Override
    public List<AppUser> listUsers() {
        return userRepository.findAll().stream()
                .filter(AppUser::active)
                .sorted(Comparator.comparing(AppUser::createdAt).reversed())
                .toList();
    }

    @Override
    public List<UserInvitation> listInvitations() {
        return invitationRepository.findAll().stream()
                .sorted(Comparator.comparing(UserInvitation::createdAt).reversed())
                .toList();
    }

    @Override
    public AppUser deactivateUser(UUID userId, AppUser requestedBy) {
        if (requestedBy.role() != UserRole.ADMIN) {
            throw new IllegalArgumentException("Only admins can deactivate users");
        }

        AppUser target = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        long activeAdminCount = userRepository.findAll().stream()
                .filter(AppUser::active)
                .filter(user -> user.role() == UserRole.ADMIN)
                .count();
        if (target.role() == UserRole.ADMIN && target.active() && activeAdminCount <= 1) {
            // Nunca se permite dejar al sistema sin al menos un admin activo.
            throw new IllegalStateException("At least one active admin must remain");
        }

        return userRepository.deactivate(userId);
    }

    @Override
    public void deleteUser(UUID userId, AppUser requestedBy) {
        if (requestedBy.role() != UserRole.ADMIN) {
            throw new IllegalArgumentException("Only admins can delete users");
        }
        if (requestedBy.id().equals(userId)) {
            throw new IllegalArgumentException("No podés eliminar tu propia cuenta desde administración. Usá 'Eliminar mi cuenta'.");
        }

        AppUser target = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        long activeUsers = userRepository.findAll().stream()
                .filter(AppUser::active)
                .count();
        long activeAdminCount = userRepository.findAll().stream()
                .filter(AppUser::active)
                .filter(appUser -> appUser.role() == UserRole.ADMIN)
                .count();

        if (target.role() == UserRole.ADMIN && target.active() && activeAdminCount <= 1 && activeUsers > 1) {
            throw new IllegalStateException("No podés eliminar la última cuenta admin mientras existan otros usuarios activos");
        }

        leadRepository.findAll().stream()
                .filter(lead -> userId.equals(lead.assignedUserId()))
                .forEach(lead -> {
                    // Si el usuario tenía oportunidades asignadas, se devuelven
                    // a la bandeja compartida para no perderlas.
                    lead.releaseToSharedPool();
                    leadRepository.save(lead);
                });

        invitationRepository.deleteByEmail(target.email());
        userRepository.deleteById(userId);
    }
}
