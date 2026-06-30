package com.crm.chatwootcrm.adapter.out.pdf;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "quote.branding")
public record QuoteBrandingProperties(
        String companyName,
        String taxId,
        String contactPhone,
        String contactEmail,
        String footerLine,
        int validityDays
) {
}
