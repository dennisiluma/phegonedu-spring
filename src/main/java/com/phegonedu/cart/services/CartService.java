package com.phegonedu.cart.services;

import com.phegonedu.cart.dtos.CartDTO;
import com.phegonedu.response.Response;


public interface CartService {
    Response<?> addCourseToCart(Long courseId);

    Response<?> removeCourseFromCart(Long courseId);

    Response<CartDTO> getShoppingCart();

    Response<?> clearShoppingCart();
}