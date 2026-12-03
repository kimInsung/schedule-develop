package com.example.scheduledevelop.user.dto;

import com.example.scheduledevelop.user.entity.User;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Response payload for successful login (POST /api/login), excluding password and audit timestamps per spec.
 */
@Getter
@AllArgsConstructor
public class LoginResponseDto {

    private final Long id;
    private final String username;
    private final String email;

    public static LoginResponseDto from(User user) {
        return new LoginResponseDto(
                user.getId(),
                user.getUsername(),
                user.getEmail()
        );
    }
}
