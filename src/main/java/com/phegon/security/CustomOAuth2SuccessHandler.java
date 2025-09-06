package com.phegon.security;

import com.phegon.auth_user.dto.LoginResponse;
import com.phegon.auth_user.service.AuthService;
import com.phegon.response.Response;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
public class CustomOAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final AuthService authService;

    public CustomOAuth2SuccessHandler(@Lazy AuthService authService) {
        this.authService = authService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        System.out.println("Inside onAuthenticationSuccess()");
        // This handler is executed after a successful OAuth2 login.
        if (authentication instanceof OAuth2AuthenticationToken oAuth2AuthenticationToken) {

            // Call your service layer to handle user registration/login and token generation
            Response<LoginResponse> authResponse = authService.loginRegisterByGoogleOAuth2(oAuth2AuthenticationToken);
            LoginResponse loginData = authResponse.getData();

            // Redirect to the frontend with the JWT token, ID, and roles as query parameters
            String token = loginData.getToken();
            Long id = loginData.getId();
            String roles = String.join(",", loginData.getRoles());

            String redirectUrl = "http://localhost:4200/courses"
                    + "?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8)
                    + "&id=" + id
                    + "&roles=" + URLEncoder.encode(roles, StandardCharsets.UTF_8);

            response.sendRedirect(redirectUrl);
        } else {
            // Fallback for other authentication types
            response.sendRedirect("http://localhost:4200/courses");
        }
    }
}
