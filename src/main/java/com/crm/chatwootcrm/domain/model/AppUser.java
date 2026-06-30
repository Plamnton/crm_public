package com.crm.chatwootcrm.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Usuario interno del CRM.
 *
 * <p>Representa a un vendedor o administrador que puede ingresar al panel,
 * tomar conversaciones y operar oportunidades.
 */
public record AppUser(
        UUID id,
        String fullName,
        String email,
        String passwordHash,
        UserRole role,
        Instant createdAt,
        boolean active
) {

    public AppUser {
        // El record valida sus campos al construirse para que nunca exista un
        // usuario en estado incompleto dentro del dominio.
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(fullName, "fullName is required");
        Objects.requireNonNull(email, "email is required");
        Objects.requireNonNull(passwordHash, "passwordHash is required");
        Objects.requireNonNull(role, "role is required");
        Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public static AppUser create(String fullName, String email, String passwordHash, UserRole role) {
        return new AppUser(UUID.randomUUID(), fullName, email.toLowerCase().trim(), passwordHash, role, Instant.now(), true);
    }

    public AppUser deactivate() {
        // En vez de mutar el record, se devuelve una nueva instancia con el
        // mismo id y los mismos datos, pero marcada como inactiva.
        if (!active) {
            return this;
        }
        return new AppUser(id, fullName, email, passwordHash, role, createdAt, false);
    }

    public AppUser reactivate(String newFullName, String newPasswordHash, UserRole newRole) {
        return new AppUser(id, newFullName, email, newPasswordHash, newRole, createdAt, true);
    }
}
