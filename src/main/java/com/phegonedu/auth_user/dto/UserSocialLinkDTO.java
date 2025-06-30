package com.phegonedu.auth_user.dto;

import com.phegonedu.enums.SocialLinkType;
import lombok.Data;

@Data
public class UserSocialLinkDTO {

    private Long id;

    private SocialLinkType socialLinkType;

    private String url;


}