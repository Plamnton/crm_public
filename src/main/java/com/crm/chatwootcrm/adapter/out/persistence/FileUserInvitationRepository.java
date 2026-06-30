package com.crm.chatwootcrm.adapter.out.persistence;

import com.crm.chatwootcrm.application.port.out.UserInvitationRepository;
import com.crm.chatwootcrm.domain.model.UserInvitation;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
@ConditionalOnProperty(name = "app.persistence.mode", havingValue = "file", matchIfMissing = true)
public class FileUserInvitationRepository implements UserInvitationRepository {

    private final ObjectMapper objectMapper;
    private final Path filePath;
    private final ConcurrentMap<UUID, UserInvitation> storage = new ConcurrentHashMap<>();

    public FileUserInvitationRepository(ObjectMapper objectMapper, AuthStorageProperties properties) {
        this.objectMapper = objectMapper;
        this.filePath = Path.of(properties.invitationsFile());
        load();
    }

    @Override
    public synchronized UserInvitation save(UserInvitation invitation) {
        storage.put(invitation.id(), invitation);
        persist();
        return invitation;
    }

    @Override
    public Optional<UserInvitation> findByEmail(String email) {
        String normalizedEmail = email == null ? null : email.toLowerCase().trim();
        return storage.values().stream()
                .filter(invitation -> invitation.email().equals(normalizedEmail))
                .sorted((left, right) -> right.createdAt().compareTo(left.createdAt()))
                .findFirst();
    }

    @Override
    public List<UserInvitation> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public synchronized void deleteByEmail(String email) {
        if (email == null) {
            return;
        }
        String normalizedEmail = email.toLowerCase().trim();
        boolean removedAny = storage.entrySet().removeIf(entry -> normalizedEmail.equals(entry.getValue().email()));
        if (removedAny) {
            persist();
        }
    }

    private void load() {
        try {
            Files.createDirectories(filePath.getParent());
            if (!Files.exists(filePath)) {
                return;
            }
            List<UserInvitation> invitations = objectMapper.readValue(filePath.toFile(), new TypeReference<>() {});
            invitations.forEach(invitation -> storage.put(invitation.id(), invitation));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load invitations file", exception);
        }
    }

    private void persist() {
        try {
            Files.createDirectories(filePath.getParent());
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(filePath.toFile(), findAll());
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to persist invitations file", exception);
        }
    }
}
