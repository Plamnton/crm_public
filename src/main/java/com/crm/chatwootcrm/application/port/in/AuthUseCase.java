package com.crm.chatwootcrm.application.port.in;

import com.crm.chatwootcrm.domain.model.AppUser;
import com.crm.chatwootcrm.domain.model.UserInvitation;
import com.crm.chatwootcrm.domain.model.UserRole;

import java.util.Optional;

public interface AuthUseCase {

    boolean requiresBootstrap();

    AppUser bootstrapAdmin(String fullName, String email, String password);

    AppUser register(String fullName, String email, String password);

    Optional<AppUser> findByEmail(String email);

    Optional<AppUser> findById(String userId);

    UserInvitation createInvitation(String email, UserRole role, AppUser invitedBy);

    void deleteOwnAccount(AppUser user);
}
