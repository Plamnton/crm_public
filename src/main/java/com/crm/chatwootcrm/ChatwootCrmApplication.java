package com.crm.chatwootcrm;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.SpringApplication;

/**
 * Clase de arranque de Spring Boot.
 *
 * <p>La exclusión de {@link DataSourceAutoConfiguration} permite que la app no
 * intente levantar base de datos automáticamente cuando está corriendo en modo
 * archivo o en memoria. El datasource se arma manualmente solo cuando
 * {@code app.persistence.mode=db}.
 */
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
public class ChatwootCrmApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChatwootCrmApplication.class, args);
    }
}
