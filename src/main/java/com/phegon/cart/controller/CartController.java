package com.phegon.cart.controller;

import com.phegon.cart.dtos.CartDTO;
import com.phegon.cart.services.CartService;
import com.phegon.enrollment.services.EnrollmentService;
import com.phegon.response.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final EnrollmentService enrollmentService;

    @PostMapping("/add/{courseId}")
    public ResponseEntity<Response<?>> addCourse(@PathVariable Long courseId) {
        return ResponseEntity.ok(cartService.addCourseToCart(courseId));
    }

    @DeleteMapping("/remove/{courseId}")
    public ResponseEntity<Response<?>> removeCourse(@PathVariable Long courseId) {
        return ResponseEntity.ok(cartService.removeCourseFromCart(courseId));
    }

    @GetMapping
    public ResponseEntity<Response<CartDTO>> getShoppingCart() {
        return ResponseEntity.ok(cartService.getShoppingCart());
    }

    @DeleteMapping("/clear")
    public ResponseEntity<Response<?>> clearCart() {
        return ResponseEntity.ok(cartService.clearShoppingCart());
    }

}