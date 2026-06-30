package com.crm.chatwootcrm.adapter.in.rest;

import com.crm.chatwootcrm.application.port.out.UserRepository;
import com.crm.chatwootcrm.domain.model.AppUser;
import org.springframework.stereotype.Component;

import java.security.Principal;

/**
 * Resuelve el usuario autenticado actual desde el {@link Principal}.
 *
 * <p>Sirve para no repetir la misma lógica en todos los controladores y, además,
 * asegura que el usuario siga existiendo y continúe activo.
 */
@Component
public class CurrentUserResolver {

    private final UserRepository userRepository;

    public CurrentUserResolver(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public AppUser require(Principal principal) {
        // Si esta función devuelve un usuario, el resto del controlador puede
        // trabajar ya con un objeto de dominio válido.
        if (principal == null) {
            throw new IllegalArgumentException("Authenticated user is required");
        }
        AppUser user = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found"));
        if (!user.active()) {
            throw new IllegalArgumentException("Authenticated user is inactive");
        }
        return user;
    }
}
