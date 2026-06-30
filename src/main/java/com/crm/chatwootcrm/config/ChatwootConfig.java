package com.crm.chatwootcrm.config;

import com.crm.chatwootcrm.adapter.out.chatwoot.ChatwootProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ChatwootProperties.class)
public class ChatwootConfig {
}
