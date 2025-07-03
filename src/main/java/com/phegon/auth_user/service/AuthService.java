package com.phegon.auth_user.service;

import com.phegon.auth_user.dto.LoginRequest;
import com.phegon.auth_user.dto.LoginResponse;
import com.phegon.auth_user.dto.RegistrationRequest;
import com.phegon.response.Response;

public interface AuthService {

    Response<?> registerUser(RegistrationRequest registrationRequest);

    Response<LoginResponse> loginUser(LoginRequest loginRequest);

    Response<?> forgetPassword(String email);

    Response<?> updatePasswordViaResetCode(String code, String newPassword);

}
