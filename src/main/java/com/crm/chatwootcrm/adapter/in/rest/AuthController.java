package com.crm.chatwootcrm.adapter.in.rest;

import com.crm.chatwootcrm.application.port.in.AdminUserManagementUseCase;
import com.crm.chatwootcrm.application.port.in.AuthUseCase;
import com.crm.chatwootcrm.application.port.out.UserRepository;
import com.crm.chatwootcrm.domain.model.AppUser;
import com.crm.chatwootcrm.domain.model.UserInvitation;
import com.crm.chatwootcrm.domain.model.UserRole;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/**
 * Controlador de autenticación y administración básica.
 *
 * <p>Expone endpoints para login, registro, sesión actual, invitaciones y
 * listado de usuarios.
 */
@Validated
@RestController
@RequestMapping("/api/v1")
public class AuthController {

    private final AuthUseCase authUseCase;
    private final AdminUserManagementUseCase adminUserManagementUseCase;
    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;

    public AuthController(
            AuthUseCase authUseCase,
            AdminUserManagementUseCase adminUserManagementUseCase,
            UserRepository userRepository,
            AuthenticationManager authenticationManager
    ) {
        this.authUseCase = authUseCase;
        this.adminUserManagementUseCase = adminUserManagementUseCase;
        this.userRepository = userRepository;
        this.authenticationManager = authenticationManager;
    }

    @GetMapping("/auth/bootstrap-status")
    public BootstrapStatusResponse bootstrapStatus() {
        return new BootstrapStatusResponse(authUseCase.requiresBootstrap());
    }

    @PostMapping("/auth/login")
    public SessionUserResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpServletRequest) {
        // El login autentica y además deja la sesión HTTP ya preparada para que
        // el frontend pueda seguir operando sin tokens manuales.
        Authentication authentication = authenticateIntoSession(request.email(), request.password(), httpServletRequest);
        AppUser user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found after login"));
        return SessionUserResponse.from(user);
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        new SecurityContextLogoutHandler().logout(request, response, authentication);
    }

    @DeleteMapping("/auth/account")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOwnAccount(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) {
        if (authentication == null) {
            return;
        }
        AppUser user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found"));
        authUseCase.deleteOwnAccount(user);
        new SecurityContextLogoutHandler().logout(request, response, authentication);
    }

    @GetMapping("/auth/me")
    public SessionStateResponse me(Principal principal) {
        // Este endpoint le permite al frontend saber si ya hay sesión abierta al
        // refrescar la página.
        if (principal == null) {
            return SessionStateResponse.anonymous(authUseCase.requiresBootstrap());
        }
        AppUser user = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found"));
        if (!user.active()) {
            return SessionStateResponse.anonymous(authUseCase.requiresBootstrap());
        }
        return SessionStateResponse.authenticated(authUseCase.requiresBootstrap(), user);
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionUserResponse register(@Valid @RequestBody RegisterRequest request, HttpServletRequest httpServletRequest) {
        AppUser created = authUseCase.register(request.fullName(), request.email(), request.password());
        authenticateIntoSession(created.email(), request.password(), httpServletRequest);
        return SessionUserResponse.from(created);
    }

    @GetMapping("/admin/users")
    public List<SessionUserResponse> listUsers() {
        return adminUserManagementUseCase.listUsers().stream()
                .map(SessionUserResponse::from)
                .toList();
    }

    @DeleteMapping("/admin/users/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable String userId, Principal principal) {
        AppUser admin = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException("Admin not found"));
        adminUserManagementUseCase.deleteUser(java.util.UUID.fromString(userId), admin);
    }

    @GetMapping("/admin/invitations")
    public List<InvitationResponse> listInvitations() {
        return adminUserManagementUseCase.listInvitations().stream()
                .map(InvitationResponse::from)
                .toList();
    }

    @PostMapping("/admin/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    public InvitationResponse createInvitation(@Valid @RequestBody CreateInvitationRequest request, Principal principal) {
        AppUser admin = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException("Admin not found"));
        return InvitationResponse.from(authUseCase.createInvitation(request.email(), request.role(), admin));
    }

    private Authentication authenticateIntoSession(String email, String password, HttpServletRequest request) {
        // Se construye a mano el contexto de seguridad para que Spring lo guarde
        // en la sesión del request actual.
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email.toLowerCase().trim(), password)
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        request.getSession(true).setAttribute("SPRING_SECURITY_CONTEXT", context);
        return authentication;
    }

    public record BootstrapStatusResponse(boolean requiresBootstrap) {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {
    }

    public record RegisterRequest(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @NotBlank String password
    ) {
    }

    public record CreateInvitationRequest(
            @NotBlank @Email String email,
            @NotNull UserRole role
    ) {
    }

    public record SessionUserResponse(
            String id,
            String fullName,
            String email,
            UserRole role
    ) {
        public static SessionUserResponse from(AppUser user) {
            return new SessionUserResponse(user.id().toString(), user.fullName(), user.email(), user.role());
        }
    }

    public record SessionStateResponse(
            boolean authenticated,
            boolean requiresBootstrap,
            SessionUserResponse user
    ) {
        public static SessionStateResponse anonymous(boolean requiresBootstrap) {
            return new SessionStateResponse(false, requiresBootstrap, null);
        }

        public static SessionStateResponse authenticated(boolean requiresBootstrap, AppUser user) {
            return new SessionStateResponse(true, requiresBootstrap, SessionUserResponse.from(user));
        }
    }

    public record InvitationResponse(
            String id,
            String email,
            UserRole role,
            String invitedByUserId,
            String createdAt,
            String expiresAt,
            boolean used
    ) {
        public static InvitationResponse from(UserInvitation invitation) {
            return new InvitationResponse(
                    invitation.id().toString(),
                    invitation.email(),
                    invitation.role(),
                    invitation.invitedByUserId().toString(),
                    invitation.createdAt().toString(),
                    invitation.expiresAt().toString(),
                    invitation.isUsed()
            );
        }
    }
}
