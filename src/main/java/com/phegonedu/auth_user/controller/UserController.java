package com.phegonedu.auth_user.controller;


import com.phegonedu.auth_user.dto.UpdatePasswordRequest;
import com.phegonedu.auth_user.dto.UserDTO;
import com.phegonedu.auth_user.dto.UserSocialLinksUpdateRequest;
import com.phegonedu.auth_user.service.UserService;
import com.phegonedu.response.Response;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    @GetMapping("/all")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Response<List<UserDTO>>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PutMapping(value = "/update", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Response<?>> updateOwnAccount(
            @ModelAttribute UserDTO userDTO,
            @RequestPart(value = "file", required = false) MultipartFile file) {

        userDTO.setFile(file);
        return ResponseEntity.ok(userService.updateOwnAccount(userDTO));
    }


    @DeleteMapping("/deactivate")
    public ResponseEntity<Response<?>> deactivateOwnAccount() {
        return ResponseEntity.ok(userService.deactivateOwnAccount());
    }

    @GetMapping("/account")
    public ResponseEntity<Response<UserDTO>> getOwnAccountDetails() {
        return ResponseEntity.ok(userService.getOwnAccountDetails());
    }


    @GetMapping("/public/{userId}")
    public ResponseEntity<Response<UserDTO>> getPublicProfile(@PathVariable Long userId) {
        return ResponseEntity.ok(userService.getPublicProfile(userId));
    }

    @PutMapping("/update-password")
    public ResponseEntity<Response<?>> updatePassword(@RequestBody @Valid UpdatePasswordRequest updatePasswordRequest) {
        return ResponseEntity.ok(userService.updatePassword(updatePasswordRequest));
    }

    @PutMapping("/social-links")
    public ResponseEntity<Response<?>> updateUserSocialLinks(
            @RequestBody @Valid UserSocialLinksUpdateRequest request) {
        return ResponseEntity.ok(userService.updateUserSocialLinks(request.getUserLinks()));
    }


}
