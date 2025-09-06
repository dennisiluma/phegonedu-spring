package com.phegon.auth_user.controller;


import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequiredArgsConstructor
public class OAuthController {

    @GetMapping("/login/google")
    public void startGoogleLogin(HttpServletResponse response) throws IOException {
        // We'll redirect to the default Spring Security endpoint
        response.sendRedirect("/oauth2/authorization/google");
    }

}
