// src/main/java/com/phegonedu/course/util/CouponCodeGenerator.java
package com.phegonedu.course.service;

import com.phegonedu.course.entity.Course;
import com.phegonedu.course.repo.CouponRepository;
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



    /**
     * Generates a unique alphanumeric coupon code of 7 characters, excluding '0' and 'O'.
     * It ensures the generated code is unique across all existing coupons.
     * Retries up to a maximum number of attempts if a collision occurs.
     *
     * @param maxAttempts The maximum number of attempts to generate a unique code.
     * @return A unique coupon code.
     * @throws RuntimeException if a unique code cannot be generated after maxAttempts.
     */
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

    /**
     * Generates a random alphanumeric code of CODE_LENGTH.
     */
    private String generateCode() {
        return secureRandom.ints(CODE_LENGTH, 0, ALPHANUMERIC_CHARS.length())
                .mapToObj(ALPHANUMERIC_CHARS::charAt)
                .map(Object::toString)
                .collect(Collectors.joining());
    }

    /**
     * Generates a unique alphanumeric coupon code for a specific course,
     * ensuring it doesn't exist for that course already.
     *
     * @param applicableCourse The Course entity for which the coupon is being generated.
     * @param maxAttempts      The maximum number of attempts to generate a unique code.
     * @return A unique coupon code.
     * @throws RuntimeException if a unique code cannot be generated after maxAttempts.
     */
    public String generateUniqueCouponCodeForCourse(Course applicableCourse, int maxAttempts) {
        for (int i = 0; i < maxAttempts; i++) {
            String generatedCode = generateCode();
            // Check for uniqueness for this specific course
            // Assuming you have a method like findByCodeAndApplicableCourse in your CouponRepository
            if (couponRepository.findByCodeAndApplicableCourse(generatedCode, applicableCourse).isEmpty()) {
                return generatedCode;
            }
        }
        throw new RuntimeException("Failed to generate a unique coupon code for course ID " + applicableCourse.getId() + " after " + maxAttempts + " attempts.");
    }

    // You might also consider a method to generate a batch of unique codes
    // public Set<String> generateUniqueCouponCodes(int count, int maxAttemptsPerCode) { ... }
}