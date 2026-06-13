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


@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityFilter {

    private final AuthFilter authFilter;
    private final CustomAccessDenialHandler customAccessDenialHandler;
    private final CustomAuthenticationEntryPoint customAuthenticationEntryPoint;
    private final CustomOAuth2SuccessHandler customOAuth2SuccessHandler;
    private final CustomOAuth2FailureHandler customOAuth2FailureHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) {

        try {
            httpSecurity
                    .csrf(AbstractHttpConfigurer::disable)
                    .cors(Customizer.withDefaults())
                    .exceptionHandling(ex ->
                            ex.accessDeniedHandler(customAccessDenialHandler).authenticationEntryPoint(customAuthenticationEntryPoint))
                    .authorizeHttpRequests(req -> req.requestMatchers("/api/auth/**", "/api/categories/**", "/api/courses/**", "/api/sections/**", "/api/lectures/**", "/api/reviews/**", "/api/payments/**", "/api/users/public/**", "/api/health/**", "/api/contact/**", "/upload-progress/**", "/topic/**", "/api/certificates/**", "/api/newsletter/**", "/api/location/**", "/api/lunchpad/**").permitAll()
                            // Permit access to the OAuth2 login endpoints
                            .requestMatchers("/login/google").permitAll()
                            .anyRequest().authenticated())

                    // --- this help for oauth2 login ---
                    .oauth2Login(oauth2 -> oauth2
//                            .loginPage("/oauth2/authorization/google") // Use Spring's default login page
                            .successHandler(customOAuth2SuccessHandler)
                            .failureHandler(customOAuth2FailureHandler))

                    .logout(logout -> logout
                            .logoutUrl("/api/auth/logout")
                            .logoutSuccessUrl("/api/courses") // Redirect to homepage after logout
                            .invalidateHttpSession(true)
                            .clearAuthentication(true)
                            .deleteCookies("JSESSIONID")
                            .permitAll())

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
}
