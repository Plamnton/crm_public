package com.crm.chatwootcrm.domain.model;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Entidad central del CRM.
 *
 * <p>Un lead resume una conversación comercial y su estado dentro del proceso:
 * mensajes, cotización, urgencia, prioridad, asignación, etiquetas y PDF.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
public final class Lead {

    private final UUID id;
    private final long chatwootAccountId;
    private final long chatwootConversationId;
    private final List<String> rawMessages;
    private final Instant createdAt;
    private Instant updatedAt;
    private Quote quote;
    private LeadStatus status;
    private UrgencyLevel urgency;
    private LeadClassification classification;
    private LeadPriority priority;
    private SellerRole sellerRole;
    private UUID assignedUserId;
    private String assignedUserName;
    private boolean responded;
    private String conversationStatus;
    private String lastMessagePreview;
    private Set<String> labels;
    private String pdfFileName;
    private byte[] pdfBytes;

    private WebQuoteIntakeDetails webQuoteDetails;

    @JsonCreator
    public Lead(
            @JsonProperty("id") UUID id,
            @JsonProperty("chatwootAccountId") long chatwootAccountId,
            @JsonProperty("chatwootConversationId") long chatwootConversationId,
            @JsonProperty("rawMessages") List<String> rawMessages,
            @JsonProperty("quote") Quote quote,
            @JsonProperty("status") LeadStatus status,
            @JsonProperty("urgency") UrgencyLevel urgency,
            @JsonProperty("classification") LeadClassification classification,
            @JsonProperty("priority") LeadPriority priority,
            @JsonProperty("sellerRole") SellerRole sellerRole,
            @JsonProperty("assignedUserId") UUID assignedUserId,
            @JsonProperty("assignedUserName") String assignedUserName,
            @JsonProperty("responded") boolean responded,
            @JsonProperty("conversationStatus") String conversationStatus,
            @JsonProperty("lastMessagePreview") String lastMessagePreview,
            @JsonProperty("labels") Set<String> labels,
            @JsonProperty("createdAt") Instant createdAt,
            @JsonProperty("updatedAt") Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.chatwootAccountId = chatwootAccountId;
        this.chatwootConversationId = chatwootConversationId;
        this.rawMessages = new ArrayList<>(Objects.requireNonNull(rawMessages, "rawMessages is required"));
        this.quote = Objects.requireNonNull(quote, "quote is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.urgency = Objects.requireNonNull(urgency, "urgency is required");
        this.classification = Objects.requireNonNull(classification, "classification is required");
        this.priority = Objects.requireNonNull(priority, "priority is required");
        this.sellerRole = Objects.requireNonNull(sellerRole, "sellerRole is required");
        this.assignedUserId = assignedUserId;
        this.assignedUserName = assignedUserName;
        this.responded = responded;
        this.conversationStatus = conversationStatus;
        this.lastMessagePreview = lastMessagePreview;
        this.labels = new LinkedHashSet<>(Objects.requireNonNull(labels, "labels is required"));
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt is required");
    }

    public static Lead create(
            long chatwootAccountId,
            long chatwootConversationId,
            List<String> rawMessages,
            Quote quote,
            LeadStatus status,
            UrgencyLevel urgency,
            LeadClassification classification,
            LeadPriority priority,
            SellerRole sellerRole,
            UUID assignedUserId,
            String assignedUserName,
            boolean responded,
            String conversationStatus,
            String lastMessagePreview,
            Set<String> labels
    ) {
        // Este factory concentra la creación inicial para asegurar timestamps
        // coherentes y un id generado por el sistema.
        Instant now = Instant.now();
        return new Lead(
                UUID.randomUUID(),
                chatwootAccountId,
                chatwootConversationId,
                rawMessages,
                quote,
                status,
                urgency,
                classification,
                priority,
                sellerRole,
                assignedUserId,
                assignedUserName,
                responded,
                conversationStatus,
                lastMessagePreview,
                labels,
                now,
                now
        );
    }

    public void updateQuote(Quote quote) {
        this.quote = Objects.requireNonNull(quote, "quote is required");
        this.updatedAt = Instant.now();
    }

    public void replaceLabels(Set<String> labels) {
        this.labels = new LinkedHashSet<>(labels);
        this.updatedAt = Instant.now();
    }

    public void updateClassification(LeadStatus status, UrgencyLevel urgency, LeadClassification classification, LeadPriority priority) {
        this.status = status;
        this.urgency = urgency;
        this.classification = classification;
        this.priority = priority;
        this.updatedAt = Instant.now();
    }

    public void refreshConversationSnapshot(List<String> rawMessages, boolean responded, String conversationStatus, String lastMessagePreview) {
        // "Snapshot" significa una foto actualizada de la conversación tal como
        // está en Chatwoot en este momento.
        this.rawMessages.clear();
        this.rawMessages.addAll(rawMessages);
        this.responded = responded;
        this.conversationStatus = conversationStatus;
        this.lastMessagePreview = lastMessagePreview;
        this.updatedAt = Instant.now();
    }

    public void claim(UUID userId, String userName, SellerRole role) {
        // Tomar un lead equivale a asignarlo a una persona concreta.
        this.assignedUserId = Objects.requireNonNull(userId, "userId is required");
        this.assignedUserName = Objects.requireNonNull(userName, "userName is required");
        this.sellerRole = Objects.requireNonNull(role, "role is required");
        this.updatedAt = Instant.now();
    }

    public void releaseToSharedPool() {
        // Al liberarlo vuelve a la bandeja compartida y deja de pertenecer a
        // alguien específico.
        this.assignedUserId = null;
        this.assignedUserName = null;
        this.sellerRole = SellerRole.JUNIOR;
        this.updatedAt = Instant.now();
    }

    public void registerReply(String userName, String content) {
        this.rawMessages.add("Asesor " + userName + ": " + content);
        this.responded = true;
        this.lastMessagePreview = content;
        this.updatedAt = Instant.now();
    }

    public void registerPdfReply(String userName, String fileName, String caption) {
        String normalizedFileName = (fileName == null || fileName.isBlank()) ? "quote.pdf" : fileName.trim();
        String normalizedCaption = (caption == null || caption.isBlank())
                ? "Te comparto el presupuesto en PDF para que lo tengas a mano."
                : caption.trim();
        this.rawMessages.add("Asesor " + userName + ": [PDF|" + normalizedFileName + "|" + normalizedCaption + "]");
        this.responded = true;
        this.lastMessagePreview = normalizedCaption;
        this.updatedAt = Instant.now();
    }

    public void registerCustomerMessage(String content) {
        this.rawMessages.add("Cliente: " + content);
        this.lastMessagePreview = content;
        this.updatedAt = Instant.now();
    }

    public boolean isVisibleTo(AppUser user) {
        if (user.role() == UserRole.ADMIN) {
            return true;
        }

        if (user.role() == UserRole.SENIOR) {
            // Un senior ve:
            // 1. leads sin asignar
            // 2. leads propios
            // 3. leads que estén hoy en manos de juniors
            if (assignedUserId == null) {
                return true;
            }
            if (assignedUserId.equals(user.id())) {
                return true;
            }
            return sellerRole == SellerRole.JUNIOR;
        }

        // Un junior solo puede ver lo que le fue asignado a él.
        return assignedUserId != null && assignedUserId.equals(user.id());
    }

    public boolean canBeClaimedBy(AppUser user) {
        // La regla actual de negocio deja tomar leads solo a seniors y solo si
        // todavía están en la bandeja compartida.
        return assignedUserId == null && user.role() == UserRole.SENIOR;
    }

    public void attachPdf(String fileName, byte[] pdfBytes) {
        this.pdfFileName = fileName;
        this.pdfBytes = pdfBytes;
        this.updatedAt = Instant.now();
    }

    public void attachWebQuoteDetails(WebQuoteIntakeDetails details) {
        this.webQuoteDetails = details;
        this.updatedAt = Instant.now();
    }

    public UUID id() {
        return id;
    }

    public long chatwootAccountId() {
        return chatwootAccountId;
    }

    public long chatwootConversationId() {
        return chatwootConversationId;
    }

    public List<String> rawMessages() {
        return List.copyOf(rawMessages);
    }

    public Quote quote() {
        return quote;
    }

    public LeadStatus status() {
        return status;
    }

    public UrgencyLevel urgency() {
        return urgency;
    }

    public LeadClassification classification() {
        return classification;
    }

    public LeadPriority priority() {
        return priority;
    }

    public SellerRole sellerRole() {
        return sellerRole;
    }

    public UUID assignedUserId() {
        return assignedUserId;
    }

    public String assignedUserName() {
        return assignedUserName;
    }

    public boolean responded() {
        return responded;
    }

    public String conversationStatus() {
        return conversationStatus;
    }

    public String lastMessagePreview() {
        return lastMessagePreview;
    }

    public Set<String> labels() {
        return Set.copyOf(labels);
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public String pdfFileName() {
        return pdfFileName;
    }

    public byte[] pdfBytes() {
        return pdfBytes;
    }

    public WebQuoteIntakeDetails webQuoteDetails() {
        return webQuoteDetails;
    }
}
