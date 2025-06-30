package com.phegonedu.course.service;

import com.phegonedu.course.dto.CouponDTO;
import com.phegonedu.course.dto.CouponValidationRequest;
import com.phegonedu.course.dto.CouponValidationResponse;
import com.phegonedu.response.Response;
import org.springframework.data.domain.Page;

public interface CouponService {

    Response<CouponDTO> createCoupon(CouponDTO couponDTO);

    Response<CouponDTO> getCouponById(Long id);

    Response<CouponDTO> getCouponByCode(String code);

    Response<Page<CouponDTO>> getAllCoupons(int page, int size);

    Response<CouponDTO> updateCoupon(Long id, CouponDTO couponDTO);

    Response<?> deleteCoupon(Long id);

    Response<?> toggleCouponActiveStatus(Long id, boolean isActive);

    // NEW: Method for frontend to validate and calculate discount
    Response<CouponValidationResponse> validateAndCalculateDiscount(CouponValidationRequest request);

    Response<Page<CouponDTO>> getInstructorCoupons(int page, int size); // Ensure this is also in the interface
}