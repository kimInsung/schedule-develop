package com.example.scheduledevelop.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Request payload for partial user profile update (PATCH /api/users/{userId}).
 * Uses null-tolerant @Size and @Email only (no @NotBlank) so omitted fields remain null;
 * non-null blank checks and at-least-one-field validation are enforced in UserService.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateRequestDto {

    @Size(max = 255, message = "유저명은 255자 이하여야 합니다.")
    private String username;

    @Email(message = "올바른 이메일 형식이 아닙니다.")
    @Size(max = 255, message = "이메일은 255자 이하여야 합니다.")
    private String email;
}
