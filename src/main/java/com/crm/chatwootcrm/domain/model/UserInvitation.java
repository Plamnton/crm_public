package com.crm.chatwootcrm.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserInvitation(
        UUID id,
        String email,
        UserRole role,
        UUID invitedByUserId,
        Instant createdAt,
        Instant expiresAt,
        Instant usedAt
) {

    public UserInvitation {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(email, "email is required");
        Objects.requireNonNull(role, "role is required");
        Objects.requireNonNull(invitedByUserId, "invitedByUserId is required");
        Objects.requireNonNull(createdAt, "createdAt is required");
        Objects.requireNonNull(expiresAt, "expiresAt is required");
    }

    public static UserInvitation create(String email, UserRole role, UUID invitedByUserId, Instant expiresAt) {
        return new UserInvitation(
                UUID.randomUUID(),
                email.toLowerCase().trim(),
                role,
                invitedByUserId,
                Instant.now(),
                expiresAt,
                null
        );
    }

    public boolean isExpired() {
        return expiresAt.isBefore(Instant.now());
    }

    public boolean isUsed() {
        return usedAt != null;
    }

    public UserInvitation markUsed() {
        return new UserInvitation(id, email, role, invitedByUserId, createdAt, expiresAt, Instant.now());
    }
}
