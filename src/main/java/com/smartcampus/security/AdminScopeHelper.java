package com.smartcampus.security;

import com.smartcampus.entity.User;
import com.smartcampus.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import java.util.Optional;

/**
 * Helper for enforcing Global Admin (department == null) vs. Department Admin / HOD
 * (department != null) isolation across department-owned operations.
 */
public final class AdminScopeHelper {

    private AdminScopeHelper() {
    }

    public static boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    /**
     * Returns the assigned department when the authenticated caller is a Department Admin / HOD.
     * Returns {@link Optional#empty()} for Global Admins (department is null/blank) or non-admin callers.
     */
    public static Optional<String> resolveRestrictedAdminDepartment(
            Authentication authentication,
            UserRepository userRepository) {
        if (!isAdmin(authentication) || userRepository == null || authentication.getName() == null) {
            return Optional.empty();
        }
        return userRepository.findByUsername(authentication.getName())
                .map(User::getDepartment)
                .map(String::trim)
                .filter(dept -> !dept.isEmpty());
    }

    public static boolean matchesDepartment(String targetDepartment, Optional<String> restrictedDepartment) {
        if (restrictedDepartment.isEmpty()) {
            return true;
        }
        return targetDepartment != null && targetDepartment.trim().equalsIgnoreCase(restrictedDepartment.get());
    }

    public static void requireDepartmentAccess(
            String targetDepartment,
            Authentication authentication,
            UserRepository userRepository,
            String actionDescription) {
        Optional<String> restrictedDepartment = resolveRestrictedAdminDepartment(authentication, userRepository);
        if (!matchesDepartment(targetDepartment, restrictedDepartment)) {
            throw new AccessDeniedException(
                    "Department Admin (" + restrictedDepartment.get() + ") cannot " + actionDescription
                            + " in department '" + targetDepartment + "'");
        }
    }
}
