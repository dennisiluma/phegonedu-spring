package com.phegon.location.controller;


import com.phegon.location.services.LocationService;
import com.phegon.response.Response;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/location")
@RequiredArgsConstructor
public class LocationController {

    private final LocationService locationService;

    @GetMapping("/country")
    public ResponseEntity<Response<String>> getClientCountry(HttpServletRequest request) {
        return ResponseEntity.ok(locationService.getClientCountryByIp(request));
    }

    @GetMapping("/currency")
    public ResponseEntity<Response<String>> getClientCurrency(HttpServletRequest request) {
        return ResponseEntity.ok(locationService.getClientCurrencyByIp(request));
    }
}
