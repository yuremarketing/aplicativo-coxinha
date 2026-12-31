package com.coxinha.app.dto;

import com.coxinha.app.model.User;
import com.coxinha.app.model.UserRole;
import com.coxinha.app.security.CustomUserDetails;

public record AuthUserResponse(
        Long id,
        String name,
        String email,
        UserRole role
) {
    public static AuthUserResponse from(CustomUserDetails user) {
        return new AuthUserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }

    public static AuthUserResponse from(User user) {
        return new AuthUserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
