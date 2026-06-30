package com.crm.chatwootcrm.application.port.in;

import com.crm.chatwootcrm.domain.model.Lead;

import com.crm.chatwootcrm.domain.model.WebQuoteIntakeDetails;

import java.math.BigDecimal;

public interface WebQuoteIntakeUseCase {

    Lead intake(
            String customerName,
            String customerPhone,
            Integer squareMeters,
            String location,
            String urgency,
            String installation,
            BigDecimal estimatedMinimumUsd,
            BigDecimal estimatedMaximumUsd,
            String rawMessage,
            WebQuoteIntakeDetails details
    );
}
