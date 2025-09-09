package com.phegon.auth_user.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class UserSocialLinksUpdateRequest {

    @NotNull(message = "Social links list cannot be null")
    @Valid // This ensures validation rules inside UserSocialLinkDTO are applied
    private List<UserSocialLinkDTO> userLinks;
}