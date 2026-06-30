package com.crm.chatwootcrm.domain.model;

import java.util.Set;

/**
 * Resultado mínimo de una vinculación exitosa con Chatwoot.
 *
 * <p>Se usa cuando el CRM necesita guardar el identificador real de una
 * conversación creada del lado de Chatwoot para luego poder sincronizar
 * metadata o enviar mensajes.
 */
public record ChatwootConversationLink(
        long accountId,
        long conversationId,
        String status,
        Set<String> labels
) {
}
