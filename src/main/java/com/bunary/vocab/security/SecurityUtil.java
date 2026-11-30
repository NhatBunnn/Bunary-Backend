package com.bunary.vocab.security;

import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;

@Service
public class SecurityUtil {
    private final JwtUtil jwtUtil;

    public SecurityUtil(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    public UUID getCurrentUserId() {
        return UUID.fromString(getCurrentUser().get());
    }

    public Optional<String> getCurrentUser() {
        SecurityContext securityContext = SecurityContextHolder.getContext();
        return Optional.ofNullable(extractPrincipal(securityContext.getAuthentication()));
    }

    private String extractPrincipal(Authentication authentication) {
        if (authentication == null) {
            return null;
        } else if (authentication.getPrincipal() instanceof UserDetails springSecurityUser) {
            return springSecurityUser.getUsername();
        } else if (authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        } else if (authentication.getPrincipal() instanceof String s) {
            return s;
        }
        return null;
    }

    public boolean hasRole(String role) {
        return getCurrentUserRoles().contains(role);
    }

    public boolean hasAuthority(String authority) {
        return getCurrentUserRoles().contains(authority);
    }

    /**
     * Checks whether the current authenticated user is the resource owner or holds ROLE_ADMIN.
     * Throws ApiException(FORBIDDEN) if unauthenticated or unauthorized.
     */
    public void checkOwnerOrAdmin(UUID ownerId) {
        String currentUserStr = getCurrentUser().orElse(null);
        if (currentUserStr == null) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        UUID currentUserId = UUID.fromString(currentUserStr);
        boolean isOwner = ownerId != null && ownerId.equals(currentUserId);
        boolean isAdmin = hasRole("ROLE_ADMIN");
        if (!isOwner && !isAdmin) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
    }

    public Set<String> getCurrentUserRoles() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getAuthorities() == null) {
            return Collections.emptySet();
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }

}
