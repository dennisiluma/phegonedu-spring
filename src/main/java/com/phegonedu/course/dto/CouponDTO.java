package com.phegonedu.course.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CouponDTO {


    private Long id;

    private String code;

    @NotNull(message = "Discount percentage cannot be null")
    @DecimalMin(value = "0.0001", inclusive = false, message = "Discount percentage must be greater than 0")
    @DecimalMax(value = "1.0000", message = "Discount percentage cannot exceed 100%")
    // Discount percentage as a decimal (e.g., 0.50 for 50%, 0.25 for 25%)
    private BigDecimal discountPercentage;

    private String discountPercentageString;// this will be sued to return the physicalStringValue

    private boolean isActive;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expirationDate;

    @NotNull(message = "Applicable course ID cannot be null")
    private Long applicableCourseId;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;


}