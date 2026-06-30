package com.crm.chatwootcrm.config;

import com.crm.chatwootcrm.adapter.out.pdf.QuoteBrandingProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(QuoteBrandingProperties.class)
public class QuoteBrandingConfig {
}
