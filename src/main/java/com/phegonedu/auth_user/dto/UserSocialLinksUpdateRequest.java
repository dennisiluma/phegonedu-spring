package com.phegonedu.auth_user.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class UserSocialLinksUpdateRequest {
    // The list of social links to be updated/added/deleted for a user
    @NotNull(message = "Social links list cannot be null")
    @Valid // This ensures validation rules inside UserSocialLinkDTO are applied
    private List<UserSocialLinkDTO> userLinks;
}