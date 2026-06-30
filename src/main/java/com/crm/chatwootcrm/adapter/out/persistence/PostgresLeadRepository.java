package com.crm.chatwootcrm.adapter.out.persistence;

import com.crm.chatwootcrm.application.port.out.LeadRepository;
import com.crm.chatwootcrm.domain.model.Lead;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.mode", havingValue = "db")
public class PostgresLeadRepository implements LeadRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public PostgresLeadRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        initSchema();
    }

    @Override
    public Lead save(Lead lead) {
        String sql = """
                insert into app_leads (id, account_id, conversation_id, updated_at, payload)
                values (?, ?, ?, ?, cast(? as jsonb))
                on conflict (id) do update
                set account_id = excluded.account_id,
                    conversation_id = excluded.conversation_id,
                    updated_at = excluded.updated_at,
                    payload = excluded.payload
                """;
        jdbcTemplate.update(
                sql,
                lead.id(),
                lead.chatwootAccountId(),
                lead.chatwootConversationId(),
                Timestamp.from(lead.updatedAt()),
                writeJson(lead)
        );
        return lead;
    }

    @Override
    public Optional<Lead> findById(UUID leadId) {
        List<Lead> results = jdbcTemplate.query("select payload from app_leads where id = ?", this::mapLead, leadId);
        return results.stream().findFirst();
    }

    @Override
    public Optional<Lead> findByConversation(long accountId, long conversationId) {
        List<Lead> results = jdbcTemplate.query(
                "select payload from app_leads where account_id = ? and conversation_id = ?",
                this::mapLead,
                accountId,
                conversationId
        );
        return results.stream().findFirst();
    }

    @Override
    public List<Lead> findAll() {
        return jdbcTemplate.query("select payload from app_leads order by updated_at desc", this::mapLead);
    }

    @Override
    public void deleteById(UUID leadId) {
        jdbcTemplate.update("delete from app_leads where id = ?", leadId);
    }

    private Lead mapLead(ResultSet rs, int rowNum) throws SQLException {
        try {
            return objectMapper.readValue(rs.getString("payload"), Lead.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to parse lead payload", exception);
        }
    }

    private String writeJson(Lead lead) {
        try {
            return objectMapper.writeValueAsString(lead);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize lead payload", exception);
        }
    }

    private void initSchema() {
        jdbcTemplate.execute("""
                create table if not exists app_leads (
                    id uuid primary key,
                    account_id bigint not null,
                    conversation_id bigint not null,
                    updated_at timestamptz not null default now(),
                    payload jsonb not null
                )
                """);
        jdbcTemplate.execute("""
                create unique index if not exists app_leads_account_conversation_uidx
                on app_leads (account_id, conversation_id)
                """);
    }
}
