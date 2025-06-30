package com.phegonedu.auth_user.controller;

import com.phegonedu.auth_user.dto.LoginRequest;
import com.phegonedu.auth_user.dto.LoginResponse;
import com.phegonedu.auth_user.dto.RegistrationRequest;
import com.phegonedu.auth_user.service.AuthService;
import com.phegonedu.response.Response;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<Response<?>> registerUser(@RequestBody @Valid RegistrationRequest request) {
        return ResponseEntity.ok(authService.registerUser(request));
    }

    @PostMapping("/login")
    public ResponseEntity<Response<LoginResponse>> loginUser(@RequestBody @Valid LoginRequest request) {
        return ResponseEntity.ok(authService.loginUser(request));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Response<?>> forgotPassword(@RequestParam String email) {
        return ResponseEntity.ok(authService.forgetPassword(email));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Response<?>> resetPassword(
            @RequestParam String code,
            @RequestParam String newPassword) {
        return ResponseEntity.ok(authService.updatePasswordViaResetCode(code, newPassword));
    }

}
