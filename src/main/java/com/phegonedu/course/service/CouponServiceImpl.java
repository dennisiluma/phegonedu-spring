package com.phegonedu.course.service;

import com.phegonedu.auth_user.entity.User;
import com.phegonedu.auth_user.service.UserService;
import com.phegonedu.course.dto.CouponDTO;
import com.phegonedu.course.dto.CouponValidationRequest;
import com.phegonedu.course.dto.CouponValidationResponse;
import com.phegonedu.course.entity.Coupon;
import com.phegonedu.course.entity.Course;
import com.phegonedu.course.repo.CouponRepository;
import com.phegonedu.course.repo.CourseRepository;
import com.phegonedu.enums.PaymentCurrency;
import com.phegonedu.exceptions.BadRequestException;
import com.phegonedu.exceptions.NotFoundException;
import com.phegonedu.exceptions.PaymentException;
import com.phegonedu.exceptions.UnauthorizedAccessException;
import com.phegonedu.response.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CouponServiceImpl implements CouponService {

    private final CouponRepository couponRepository;
    private final ModelMapper modelMapper;
    private final UserService userService;
    private final CourseRepository courseRepository;
    private final CouponCodeGenerator couponCodeGenerator;


    @Override
    @Transactional
    public Response<CouponDTO> createCoupon(CouponDTO couponDTO) {


        log.info("Received request to create coupon: {}", couponDTO.getCode());

        User currentUser = userService.getCurrentLoggedInUser();

        boolean isAdmin = currentUser.getRoles().stream().anyMatch(role -> role.getName().equals("ADMIN"));
        boolean isInstructor = currentUser.getRoles().stream().anyMatch(role -> role.getName().equals("INSTRUCTOR"));

        if (!isAdmin && !isInstructor) {
            throw new UnauthorizedAccessException("Only administrators or instructors can create coupons.");
        }

        // Validate discount percentage
        if (couponDTO.getDiscountPercentage() == null ||
                couponDTO.getDiscountPercentage().compareTo(BigDecimal.ZERO) <= 0 ||
                couponDTO.getDiscountPercentage().compareTo(BigDecimal.ONE) > 0) {
            throw new BadRequestException("Discount percentage must be greater than 0 and less than or equal to 1 (100%).");
        }

        // Validate applicable course ID
        if (couponDTO.getApplicableCourseId() == null) {
            throw new BadRequestException("A coupon must be applicable to a specific course.");
        }

        Course applicableCourse = courseRepository.findById(couponDTO.getApplicableCourseId())
                .orElseThrow(() -> new NotFoundException("Applicable course not found with ID: " + couponDTO.getApplicableCourseId()));

        // Instructor authorization check
        if (isInstructor) {
            if (!applicableCourse.getInstructor().getId().equals(currentUser.getId())) {
                throw new UnauthorizedAccessException("Instructor is not authorized to create a coupon for course '" + applicableCourse.getTitle() + "'.");
            }
        }

        // --- NEW: Generate a unique coupon code ---
        // If a code is provided in the DTO, you can validate it
        // Otherwise, generate a new one
        String couponCode;
        if (couponDTO.getCode() != null && !couponDTO.getCode().trim().isEmpty()) {
            // If user provides a code, validate it
            if (couponDTO.getCode().length() != 7 || !couponDTO.getCode().matches("^[A-Za-z1-9]*$")) {
                throw new BadRequestException("Provided coupon code must be 7 alphanumeric characters (excluding 0 and O).");
            }
            if (couponRepository.findByCode(couponDTO.getCode()).isPresent()) {
                throw new BadRequestException("Coupon with code '" + couponDTO.getCode() + "' already exists globally.");
            }
            if (couponRepository.findByCodeAndApplicableCourse(couponDTO.getCode(), applicableCourse).isPresent()) {
                throw new BadRequestException("Coupon with code '" + couponDTO.getCode() + "' already exists for this course.");
            }
            couponCode = couponDTO.getCode();
        } else {
            // Generate a new unique code if not provided
            // We use a reasonable maxAttempts, e.g., 100 for safety
            couponCode = couponCodeGenerator.generateUniqueCouponCodeForCourse(applicableCourse, 100);
            if (couponCode == null) {
                throw new RuntimeException("Failed to generate a unique coupon code for the course.");
            }
        }
        // --- END NEW CODE GENERATION ---


        Coupon coupon = modelMapper.map(couponDTO, Coupon.class);
        coupon.setCode(couponCode); // Set the generated/validated code
        coupon.setApplicableCourse(applicableCourse);
        coupon.setCreatedAt(LocalDateTime.now());
        coupon.setUpdatedAt(LocalDateTime.now());
        coupon.setActive(true); // Coupons should generally be active upon creation unless specified otherwise

        Coupon savedCoupon = couponRepository.save(coupon);

        CouponDTO responseDTO = modelMapper.map(savedCoupon, CouponDTO.class);
        responseDTO.setApplicableCourseId(savedCoupon.getApplicableCourse().getId()); // Ensure course ID is set in DTO

        return Response.<CouponDTO>builder()
                .statusCode(HttpStatus.CREATED.value())
                .message("Coupon created successfully")
                .data(responseDTO)
                .build();
    }


    @Override
    public Response<CouponDTO> getCouponById(Long id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Coupon not found with ID: " + id));

        CouponDTO couponDTO = modelMapper.map(coupon, CouponDTO.class);
        couponDTO.setApplicableCourseId(coupon.getApplicableCourse().getId());
        return Response.<CouponDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Coupon retrieved successfully")
                .data(couponDTO)
                .build();
    }

    @Override
    public Response<CouponDTO> getCouponByCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            throw new BadRequestException("Coupon code cannot be empty.");
        }
        Coupon coupon = couponRepository.findByCode(code.trim())
                .orElseThrow(() -> new NotFoundException("Coupon not found with code: " + code));

        CouponDTO couponDTO = modelMapper.map(coupon, CouponDTO.class);
        couponDTO.setApplicableCourseId(coupon.getApplicableCourse().getId());
        return Response.<CouponDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Coupon retrieved successfully")
                .data(couponDTO)
                .build();
    }

    @Override
    public Response<Page<CouponDTO>> getAllCoupons(int page, int size) {
        User currentUser = userService.getCurrentLoggedInUser();
        if (!currentUser.getRoles().stream().anyMatch(role -> role.getName().equals("ADMIN"))) {
            throw new UnauthorizedAccessException("Only administrators can view all coupons.");
        }

        if (page < 1) throw new BadRequestException("Page must be ≥ 1");
        if (size < 1) throw new BadRequestException("Size must be ≥ 1");

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Coupon> couponPage = couponRepository.findAll(pageable);

        Page<CouponDTO> dtoPage = couponPage.map(coupon -> {
            CouponDTO dto = modelMapper.map(coupon, CouponDTO.class);
            dto.setApplicableCourseId(coupon.getApplicableCourse().getId());
            return dto;
        });

        return Response.<Page<CouponDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Coupons retrieved successfully")
                .data(dtoPage)
                .meta(createPaginationMeta(dtoPage, page, size))
                .build();
    }

    @Override
    public Response<Page<CouponDTO>> getInstructorCoupons(int page, int size) {
        User currentUser = userService.getCurrentLoggedInUser();
        if (currentUser.getRoles().stream().noneMatch(role -> role.getName().equals("INSTRUCTOR"))) {
            throw new UnauthorizedAccessException("Only instructors can view their coupons.");
        }

        if (page < 1) throw new BadRequestException("Page must be ≥ 1");
        if (size < 1) throw new BadRequestException("Size must be ≥ 1");

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Coupon> couponPage = couponRepository.findByApplicableCourse_Instructor(currentUser, pageable);

        Page<CouponDTO> dtoPage = couponPage.map(coupon -> {
            CouponDTO dto = modelMapper.map(coupon, CouponDTO.class);
            dto.setApplicableCourseId(coupon.getApplicableCourse().getId());
            return dto;
        });

        return Response.<Page<CouponDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Instructor coupons retrieved successfully")
                .data(dtoPage)
                .meta(createPaginationMeta(dtoPage, page, size))
                .build();
    }

    @Override
    @Transactional
    public Response<CouponDTO> updateCoupon(Long id, CouponDTO couponDTO) {
        User currentUser = userService.getCurrentLoggedInUser();
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(role -> role.getName().equals("ADMIN"));
        boolean isInstructor = currentUser.getRoles().stream().anyMatch(role -> role.getName().equals("INSTRUCTOR"));

        Coupon existingCoupon = couponRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Coupon not found with ID: " + id));

        if (isInstructor) {
            if (!existingCoupon.getApplicableCourse().getInstructor().getId().equals(currentUser.getId())) {
                throw new UnauthorizedAccessException("You are not authorized to update this coupon.");
            }
        } else if (!isAdmin) {
            throw new UnauthorizedAccessException("Only administrators or the coupon's instructor can update coupons.");
        }

        if (couponDTO.getDiscountPercentage() != null) {
            if (couponDTO.getDiscountPercentage().compareTo(BigDecimal.ZERO) <= 0 ||
                    couponDTO.getDiscountPercentage().compareTo(BigDecimal.ONE) > 0) {
                throw new BadRequestException("Discount percentage must be greater than 0 and less than or equal to 1 (100%).");
            }
            existingCoupon.setDiscountPercentage(couponDTO.getDiscountPercentage());
        }
        if (couponDTO.getExpirationDate() != null) {
            existingCoupon.setExpirationDate(couponDTO.getExpirationDate());
        }

        if (couponDTO.getApplicableCourseId() != null) {
            Course newApplicableCourse = courseRepository.findById(couponDTO.getApplicableCourseId())
                    .orElseThrow(() -> new NotFoundException("New applicable course not found with ID: " + couponDTO.getApplicableCourseId()));

            if (isInstructor) {
                if (!newApplicableCourse.getInstructor().getId().equals(currentUser.getId())) {
                    throw new UnauthorizedAccessException("Instructor is not authorized to link course '" + newApplicableCourse.getTitle() + "' to this coupon.");
                }
            }
            existingCoupon.setApplicableCourse(newApplicableCourse);
        } else {
            throw new BadRequestException("A coupon must be applicable to a specific course. Cannot remove the applicable course.");
        }

        existingCoupon.setUpdatedAt(LocalDateTime.now());

        Coupon updatedCoupon = couponRepository.save(existingCoupon);

        CouponDTO updatedCouponDTO = modelMapper.map(updatedCoupon, CouponDTO.class);
        updatedCouponDTO.setApplicableCourseId(updatedCoupon.getApplicableCourse().getId());

        return Response.<CouponDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Coupon updated successfully")
                .data(updatedCouponDTO)
                .build();
    }

    @Override
    @Transactional
    public Response<?> deleteCoupon(Long id) {
        User currentUser = userService.getCurrentLoggedInUser();
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(role -> role.getName().equals("ADMIN"));
        boolean isInstructor = currentUser.getRoles().stream().anyMatch(role -> role.getName().equals("INSTRUCTOR"));

        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Coupon not found with ID: " + id));

        if (isInstructor) {
            if (!coupon.getApplicableCourse().getInstructor().getId().equals(currentUser.getId())) {
                throw new UnauthorizedAccessException("You are not authorized to delete this coupon.");
            }
        } else if (!isAdmin) {
            throw new UnauthorizedAccessException("Only administrators or the coupon's instructor can delete coupons.");
        }

        couponRepository.deleteById(id);

        return Response.<Void>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Coupon deleted successfully")
                .build();
    }

    @Override
    @Transactional
    public Response<?> toggleCouponActiveStatus(Long id, boolean isActive) {
        User currentUser = userService.getCurrentLoggedInUser();
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(role -> role.getName().equals("ADMIN"));
        boolean isInstructor = currentUser.getRoles().stream().anyMatch(role -> role.getName().equals("INSTRUCTOR"));

        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Coupon not found with ID: " + id));

        if (isInstructor) {
            if (!coupon.getApplicableCourse().getInstructor().getId().equals(currentUser.getId())) {
                throw new UnauthorizedAccessException("You are not authorized to change the status of this coupon.");
            }
        } else if (!isAdmin) {
            throw new UnauthorizedAccessException("Only administrators or the coupon's instructor can change coupon status.");
        }

        coupon.setActive(isActive);
        coupon.setUpdatedAt(LocalDateTime.now());
        couponRepository.save(coupon);

        return Response.<Void>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Coupon status updated to " + (isActive ? "active" : "inactive") + " successfully.")
                .build();
    }

    @Override
    public Response<CouponValidationResponse> validateAndCalculateDiscount(CouponValidationRequest request) {

        if (request.getCouponCode() == null || request.getCouponCode().trim().isEmpty()) {
            throw new BadRequestException("Coupon code is required.");
        }
        if (request.getCourseIds() == null || request.getCourseIds().isEmpty()) {
            throw new BadRequestException("Course IDs are required for coupon validation.");
        }
        if (request.getCurrency() == null) {
            throw new BadRequestException("Currency is required for price calculation.");
        }

        Coupon coupon = couponRepository.findByCode(request.getCouponCode().trim())
                .orElseThrow(() -> new BadRequestException("Invalid coupon code provided."));

        if (!coupon.isActive()) {
            return Response.<CouponValidationResponse>builder()
                    .statusCode(HttpStatus.BAD_REQUEST.value())
                    .message("Coupon '" + request.getCouponCode() + "' is inactive.")
                    .build();
        }
        if (coupon.getExpirationDate() != null && coupon.getExpirationDate().isBefore(LocalDateTime.now())) {
            return Response.<CouponValidationResponse>builder()
                    .statusCode(HttpStatus.BAD_REQUEST.value())
                    .message("Coupon '" + request.getCouponCode() + "' has expired.")
                    .build();
        }

        List<Course> coursesInCart = courseRepository.findAllById(request.getCourseIds());
        if (coursesInCart.size() != request.getCourseIds().size()) {
            return Response.<CouponValidationResponse>builder()
                    .statusCode(HttpStatus.NOT_FOUND.value())
                    .message("One or more courses in your cart were not found.")
                    .build();
        }

        List<Course> paidCoursesInCart = coursesInCart.stream()
                .filter(course -> !course.getIsFree())
                .toList();

        if (paidCoursesInCart.isEmpty() && coupon.getDiscountPercentage().compareTo(BigDecimal.ZERO) > 0) {
            return Response.<CouponValidationResponse>builder()
                    .statusCode(HttpStatus.BAD_REQUEST.value())
                    .message("Coupon cannot be applied as there are no paid courses in your cart.")
                    .build();
        }

        final Long applicableCourseId = coupon.getApplicableCourse().getId();

        Optional<Course> courseToDiscountOptional = paidCoursesInCart.stream()
                .filter(c -> c.getId().equals(applicableCourseId))
                .findAny();

        if (courseToDiscountOptional.isEmpty()) {
            return Response.<CouponValidationResponse>builder()
                    .statusCode(HttpStatus.BAD_REQUEST.value())
                    .message("Coupon '" + request.getCouponCode() + "' is only applicable to the course '" + coupon.getApplicableCourse().getTitle() + "', which is not in your cart.")
                    .build();
        }

        Course courseToDiscount = courseToDiscountOptional.get();
        BigDecimal originalCoursePrice;
        if (request.getCurrency() == PaymentCurrency.NGN) {
            originalCoursePrice = Optional.ofNullable(courseToDiscount.getPriceNaira()).orElse(BigDecimal.ZERO);
        } else if (request.getCurrency() == PaymentCurrency.USD) {
            originalCoursePrice = Optional.ofNullable(courseToDiscount.getPriceUsd()).orElse(BigDecimal.ZERO);
        } else {
            throw new PaymentException("Course '" + courseToDiscount.getTitle() + "' has no price defined for currency: " + request.getCurrency());
        }

        BigDecimal discountAmount = originalCoursePrice.multiply(coupon.getDiscountPercentage());
        BigDecimal discountedCoursePrice = originalCoursePrice.subtract(discountAmount);

        if (discountedCoursePrice.compareTo(BigDecimal.ZERO) < 0) {
            discountedCoursePrice = BigDecimal.ZERO;
        }

        BigDecimal finalDiscountedAmount = BigDecimal.ZERO;
        for (Course course : paidCoursesInCart) {
            if (course.getId().equals(applicableCourseId)) {
                finalDiscountedAmount = finalDiscountedAmount.add(discountedCoursePrice);
            } else {
                if (request.getCurrency() == PaymentCurrency.NGN) {
                    finalDiscountedAmount = finalDiscountedAmount.add(Optional.ofNullable(course.getPriceNaira()).orElse(BigDecimal.ZERO));
                } else { // USD
                    finalDiscountedAmount = finalDiscountedAmount.add(Optional.ofNullable(course.getPriceUsd()).orElse(BigDecimal.ZERO));
                }
            }
        }

        finalDiscountedAmount = finalDiscountedAmount.setScale(2, RoundingMode.HALF_UP);

        log.info("Course-specific coupon {} applied to course {}. Original price: {}, Discounted price: {}, Final cart amount: {}",
                request.getCouponCode(), courseToDiscount.getTitle(), originalCoursePrice, discountedCoursePrice, finalDiscountedAmount);

        return Response.<CouponValidationResponse>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Coupon applied successfully!")
                .data(CouponValidationResponse.builder()
                        .discountedAmount(finalDiscountedAmount)
                        .message("Coupon applied successfully!")
                        .build())
                .build();
    }


    private Map<String, Serializable> createPaginationMeta(Page<?> page, int currentPage, int pageSize) {
        return Map.of(
                "totalItems", page.getTotalElements(),
                "totalPages", page.getTotalPages(),
                "currentPage", currentPage,
                "pageSize", pageSize,
                "hasNext", page.hasNext(),
                "hasPrevious", page.hasPrevious()
        );
    }
}