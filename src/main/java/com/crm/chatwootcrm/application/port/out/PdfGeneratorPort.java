package com.crm.chatwootcrm.application.port.out;

import com.crm.chatwootcrm.domain.model.Lead;

public interface PdfGeneratorPort {

    byte[] generate(Lead lead);
}
