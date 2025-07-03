package com.phegon.auth_user.dto;

import com.phegon.enums.SocialLinkType;
import lombok.Data;

@Data
public class UserSocialLinkDTO {

    private Long id;

    private SocialLinkType socialLinkType;

    private String url;


}