package com.phegon.location.services;

import com.phegon.response.Response;
import jakarta.servlet.http.HttpServletRequest;

public interface LocationService {

    Response<String> getClientCountryByIp(HttpServletRequest request);
    Response<String> getClientCurrencyByIp(HttpServletRequest request);
}
