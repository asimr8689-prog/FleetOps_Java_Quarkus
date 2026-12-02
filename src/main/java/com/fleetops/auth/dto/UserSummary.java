package com.fleetops.auth.dto;

import com.fleetops.security.Role;

public record UserSummary(Long id, Long organizationId, String email, String fullName, Role role) {

    public static UserSummary from(com.fleetops.auth.User user) {
        return new UserSummary(user.id, user.organizationId, user.email, user.fullName, user.role);
    }
}
