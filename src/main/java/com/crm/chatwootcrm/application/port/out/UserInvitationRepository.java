package com.crm.chatwootcrm.application.port.out;

import com.crm.chatwootcrm.domain.model.UserInvitation;

import java.util.List;
import java.util.Optional;

public interface UserInvitationRepository {

    UserInvitation save(UserInvitation invitation);

    Optional<UserInvitation> findByEmail(String email);

    List<UserInvitation> findAll();

    void deleteByEmail(String email);
}
