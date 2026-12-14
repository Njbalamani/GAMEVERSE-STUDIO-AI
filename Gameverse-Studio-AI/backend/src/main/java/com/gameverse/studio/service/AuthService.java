package com.gameverse.studio.service;

import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.domain.User;
import com.gameverse.studio.repository.UserRepository;
import com.gameverse.studio.security.CurrentUserService;
import com.gameverse.studio.security.JwtService;
import com.gameverse.studio.web.ApiException;
import com.gameverse.studio.web.dto.Dtos;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AuthService {

    private static final Set<String> SELF_SERVICE_ROLES = Set.of(
            "MANAGER", "DESIGNER", "DEVELOPER", "ARTIST", "TESTER", "VIEWER");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       CurrentUserService currentUserService, AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
    }

    @Transactional
    public Dtos.AuthResponse register(Dtos.RegisterRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByUsername(username)) {
            throw ApiException.conflict("Username is already taken");
        }
        if (userRepository.existsByEmail(email)) {
            throw ApiException.conflict("Email is already registered");
        }
        String role = request.role() == null || request.role().isBlank()
                ? "DESIGNER" : request.role().trim().toUpperCase(Locale.ROOT);
        if (!SELF_SERVICE_ROLES.contains(role)) {
            throw ApiException.badRequest("Role must be one of " + SELF_SERVICE_ROLES);
        }
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName() == null || request.displayName().isBlank()
                ? username : request.displayName().trim());
        user.setTitle(request.title());
        user.getRoles().add("ROLE_" + role);
        user.setEnabled(true);
        user = userRepository.save(user);
        auditService.logAs(username, "USER_REGISTERED", "User", user.getId(), null, "Self-service registration");
        return issue(user);
    }

    public Dtos.AuthResponse login(Dtos.LoginRequest request) {
        User user = userRepository.findByUsernameOrEmail(request.usernameOrEmail().trim().toLowerCase(Locale.ROOT),
                        request.usernameOrEmail().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        if (!user.isEnabled()) {
            throw ApiException.forbidden("Account is disabled");
        }
        auditService.logAs(user.getUsername(), "USER_LOGIN", "User", user.getId(), null, "Interactive login");
        return issue(user);
    }

    public Dtos.UserDto me() {
        return toDto(currentUserService.require());
    }

    public List<Dtos.UserDto> listUsers() {
        return userRepository.findAll().stream().map(this::toDto).toList();
    }

    private Dtos.AuthResponse issue(User user) {
        List<String> roles = new ArrayList<>(user.getRoles());
        String token = jwtService.generateToken(user.getId(), user.getUsername(), roles);
        Instant expiresAt = Instant.now().plusSeconds(jwtService.ttlMinutes() * 60);
        return new Dtos.AuthResponse(token, expiresAt, toDto(user));
    }

    public Dtos.UserDto toDto(User user) {
        return new Dtos.UserDto(user.getId(), user.getUsername(), user.getEmail(), user.getDisplayName(),
                user.getTitle(), user.getAvatarColor(), new ArrayList<>(user.getRoles()), user.isEnabled(),
                user.getCreatedAt());
    }

    public String primaryRole(User user) {
        return user.getRoles().stream()
                .filter(role -> !role.equals("ROLE_USER"))
                .map(role -> role.startsWith("ROLE_") ? role.substring(5) : role)
                .findFirst().orElse(Enums.ProjectRole.VIEWER.name());
    }
}
