package com.phegonedu.auth_user.service;

import com.phegonedu.auth_user.dto.LoginRequest;
import com.phegonedu.auth_user.dto.LoginResponse;
import com.phegonedu.auth_user.dto.RegistrationRequest;
import com.phegonedu.response.Response;

public interface AuthService {

    Response<?> registerUser(RegistrationRequest registrationRequest);

    Response<LoginResponse> loginUser(LoginRequest loginRequest);

    Response<?> forgetPassword(String email);

    Response<?> updatePasswordViaResetCode(String code, String newPassword);

}
