package com.phegon.security;

import com.phegon.exceptions.BadRequestException;
import com.phegon.exceptions.CustomAccessDenialHandler;
import com.phegon.exceptions.CustomAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;


@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityFilter {

    private final AuthFilter authFilter;
    private final CustomAccessDenialHandler customAccessDenialHandler;
    private final CustomAuthenticationEntryPoint customAuthenticationEntryPoint;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) {

        try {
            httpSecurity
                    .csrf(AbstractHttpConfigurer::disable)
                    .cors(Customizer.withDefaults())
//                    .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                    .exceptionHandling(ex ->
                            ex.accessDeniedHandler(customAccessDenialHandler).authenticationEntryPoint(customAuthenticationEntryPoint))
                    .authorizeHttpRequests(req -> req.requestMatchers("/api/auth/**", "/api/categories/**", "/api/courses/**", "/api/sections/**", "/api/lectures/**", "/api/reviews/**", "/api/payments/**", "/api/users/public/**", "/api/health/**", "/api/contact/**").permitAll()
//                            .authorizeHttpRequests(req -> req.requestMatchers("/api/auth/**", "/swagger-ui.html", "/api/categories", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                            .anyRequest().authenticated())
                    .sessionManagement(mag -> mag.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .addFilterBefore(authFilter, UsernamePasswordAuthenticationFilter.class);

            return httpSecurity.build();

        } catch (Exception e) {
            throw new BadRequestException("Security CSRF validation failure");
        }
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
//
//
//    // Define the CorsConfigurationSource bean that Spring Security will use
//    @Bean
//    public UrlBasedCorsConfigurationSource corsConfigurationSource() {
//        CorsConfiguration configuration = new CorsConfiguration();
//
//        // List ALL your production frontend domains here
//        configuration.setAllowedOrigins(Arrays.asList(
//                "https://phegon.com",
//                "https://www.phegon.com",
//                "https://phegondev.com",
//                "https://www.phegondev.com"
//                // For local development, temporarily add these:
//                // "http://localhost:4200",
//                // "http://127.0.0.1:4200"
//        ));
//
//        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "HEAD", "PATCH"));
//        configuration.setAllowedHeaders(List.of("*")); // Or specific headers
//        configuration.setAllowCredentials(true);
//        configuration.setMaxAge(3600L); // Cache preflight for 1 hour
//
//        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
//        // Register this CORS configuration for your API paths
////        source.registerCorsConfiguration("/api/**", configuration);
//        source.registerCorsConfiguration("/**", configuration);
//        return source;
//    }



    //best for oauth2
//    @Bean
//    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception{
//        httpSecurity.csrf(csrf ->
//                        csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
//                                .ignoringRequestMatchers("/api/auth/public/**")
//                )
//                .cors(Customizer.withDefaults())
//                .exceptionHandling(ex ->
//                        ex.accessDeniedHandler(customAccessDenialHandler).authenticationEntryPoint(customAuthenticationEntryPoint))
//                .authorizeHttpRequests(req -> req.requestMatchers("/api/auth/**","/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/**").permitAll()
//                        .anyRequest().authenticated())
//                .sessionManagement(mag -> mag.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
//                .addFilterBefore(authFilter, UsernamePasswordAuthenticationFilter.class);
//
//        return httpSecurity.build();
//    }


}
