package com.phegon.location.services;

import com.maxmind.geoip2.DatabaseReader;
import com.maxmind.geoip2.model.CountryResponse;
import com.phegon.auth_user.service.AuthService;
import com.phegon.response.Response;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.util.Map;

@Service
@Slf4j
public class LocationServiceImpl implements LocationService {

    private final DatabaseReader databaseReader;

    public LocationServiceImpl(@Lazy AuthService authService) {
        try {
            ClassPathResource resource = new ClassPathResource("geoip/GeoLite2-Country.mmdb");
            InputStream databaseStream = resource.getInputStream();
            this.databaseReader = new DatabaseReader.Builder(databaseStream).build();
        } catch (IOException e) {
            log.error("Failed to load GeoIP2 database from resources/geoip/GeoLite2-Country.mmdb", e);
            throw new RuntimeException("Could not initialize GeoIP database", e);
        }
    }


    @Override
    public Response<String> getClientCountryByIp(HttpServletRequest request) {

        String clientIP = getClientIP(request);
        String country = getCountryFromIP(clientIP);

        return Response.<String>builder()
                .statusCode(200)
                .message("Country Retrieved Successfully")
                .data(country)
                .build();
    }

    @Override
    public Response<String> getClientCurrencyByIp(HttpServletRequest request) {

        String clientIP = getClientIP(request);
        String country = getCountryFromIP(clientIP);

        String currencyPrefix = determineCurrencyPrefix(country);

        return Response.<String>builder()
                .statusCode(200)
                .message("Currency Retrieved Successfully")
                .data(currencyPrefix)
                .build();
    }

    private String determineCurrencyPrefix(String country) {
        // Map countries to currency prefixes
        Map<String, String> countryToCurrency = Map.of(
                "Nigeria", "NGN",
                "United States", "USD",
                "United Kingdom", "GBP",
                "Ghana", "GHS",
                "Kenya", "KES"
                // Add more mappings as needed
        );
        return countryToCurrency.getOrDefault(country, "USD");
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


    private String getCountryFromIP(String ip) {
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
