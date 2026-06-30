package com.crm.chatwootcrm;

import com.crm.chatwootcrm.adapter.out.parsing.RegexMessageParserAdapter;
import com.crm.chatwootcrm.domain.model.ChatwootConversation;
import com.crm.chatwootcrm.domain.model.ChatwootMessage;
import com.crm.chatwootcrm.domain.model.ParsedQuoteData;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RegexMessageParserAdapterTest {

    private final RegexMessageParserAdapter parser = new RegexMessageParserAdapter();

    @Test
    void shouldExtractQuoteFieldsFromInboundMessages() {
        ChatwootConversation conversation = new ChatwootConversation(
                1L,
                22L,
                "open",
                "Ana",
                "+598123456",
                List.of(new ChatwootMessage(
                        1L,
                        "nombre: Ana Lopez\nproducto: Seguro hogar\ncantidad: 2\nprecio: 450\nurgencia: urgente",
                        "incoming",
                        Instant.now()
                )),
                Set.of("whatsapp"),
                Map.of()
        );

        ParsedQuoteData result = parser.parse(conversation);

        assertEquals("Ana Lopez", result.quote().customerName());
        assertEquals("Seguro hogar", result.quote().productName());
        assertEquals(null, result.quote().squareMeters());
        assertEquals("URGENT", result.priority().name());
        assertEquals("CRITICAL", result.urgency().name());
    }
}
