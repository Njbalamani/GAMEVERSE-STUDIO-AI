package com.gameverse.studio.security;

import com.gameverse.studio.domain.User;
import com.gameverse.studio.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = resolveToken(request);
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                Claims claims = jwtService.parse(token);
                String username = claims.getSubject();
                userRepository.findByUsername(username)
                        .filter(User::isEnabled)
                        .ifPresent(user -> {
                            List<SimpleGrantedAuthority> authorities = user.getRoles().stream()
                                    .map(role -> new SimpleGrantedAuthority(
                                            role.startsWith("ROLE_") ? role : "ROLE_" + role))
                                    .toList();
                            var authentication = new UsernamePasswordAuthenticationToken(
                                    user.getUsername(), null, authorities);
                            authentication.setDetails(user.getId());
                            SecurityContextHolder.getContext().setAuthentication(authentication);
                        });
            } catch (JwtException | IllegalArgumentException ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        if ("GET".equalsIgnoreCase(request.getMethod())) {
            String path = request.getRequestURI();
            if (path.endsWith("/content") || path.endsWith("/download")) {
                String queryToken = request.getParameter("access_token");
                if (queryToken != null && !queryToken.isBlank()) {
                    return queryToken;
                }
            }
        }
        return null;
    }
}
