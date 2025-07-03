package com.phegon.cart.dtos;

import com.phegon.course.dto.CourseDTO;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class CartDTO {

    private Long id;
    private Long userId; // Or however you identify the user
    private List<CourseDTO> courses;
    private BigDecimal totalAmount;
}