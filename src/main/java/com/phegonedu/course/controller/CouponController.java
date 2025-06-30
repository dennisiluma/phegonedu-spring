package com.phegonedu.course.controller;

import com.phegonedu.course.dto.CouponDTO;
import com.phegonedu.course.dto.CouponValidationRequest;
import com.phegonedu.course.dto.CouponValidationResponse;
import com.phegonedu.course.service.CouponService;
import com.phegonedu.response.Response;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
@Slf4j
public class CouponController {

    private final CouponService couponService;

    /**
     * Creates a new coupon.
     * Accessible by ADMIN and INSTRUCTOR roles.
     * Instructors can only create coupons for courses they own.
     *
     * @param couponDTO The coupon data transfer object.
     * @return A response entity containing the created coupon DTO.
     */
    @PostMapping
    @PreAuthorize("hasAuthority('ADMIN') or hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<CouponDTO>> createCoupon(@Valid @RequestBody CouponDTO couponDTO) {
        Response<CouponDTO> response = couponService.createCoupon(couponDTO);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }

    /**
     * Retrieves a coupon by its ID.
     * Accessible by ADMIN and INSTRUCTOR roles.
     * Instructors can only retrieve coupons for courses they own.
     *
     * @param id The ID of the coupon.
     * @return A response entity containing the coupon DTO.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN') or hasAuthority('INSTRUCTOR')")
    // Consider if students should be able to look up coupons by ID, perhaps only by code. For now, restricted.
    public ResponseEntity<Response<CouponDTO>> getCouponById(@PathVariable Long id) {
        log.info("Received request to get coupon by ID: {}", id);
        Response<CouponDTO> response = couponService.getCouponById(id);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }

    /**
     * Retrieves a coupon by its code. This endpoint is public for validation by users.
     *
     * @param code The code of the coupon.
     * @return A response entity containing the coupon DTO.
     */
    @GetMapping("/code/{code}")
    public ResponseEntity<Response<CouponDTO>> getCouponByCode(@PathVariable String code) {
        log.info("Received request to get coupon by code: {}", code);
        Response<CouponDTO> response = couponService.getCouponByCode(code);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }

    /**
     * Retrieves all coupons (paginated).
     * Accessible only by ADMIN.
     *
     * @param page The page number (default 1).
     * @param size The number of items per page (default 10).
     * @return A response entity containing a page of coupon DTOs.
     */
    @GetMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Response<Page<CouponDTO>>> getAllCoupons(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int size) {
        log.info("Received request to get all coupons, page: {}, size: {}", page, size);
        Response<Page<CouponDTO>> response = couponService.getAllCoupons(page, size);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }

    /**
     * Retrieves coupons created by the currently logged-in instructor (paginated).
     * Accessible only by INSTRUCTOR.
     *
     * @param page The page number (default 1).
     * @param size The number of items per page (default 10).
     * @return A response entity containing a page of instructor's coupon DTOs.
     */
    @GetMapping("/instructor")
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<Page<CouponDTO>>> getInstructorCoupons(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int size) {
        log.info("Received request to get instructor coupons, page: {}, size: {}", page, size);
        Response<Page<CouponDTO>> response = couponService.getInstructorCoupons(page, size);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }


    /**
     * Updates an existing coupon.
     * Accessible by ADMIN and INSTRUCTOR roles.
     * Instructors can only update coupons for courses they own.
     *
     * @param id        The ID of the coupon to update.
     * @param couponDTO The updated coupon data transfer object.
     * @return A response entity containing the updated coupon DTO.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN') or hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<CouponDTO>> updateCoupon(
            @PathVariable Long id,
            @Valid @RequestBody CouponDTO couponDTO) {
        log.info("Received request to update coupon ID: {}", id);
        Response<CouponDTO> response = couponService.updateCoupon(id, couponDTO);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }

    /**
     * Deletes a coupon by its ID.
     * Accessible by ADMIN and INSTRUCTOR roles.
     * Instructors can only delete coupons for courses they own.
     *
     * @param id The ID of the coupon to delete.
     * @return A response entity indicating success or failure.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN') or hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<?>> deleteCoupon(@PathVariable Long id) {
        log.info("Received request to delete coupon ID: {}", id);
        Response<?> response = couponService.deleteCoupon(id);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }

    /**
     * Toggles the active status of a coupon.
     * Accessible by ADMIN and INSTRUCTOR roles.
     * Instructors can only toggle status of coupons for courses they own.
     *
     * @param id       The ID of the coupon.
     * @param isActive The new active status.
     * @return A response entity indicating success or failure.
     */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('ADMIN') or hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<?>> toggleCouponActiveStatus(
            @PathVariable Long id,
            @RequestParam boolean isActive) {
        log.info("Received request to toggle coupon ID: {} active status to {}", id, isActive);
        Response<?> response = couponService.toggleCouponActiveStatus(id, isActive);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }

    /**
     * Validates a coupon code and calculates the discounted amount for courses in the cart.
     * This endpoint is public and used by users in the cart.
     *
     * @param request Contains the coupon code, course IDs in cart, and currency.
     * @return A response entity containing the calculated discounted amount or an error message.
     */
    @PostMapping("/validate")
    public ResponseEntity<Response<CouponValidationResponse>> validateCoupon(
            @Valid @RequestBody CouponValidationRequest request) {
        log.info("Received request to validate coupon: {} for courses: {}", request.getCouponCode(), request.getCourseIds());
        Response<CouponValidationResponse> response = couponService.validateAndCalculateDiscount(request);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }
}