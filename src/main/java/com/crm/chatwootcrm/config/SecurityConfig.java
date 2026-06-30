package com.crm.chatwootcrm.config;

import com.crm.chatwootcrm.application.port.out.UserRepository;
import com.crm.chatwootcrm.domain.model.AppUser;
import org.springframework.boot.actuate.autoconfigure.security.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;

/**
 * Configuración de seguridad de la aplicación.
 *
 * <p>Este proyecto usa sesión HTTP tradicional, no JWT. Eso hace que el panel
 * estático servido por Spring pueda autenticarse y seguir operando con cookies
 * de sesión como una app web clásica.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // Se desactiva CSRF porque el panel es propio, la API es simple
                // y hoy se privilegia velocidad de desarrollo. En una versión
                // más endurecida convendría reintroducir protección CSRF.
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(authorize -> authorize
                        // Health/info y assets públicos deben estar disponibles
                        // sin login para deploys y carga inicial del panel.
                        .requestMatchers(EndpointRequest.to("health", "info")).permitAll()
                        .requestMatchers("/", "/index.html", "/seller-panel/**", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // Auth bootstrap/login/register y intake web son la puerta
                        // de entrada al sistema, por eso se exponen sin sesión.
                        .requestMatchers(
                                "/api/v1/auth/bootstrap-status",
                                "/api/v1/auth/login",
                                "/api/v1/auth/register",
                                "/api/v1/auth/me",
                                "/api/public/leads/*/pdf",
                                "/api/v1/intake/web-quote",
                                "/webhooks/twilio/inbound"
                        ).permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .build();
    }

    @Bean
    public UserDetailsService userDetailsService(UserRepository userRepository) {
        return username -> {
            // Spring Security pide un UserDetails; acá traducimos nuestro AppUser
            // a la estructura que entiende el framework.
            AppUser appUser = userRepository.findByEmail(username)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found"));
            return toUserDetails(appUser);
        };
    }

    @Bean
    public AuthenticationProvider authenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    public static UserDetails toUserDetails(AppUser appUser) {
        // El rol de dominio termina convertido al formato ROLE_XYZ que espera
        // Spring Security internamente.
        return User.withUsername(appUser.email())
                .password(appUser.passwordHash())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + appUser.role().name())))
                .disabled(!appUser.active())
                .build();
    }
}
