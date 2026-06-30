package com.crm.chatwootcrm.application.port.in;

import com.crm.chatwootcrm.domain.model.AppUser;
import com.crm.chatwootcrm.domain.model.UserInvitation;

import java.util.List;
import java.util.UUID;

public interface AdminUserManagementUseCase {

    List<AppUser> listUsers();

    List<UserInvitation> listInvitations();

    AppUser deactivateUser(UUID userId, AppUser requestedBy);

    void deleteUser(UUID userId, AppUser requestedBy);
}
