package com.gameverse.studio.security;

import com.gameverse.studio.domain.User;
import com.gameverse.studio.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Optional<User> optional() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return Optional.empty();
        }
        return userRepository.findByUsername(authentication.getName());
    }

    public User require() {
        return optional().orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
    }

    public String username() {
        return optional().map(User::getUsername).orElse("system");
    }

    public boolean hasRole(User user, String role) {
        String authority = "ROLE_" + role.toUpperCase(Locale.ROOT);
        return user.getRoles().stream()
                .map(r -> new SimpleGrantedAuthority(r.startsWith("ROLE_") ? r : "ROLE_" + r))
                .anyMatch(a -> a.getAuthority().equals(authority));
    }
}
