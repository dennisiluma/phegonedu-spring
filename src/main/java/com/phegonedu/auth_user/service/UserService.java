package com.phegonedu.auth_user.service;

import com.phegonedu.auth_user.dto.UpdatePasswordRequest;
import com.phegonedu.auth_user.dto.UserDTO;
import com.phegonedu.auth_user.dto.UserSocialLinkDTO;
import com.phegonedu.auth_user.entity.User;
import com.phegonedu.response.Response;

import java.util.List;

public interface UserService {

    Response<List<UserDTO>> getAllUsers();

    Response<UserDTO> getOwnAccountDetails();

    User getCurrentLoggedInUser();

    Response<?> updateOwnAccount(UserDTO userDTO);

    Response<?> deactivateOwnAccount();

    Response<?> updatePassword(UpdatePasswordRequest updatePasswordRequest);

    Response<UserDTO> getPublicProfile(Long userId);

    Response<?> updateUserSocialLinks(List<UserSocialLinkDTO> socialLinkDTOS);


}
