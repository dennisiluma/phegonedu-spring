package com.phegonedu.course.controller;

import com.phegonedu.course.dto.CouponSalesReport;
import com.phegonedu.course.dto.CouponSalesSummary;
import com.phegonedu.course.service.CouponSalesService;
import com.phegonedu.response.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/coupon-sales")
@RequiredArgsConstructor
public class CouponSalesController {

    private final CouponSalesService couponSalesService;

    @GetMapping("/by-code/{couponCode}")
    public ResponseEntity<Response<CouponSalesReport>> getSalesByCouponCode(
            @PathVariable String couponCode) {
        return ResponseEntity.ok(couponSalesService.getSalesByCouponCode(couponCode));
    }


    @GetMapping("/summary")
    public ResponseEntity<Response<Page<CouponSalesSummary>>> getCouponSalesSummary(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        return ResponseEntity.ok(couponSalesService.getCouponSalesSummary(page, size));
    }

}