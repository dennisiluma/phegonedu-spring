package com.phegon.course.service;

import com.phegon.course.entity.Course;
import com.phegon.course.repo.CouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CouponCodeGenerator {

    private static final String ALPHANUMERIC_CHARS = "ABCDEFGHIJKLMNPQRSTUVWXYZ123456789"; // Excludes 0 and O
    private static final int CODE_LENGTH = 7;
    private static final SecureRandom secureRandom = new SecureRandom();

    private final CouponRepository couponRepository;

    public String generateUniqueCouponCode(int maxAttempts) {
        for (int i = 0; i < maxAttempts; i++) {
            String generatedCode = generateCode();
            // Check for global uniqueness
            if (couponRepository.findByCode(generatedCode).isEmpty()) {
                return generatedCode;
            }
        }
        throw new RuntimeException("Failed to generate a unique coupon code after " + maxAttempts + " attempts.");
    }


    private String generateCode() {
        return secureRandom.ints(CODE_LENGTH, 0, ALPHANUMERIC_CHARS.length())
                .mapToObj(ALPHANUMERIC_CHARS::charAt)
                .map(Object::toString)
                .collect(Collectors.joining());
    }


    public String generateUniqueCouponCodeForCourse(Course applicableCourse, int maxAttempts) {
        for (int i = 0; i < maxAttempts; i++) {
            String generatedCode = generateCode();
            // Check for uniqueness for this specific course
            if (couponRepository.findByCodeAndApplicableCourse(generatedCode, applicableCourse).isEmpty()) {
                return generatedCode;
            }
        }
        throw new RuntimeException("Failed to generate a unique coupon code for course ID " + applicableCourse.getId() + " after " + maxAttempts + " attempts.");
    }

}