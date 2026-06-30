package com.crm.chatwootcrm.config;

import com.crm.chatwootcrm.adapter.out.persistence.AuthStorageProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración para almacenamiento basado en archivos.
 *
 * <p>Se usa por defecto en desarrollo local. Su única responsabilidad es
 * habilitar la lectura tipada de las rutas de archivos donde se guardan
 * usuarios e invitaciones.
 */
@Configuration
@ConditionalOnProperty(name = "app.persistence.mode", havingValue = "file", matchIfMissing = true)
@EnableConfigurationProperties(AuthStorageProperties.class)
public class AuthStorageConfig {
}
