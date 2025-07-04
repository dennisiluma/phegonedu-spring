package com.phegon.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                // List ALL your production frontend domains here
                .allowedOrigins("https://phegon.com", "https://www.phegon.com","https://phegondev.com","https://www.phegondev.com")
                // For local development, you might temporarily add localhost origins:
                // .allowedOrigins("https://phegon.com", "https://www.phegon.com", "http://localhost:4200", "http://127.0.0.1:4200")

                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS", "HEAD", "PATCH")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}