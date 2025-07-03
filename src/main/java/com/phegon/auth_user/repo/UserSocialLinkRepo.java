package com.phegon.auth_user.repo;

import com.phegon.auth_user.entity.UserSocialLink;
import org.springframework.data.jpa.repository.JpaRepository;


public interface UserSocialLinkRepo extends JpaRepository<UserSocialLink, Long> {
}
