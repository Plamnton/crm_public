package com.crm.chatwootcrm.adapter.in.rest;

import com.crm.chatwootcrm.application.port.out.UserRepository;
import com.crm.chatwootcrm.domain.model.AppUser;
import com.crm.chatwootcrm.domain.model.UserRole;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
public class UsersController {

    private final UserRepository userRepository;
    private final CurrentUserResolver currentUserResolver;

    public UsersController(UserRepository userRepository, CurrentUserResolver currentUserResolver) {
        this.userRepository = userRepository;
        this.currentUserResolver = currentUserResolver;
    }

    @GetMapping("/assignees")
    public List<UserSummaryResponse> listAssignees(Principal principal) {
        AppUser currentUser = currentUserResolver.require(principal);

        if (currentUser.role() == UserRole.JUNIOR) {
            return List.of();
        }

        return userRepository.findAll().stream()
                .filter(AppUser::active)
                .filter(user -> switch (currentUser.role()) {
                    case ADMIN -> true;
                    case SENIOR -> user.role() == UserRole.JUNIOR;
                    case JUNIOR -> false;
                })
                .sorted(Comparator.comparing(AppUser::fullName))
                .map(UserSummaryResponse::from)
                .toList();
    }

    public record UserSummaryResponse(
            String id,
            String fullName,
            UserRole role
    ) {
        public static UserSummaryResponse from(AppUser user) {
            return new UserSummaryResponse(user.id().toString(), user.fullName(), user.role());
        }
    }
}
