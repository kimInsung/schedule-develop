package com.example.scheduledevelop.user.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Request payload for partial user profile update (PATCH /api/users/{userId}).
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateRequestDto {

    private String username;
    private String email;
}
