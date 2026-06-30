package com.crm.chatwootcrm.adapter.out.persistence;

import com.crm.chatwootcrm.application.port.out.UserRepository;
import com.crm.chatwootcrm.domain.model.AppUser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.mode", havingValue = "db")
public class PostgresUserRepository implements UserRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public PostgresUserRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        initSchema();
    }

    @Override
    public AppUser save(AppUser user) {
        jdbcTemplate.update(
                """
                insert into app_users (id, email, created_at, payload)
                values (?, ?, ?, cast(? as jsonb))
                on conflict (id) do update
                set email = excluded.email,
                    created_at = excluded.created_at,
                    payload = excluded.payload
                """,
                user.id(),
                user.email(),
                Timestamp.from(user.createdAt()),
                writeJson(user)
        );
        return user;
    }

    @Override
    public Optional<AppUser> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        List<AppUser> results = jdbcTemplate.query("select payload from app_users where lower(email) = lower(?)", this::mapUser, email);
        return results.stream().findFirst();
    }

    @Override
    public Optional<AppUser> findById(UUID userId) {
        List<AppUser> results = jdbcTemplate.query("select payload from app_users where id = ?", this::mapUser, userId);
        return results.stream().findFirst();
    }

    @Override
    public List<AppUser> findAll() {
        return jdbcTemplate.query("select payload from app_users order by created_at desc", this::mapUser);
    }

    @Override
    public boolean existsAny() {
        Integer count = jdbcTemplate.queryForObject("select count(*) from app_users", Integer.class);
        return count != null && count > 0;
    }

    @Override
    public AppUser deactivate(UUID userId) {
        AppUser user = findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        AppUser deactivated = user.deactivate();
        jdbcTemplate.update(
                "update app_users set payload = cast(? as jsonb) where id = ?",
                writeJson(deactivated),
                userId
        );
        return deactivated;
    }

    @Override
    public void deleteById(UUID userId) {
        jdbcTemplate.update("delete from app_users where id = ?", userId);
    }

    private AppUser mapUser(ResultSet rs, int rowNum) throws SQLException {
        try {
            return objectMapper.readValue(rs.getString("payload"), AppUser.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to parse user payload", exception);
        }
    }

    private String writeJson(AppUser user) {
        try {
            return objectMapper.writeValueAsString(user);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize user payload", exception);
        }
    }

    private void initSchema() {
        jdbcTemplate.execute("""
                create table if not exists app_users (
                    id uuid primary key,
                    email text not null unique,
                    created_at timestamptz not null default now(),
                    payload jsonb not null
                )
                """);
    }
}
