package com.phegon.cart.services;

import com.phegon.cart.dtos.CartDTO;
import com.phegon.response.Response;


public interface CartService {
    Response<?> addCourseToCart(Long courseId);

    Response<?> removeCourseFromCart(Long courseId);

    Response<CartDTO> getShoppingCart();

    Response<?> clearShoppingCart();
}