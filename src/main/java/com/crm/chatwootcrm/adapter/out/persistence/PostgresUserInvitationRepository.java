package com.crm.chatwootcrm.adapter.out.persistence;

import com.crm.chatwootcrm.application.port.out.UserInvitationRepository;
import com.crm.chatwootcrm.domain.model.UserInvitation;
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

@Repository
@ConditionalOnProperty(name = "app.persistence.mode", havingValue = "db")
public class PostgresUserInvitationRepository implements UserInvitationRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public PostgresUserInvitationRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        initSchema();
    }

    @Override
    public UserInvitation save(UserInvitation invitation) {
        jdbcTemplate.update(
                """
                insert into app_user_invitations (id, token, email, created_at, payload)
                values (?, ?, ?, ?, cast(? as jsonb))
                on conflict (id) do update
                set token = excluded.token,
                    email = excluded.email,
                    created_at = excluded.created_at,
                    payload = excluded.payload
                """,
                invitation.id(),
                invitation.id().toString(),
                invitation.email(),
                Timestamp.from(invitation.createdAt()),
                writeJson(invitation)
        );
        return invitation;
    }

    @Override
    public Optional<UserInvitation> findByEmail(String email) {
        List<UserInvitation> results = jdbcTemplate.query("select payload from app_user_invitations where email = ? order by created_at desc", this::mapInvitation, email.toLowerCase().trim());
        return results.stream().findFirst();
    }

    @Override
    public List<UserInvitation> findAll() {
        return jdbcTemplate.query("select payload from app_user_invitations order by created_at desc", this::mapInvitation);
    }

    @Override
    public void deleteByEmail(String email) {
        if (email == null) {
            return;
        }
        jdbcTemplate.update(
                "delete from app_user_invitations where lower(email) = lower(?)",
                email.toLowerCase().trim()
        );
    }

    private UserInvitation mapInvitation(ResultSet rs, int rowNum) throws SQLException {
        try {
            return objectMapper.readValue(rs.getString("payload"), UserInvitation.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to parse invitation payload", exception);
        }
    }

    private String writeJson(UserInvitation invitation) {
        try {
            return objectMapper.writeValueAsString(invitation);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize invitation payload", exception);
        }
    }

    private void initSchema() {
        jdbcTemplate.execute("""
                create table if not exists app_user_invitations (
                    id uuid primary key,
                    token text not null unique,
                    email text not null,
                    created_at timestamptz not null default now(),
                    payload jsonb not null
                )
                """);
    }
}
