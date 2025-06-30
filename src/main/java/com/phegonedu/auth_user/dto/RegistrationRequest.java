package com.phegonedu.auth_user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RegistrationRequest {

    @NotBlank(message = "FirstName is required")
    private String firstName;

    @NotBlank(message = "LastName is required")
    private String lastName;

    private String phoneNumber;

    private String country;
    private String currencyPrefix;

    @NotBlank(message = "Email is required")
    @Email
    private String email;

    private List<String> roles; // Changed from single role to list

    @NotBlank(message = "Password is required")
    private String password;

    private String referredByCode; // Add this field
}