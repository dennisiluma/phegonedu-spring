package com.phegonedu.auth_user.repo;

import com.phegonedu.auth_user.entity.UserSocialLink;
import org.springframework.data.jpa.repository.JpaRepository;


public interface UserSocialLinkRepo extends JpaRepository<UserSocialLink, Long> {
}
