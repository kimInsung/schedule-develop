package com.example.scheduledevelop.user.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Request payload for user registration (POST /api/users/signup).
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class UserSignupRequestDto {

    private String username;
    private String email;
    private String password;
}
