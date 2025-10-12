package com.phegon.auth_user.service;

import com.phegon.auth_user.dto.LoginRequest;
import com.phegon.auth_user.dto.LoginResponse;
import com.phegon.auth_user.dto.RegistrationRequest;
import com.phegon.response.Response;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;

public interface AuthService {

    Response<?> registerUser(RegistrationRequest registrationRequest);

    Response<LoginResponse> loginUser(LoginRequest loginRequest);

    Response<?> forgetPassword(String email);

    Response<?> updatePasswordViaResetCode(String code, String newPassword);

    Response<LoginResponse> loginRegisterByGoogleOAuth2(OAuth2AuthenticationToken authenticationToken, String countryFromIP);

}
