package com.crm.chatwootcrm.application.port.out;

import com.crm.chatwootcrm.domain.model.AppUser;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    AppUser save(AppUser user);

    Optional<AppUser> findByEmail(String email);

    Optional<AppUser> findById(UUID userId);

    List<AppUser> findAll();

    boolean existsAny();

    AppUser deactivate(UUID userId);

    void deleteById(UUID userId);
}
