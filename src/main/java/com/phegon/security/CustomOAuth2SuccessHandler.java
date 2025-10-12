package com.phegon.security;


import com.maxmind.geoip2.DatabaseReader;
import com.maxmind.geoip2.exception.GeoIp2Exception;
import com.maxmind.geoip2.model.CountryResponse;
import com.phegon.auth_user.dto.LoginResponse;
import com.phegon.auth_user.service.AuthService;
import com.phegon.response.Response;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
@Slf4j
public class CustomOAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final AuthService authService;
    private final DatabaseReader databaseReader;

    public CustomOAuth2SuccessHandler(@Lazy AuthService authService) {
        this.authService = authService;
        // Load GeoLite2 database from resources/geoip directory
        try {
            ClassPathResource resource = new ClassPathResource("geoip/GeoLite2-Country.mmdb");
            InputStream databaseStream = resource.getInputStream();
            this.databaseReader = new DatabaseReader.Builder(databaseStream).build();
            log.info("GeoIP2 database loaded successfully from resources/geoip/");
        } catch (IOException e) {
            log.error("Failed to load GeoIP2 database from resources/geoip/GeoLite2-Country.mmdb", e);
            throw new RuntimeException("Could not initialize GeoIP database", e);
        }
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {

        String clientIP = getClientIP(request);
        String country = "Nigeria"; // Default fallback

        try {
            country = getCountryFromIP(clientIP);
            log.info("Determined country '{}' for IP: {}", country, clientIP);
        } catch (Exception e) {
            log.warn("Could not determine country from IP: {}, using default. Error: {}", clientIP, e.getMessage());
        }

        // This handler is executed after a successful OAuth2 login.
        if (authentication instanceof OAuth2AuthenticationToken oAuth2AuthenticationToken) {

            // Call your service layer to handle user registration/login and token generation

            Response<LoginResponse> authResponse = authService.loginRegisterByGoogleOAuth2(oAuth2AuthenticationToken, country);
            LoginResponse loginData = authResponse.getData();

            // Redirect to the frontend with the JWT token, ID, and roles as query parameters
            String token = loginData.getToken();
            Long id = loginData.getId();
            String roles = String.join(",", loginData.getRoles());

            String redirectUrl = "https://phegon.com/courses"
                    + "?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8)
                    + "&id=" + id
                    + "&roles=" + URLEncoder.encode(roles, StandardCharsets.UTF_8)
                    + "&country=" + country;

            response.sendRedirect(redirectUrl);
        } else {
            // Fallback for other authentication types
            response.sendRedirect("https://phegon.com/courses");
        }
    }


    private String getClientIP(HttpServletRequest request) {
        // Check X-Forwarded-For header first (for proxies/LB)
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader != null && !xfHeader.isEmpty()) {
            return xfHeader.split(",")[0].trim();
        }

        // Check other common headers
        String realIP = request.getHeader("X-Real-IP");
        if (realIP != null && !realIP.isEmpty()) {
            return realIP;
        }

        // Fallback to remote address
        return request.getRemoteAddr();
    }


    private String getCountryFromIP(String ip) throws IOException, GeoIp2Exception {
        if (ip == null || ip.isEmpty()) {
            return "Nigeria";
        }

        // Handle localhost addresses
        if (ip.equals("0:0:0:0:0:0:0:1") || ip.equals("127.0.0.1")) {
            return "Nigeria"; // Default for localhost
        }

        try {
            InetAddress ipAddress = InetAddress.getByName(ip);
            CountryResponse response = databaseReader.country(ipAddress);
            String country = response.getCountry().getName();

            // If country is null or empty, return default
            return (country == null || country.isEmpty()) ? "Nigeria" : country;

        } catch (Exception e) {
            log.error("Error getting country for IP {}: {}", ip, e.getMessage());
            return "Nigeria";
        }
    }
}
