package com.crm.chatwootcrm.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * Configuración de persistencia para el modo base de datos.
 *
 * <p>Solo se activa cuando la aplicación corre con
 * {@code app.persistence.mode=db}. En ese caso crea el datasource de PostgreSQL
 * y un {@link JdbcTemplate} para los repositorios JDBC.
 */
@Configuration
@ConditionalOnProperty(name = "app.persistence.mode", havingValue = "db")
public class DatabaseConfig {

    @Bean
    public DataSource dataSource(Environment environment) {
        // Hikari es el pool de conexiones usado para reutilizar conexiones y
        // evitar abrir una nueva por cada operación.
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(environment.getProperty("spring.datasource.url"));
        dataSource.setUsername(environment.getProperty("spring.datasource.username"));
        dataSource.setPassword(environment.getProperty("spring.datasource.password"));
        dataSource.setDriverClassName(environment.getProperty("spring.datasource.driver-class-name", "org.postgresql.Driver"));
        dataSource.setMaximumPoolSize(5);
        return dataSource;
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        // JdbcTemplate simplifica consultas y updates sin obligarnos a manejar
        // manualmente statements, conexiones y cierres.
        return new JdbcTemplate(dataSource);
    }
}
