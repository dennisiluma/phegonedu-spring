package com.phegonedu.auth_user.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.phegonedu.enums.AuthProvider;
import com.phegonedu.role.dto.RoleDTO;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;


@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserDTO {

    private Long id;
    private String firstName;
    private String lastName;
    private String phoneNumber;
    private String country;
    private String currencyPrefix;
    private String email;
    private String profileUrl;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    private Boolean isActive;
    private String about;

    private List<RoleDTO> roles;
    private List<UserSocialLinkDTO> userLinks;
    private AuthProvider authProvider;
    //    private CartDTO cart;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private MultipartFile file;


}