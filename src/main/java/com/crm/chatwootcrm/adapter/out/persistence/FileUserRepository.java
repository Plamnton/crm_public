package com.crm.chatwootcrm.adapter.out.persistence;

import com.crm.chatwootcrm.application.port.out.UserRepository;
import com.crm.chatwootcrm.domain.model.AppUser;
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
public class FileUserRepository implements UserRepository {

    private final ObjectMapper objectMapper;
    private final Path filePath;
    private final ConcurrentMap<UUID, AppUser> storage = new ConcurrentHashMap<>();

    public FileUserRepository(ObjectMapper objectMapper, AuthStorageProperties properties) {
        this.objectMapper = objectMapper;
        this.filePath = Path.of(properties.usersFile());
        load();
    }

    @Override
    public synchronized AppUser save(AppUser user) {
        storage.put(user.id(), user);
        persist();
        return user;
    }

    @Override
    public Optional<AppUser> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return storage.values().stream()
                .filter(user -> user.email().equalsIgnoreCase(email))
                .findFirst();
    }

    @Override
    public Optional<AppUser> findById(UUID userId) {
        return Optional.ofNullable(storage.get(userId));
    }

    @Override
    public List<AppUser> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public boolean existsAny() {
        return !storage.isEmpty();
    }

    @Override
    public synchronized AppUser deactivate(UUID userId) {
        AppUser user = storage.get(userId);
        if (user == null) {
            throw new IllegalArgumentException("User not found: " + userId);
        }
        AppUser deactivated = user.deactivate();
        storage.put(userId, deactivated);
        persist();
        return deactivated;
    }

    @Override
    public synchronized void deleteById(UUID userId) {
        storage.remove(userId);
        persist();
    }

    private void load() {
        try {
            Files.createDirectories(filePath.getParent());
            if (!Files.exists(filePath)) {
                return;
            }
            List<AppUser> users = objectMapper.readValue(filePath.toFile(), new TypeReference<>() {});
            users.forEach(user -> storage.put(user.id(), user));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load users file", exception);
        }
    }

    private void persist() {
        try {
            Files.createDirectories(filePath.getParent());
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(filePath.toFile(), findAll());
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to persist users file", exception);
        }
    }
}
