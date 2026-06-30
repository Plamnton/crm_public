package com.crm.chatwootcrm;

import com.crm.chatwootcrm.domain.model.Lead;
import com.crm.chatwootcrm.domain.model.LeadClassification;
import com.crm.chatwootcrm.domain.model.LeadPriority;
import com.crm.chatwootcrm.domain.model.LeadStatus;
import com.crm.chatwootcrm.domain.model.Quote;
import com.crm.chatwootcrm.domain.model.QuoteLineItem;
import com.crm.chatwootcrm.domain.model.SellerRole;
import com.crm.chatwootcrm.domain.model.UrgencyLevel;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class LeadJacksonSerializationTest {

    @Test
    void shouldSerializeAndDeserializeLead() throws Exception {
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

        Quote quote = new Quote(
                "Ana Perez",
                "+59899111222",
                null,
                "Producto",
                "Proyecto",
                "Montevideo",
                80,
                BigDecimal.ZERO,
                "Notas",
                List.of(new QuoteLineItem("Item", 1, new BigDecimal("1500"))),
                BigDecimal.ZERO,
                "USD"
        );

        Lead lead = Lead.create(
                0L,
                123L,
                List.of("mensaje"),
                quote,
                LeadStatus.NEW,
                UrgencyLevel.HIGH,
                LeadClassification.HOT,
                LeadPriority.HIGH,
                SellerRole.SENIOR,
                null,
                null,
                false,
                "web_form",
                "preview",
                Set.of("web-form")
        );

        String json = mapper.writeValueAsString(lead);
        assertTrue(json.contains("\"quote\""));

        Lead parsed = mapper.readValue(json, Lead.class);
        assertTrue(parsed.quote().customerName().equals("Ana Perez"));
    }
}
