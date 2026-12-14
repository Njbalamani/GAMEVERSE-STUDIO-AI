package com.gameverse.studio.service;

import com.gameverse.studio.domain.Enums;
import com.gameverse.studio.domain.GameProject;
import com.gameverse.studio.domain.User;
import com.gameverse.studio.repository.ProjectMembershipRepository;
import com.gameverse.studio.web.ApiException;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class ProjectAccessService {

    private static final Set<Enums.ProjectRole> CONTRIBUTORS = Set.of(
            Enums.ProjectRole.OWNER, Enums.ProjectRole.MANAGER, Enums.ProjectRole.DESIGNER,
            Enums.ProjectRole.DEVELOPER, Enums.ProjectRole.ARTIST, Enums.ProjectRole.TESTER);

    private static final Set<Enums.ProjectRole> MANAGERS = Set.of(
            Enums.ProjectRole.OWNER, Enums.ProjectRole.MANAGER);

    private final ProjectMembershipRepository membershipRepository;

    public ProjectAccessService(ProjectMembershipRepository membershipRepository) {
        this.membershipRepository = membershipRepository;
    }

    public boolean isAdmin(User user) {
        return user.getRoles().stream().anyMatch(role -> {
            String normalized = role.startsWith("ROLE_") ? role.substring(5) : role;
            return "ADMIN".equalsIgnoreCase(normalized);
        });
    }

    public Enums.ProjectRole roleOf(GameProject project, User user) {
        if (project.getCreatedBy() != null && project.getCreatedBy().getId().equals(user.getId())) {
            return Enums.ProjectRole.OWNER;
        }
        return membershipRepository.findByProjectIdAndUserId(project.getId(), user.getId())
                .map(m -> m.getRole())
                .orElse(null);
    }

    public boolean canRead(GameProject project, User user) {
        return isAdmin(user) || roleOf(project, user) != null;
    }

    public void requireRead(GameProject project, User user) {
        if (!canRead(project, user)) {
            throw ApiException.forbidden("You do not have access to this project");
        }
    }

    public void requireContributor(GameProject project, User user) {
        if (isAdmin(user)) {
            return;
        }
        Enums.ProjectRole role = roleOf(project, user);
        if (role == null || !CONTRIBUTORS.contains(role)) {
            throw ApiException.forbidden("Your project role does not allow content changes");
        }
    }

    public void requireManager(GameProject project, User user) {
        if (isAdmin(user)) {
            return;
        }
        Enums.ProjectRole role = roleOf(project, user);
        if (role == null || !MANAGERS.contains(role)) {
            throw ApiException.forbidden("Manager or owner role is required for this action");
        }
    }

    public void requireOwnerOrAdmin(GameProject project, User user) {
        if (isAdmin(user)) {
            return;
        }
        if (project.getCreatedBy() == null || !project.getCreatedBy().getId().equals(user.getId())) {
            throw ApiException.forbidden("Only the project owner or a studio admin can perform this action");
        }
    }
}
