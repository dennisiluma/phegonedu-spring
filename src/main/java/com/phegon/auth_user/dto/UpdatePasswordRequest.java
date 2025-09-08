package com.phegon.auth_user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdatePasswordRequest {

    private String oldPassword;

    @NotBlank(message = "New Password is required")
    private String newPassword;
}
