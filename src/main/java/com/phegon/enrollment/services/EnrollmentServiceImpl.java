package com.phegon.enrollment.services;

import com.phegon.auth_user.entity.User;
import com.phegon.auth_user.service.UserService;
import com.phegon.cart.entity.Cart;
import com.phegon.cart.repositories.CartRepository;
import com.phegon.certificate.services.CertificateService;
import com.phegon.course.entity.Coupon;
import com.phegon.course.entity.Course;
import com.phegon.course.repo.CouponRepository;
import com.phegon.course.repo.CourseRepository;
import com.phegon.enrollment.dto.EnrollmentDTO;
import com.phegon.enrollment.dto.EnrollmentProgressDTO;
import com.phegon.enrollment.dto.EnrollmentRequest;
import com.phegon.enrollment.entity.Enrollment;
import com.phegon.enrollment.repo.EnrollmentRepository;
import com.phegon.enums.CompletionStatus;
import com.phegon.enums.EnrollmentStatus;
import com.phegon.enums.PaymentCurrency;
import com.phegon.exceptions.BadRequestException;
import com.phegon.exceptions.NotFoundException;
import com.phegon.exceptions.PaymentException;
import com.phegon.notification.dto.NotificationDTO;
import com.phegon.notification.service.EmailService;
import com.phegon.response.Response;
import com.phegon.transaction.payment.paystack.service.PaystackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class EnrollmentServiceImpl implements EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final UserService userService;
    private final CourseRepository courseRepository;
    private final CartRepository cartRepository;
    private final ModelMapper modelMapper;
    private final PaystackService paystackService;
    private final CouponRepository couponRepository;
    private final EmailService emailService;
    private final CertificateService certificateService;


    @Override
    public Response<Page<EnrollmentDTO>> getMyEnrollments(int page, int size) {

        User currentUser = userService.getCurrentLoggedInUser();

        Page<Enrollment> enrollments = enrollmentRepository.findByStudentIdAndEnrollmentStatus(
                currentUser.getId(),
                EnrollmentStatus.COMPLETED,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))
        );


        Page<EnrollmentDTO> enrollmentDTOs = enrollments.map(enrollment ->
                modelMapper.map(enrollment, EnrollmentDTO.class)
        );
        enrollmentDTOs.get().forEach(enrollmentDTO -> {
            enrollmentDTO.getCourse().setSections(null);
            enrollmentDTO.getCourse().setReviews(null);

        });

        return Response.<Page<EnrollmentDTO>>builder()
                .statusCode(200)
                .message("Enrollments retrieved successfully")
                .data(enrollmentDTOs)
                .build();
    }

    @Override
    public Response<Boolean> checkEnrollment(Long courseId) {

        User student = userService.getCurrentLoggedInUser();

        boolean isEnrolled = enrollmentRepository.existsByStudentAndCourseAndEnrollmentStatus(
                student,
                courseRepository.findById(courseId)
                        .orElseThrow(() -> new NotFoundException("Course not found with id: " + courseId)),
                EnrollmentStatus.COMPLETED
        );
        return Response.<Boolean>builder()
                .statusCode(HttpStatus.OK.value())
                .message(isEnrolled ? "User is enrolled" : "User is not enrolled")
                .data(isEnrolled)
                .build();
    }

    @Override
    public Response<EnrollmentDTO> getEnrollmentById(Long enrollmentId) {

        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new NotFoundException("Enrollment not found with id: " + enrollmentId));

        EnrollmentDTO enrollmentDTO = modelMapper.map(enrollment, EnrollmentDTO.class);

        return Response.<EnrollmentDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Enrollment retrieved successfully")
                .data(enrollmentDTO)
                .build();
    }

    @Override
    public Response<EnrollmentDTO> getMyEnrollmentOnCourse(Long courseId) {

        User student = userService.getCurrentLoggedInUser();

        Enrollment enrollment = enrollmentRepository.findByStudentAndCourseId(student, courseId)

                .orElseThrow(() -> new NotFoundException("Enrollment not found for this course"));

        EnrollmentDTO enrollmentDTO = modelMapper.map(enrollment, EnrollmentDTO.class);

        return Response.<EnrollmentDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Enrollment retrieved successfully")
                .data(enrollmentDTO)
                .build();
    }


    @Override
    @Transactional
    public Response<?> markLectureComplete(Long courseId, Long lectureId) {

        User student = userService.getCurrentLoggedInUser();
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found with id: " + courseId));

        Enrollment enrollment = enrollmentRepository.findByStudentAndCourseId(student, courseId)
                .orElseThrow(() -> new NotFoundException("Enrollment not found"));

        // Mark lecture as complete
        enrollment.getCompletedLectures().add(lectureId);

        // Update progress percentage
        int totalLectures = course.getSections().stream()
                .mapToInt(section -> section.getLectures().size())
                .sum();

        enrollment.updateProgress(totalLectures);
        enrollment.setLastAccessedAt(LocalDateTime.now());

        Enrollment updatedEnrollment = enrollmentRepository.save(enrollment);

        if (updatedEnrollment.getCompletionStatus() == CompletionStatus.COMPLETED) {
            certificateService.generateAndSaveCertificate(student, course);
        }

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Lecture marked as complete")
                .build();
    }


    @Override
    public Response<EnrollmentProgressDTO> getEnrollmentProgress(Long courseId) {
        User student = userService.getCurrentLoggedInUser();

        Enrollment enrollment = enrollmentRepository.findByStudentAndCourseId(student, courseId)
                .orElseThrow(() -> new NotFoundException("Enrollment not found"));

        EnrollmentProgressDTO progressDTO = EnrollmentProgressDTO.builder()
                .enrollmentId(enrollment.getId())
                .courseId(courseId)
                .progress(enrollment.getProgress())
                .completedLectures(enrollment.getCompletedLectures())
                .lastAccessedAt(enrollment.getLastAccessedAt())
                .build();

        return Response.<EnrollmentProgressDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Progress retrieved successfully")
                .data(progressDTO)
                .build();
    }


    @Override
    @Transactional
    public Response<?> updateCourseProgress(Long courseId, Integer progress) {
        User student = userService.getCurrentLoggedInUser();

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found"));

        Enrollment enrollment = enrollmentRepository.findByStudentAndCourseId(student, courseId)
                .orElseThrow(() -> new NotFoundException("Enrollment not found"));

        // Validate progress value
        if (progress < 0 || progress > 100) {
            throw new BadRequestException("Progress must be between 0 and 100");
        }

        enrollment.setProgress(progress);
        enrollment.setLastAccessedAt(LocalDateTime.now());

        // Update completion status based on progress
        if (progress >= 100) {
            enrollment.setCompletionStatus(CompletionStatus.COMPLETED);
            certificateService.generateAndSaveCertificate(student, course);
        } else if (progress > 0) {
            enrollment.setCompletionStatus(CompletionStatus.IN_PROGRESS);
        } else {
            enrollment.setCompletionStatus(CompletionStatus.NOT_STARTED);
        }

        enrollmentRepository.save(enrollment);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Progress updated successfully")
                .build();
    }


    @Override
    @Transactional
    public Response<?> enrollInCourse(Long courseId) {

        User student = userService.getCurrentLoggedInUser();

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found with id: " + courseId));

        if (enrollmentRepository.existsByStudentAndCourseAndEnrollmentStatus(student, course, EnrollmentStatus.COMPLETED)) {
            throw new BadRequestException("You are already enrolled in this course");
        }

        Enrollment newEnrollment = Enrollment.builder()
                .student(student)
                .course(course)
                .enrolledAt(LocalDateTime.now())
                .amount(course.getIsFree() ? BigDecimal.ZERO : course.getPriceNaira())
                .enrollmentStatus(EnrollmentStatus.COMPLETED)
                .completionStatus(CompletionStatus.NOT_STARTED)
                .progress(0)
                .completedLectures(new HashSet<>())
                .lastAccessedAt(LocalDateTime.now())
                .build();

        enrollmentRepository.save(newEnrollment);

        // Increment the total enrollments for the course
        course.setTotalEnrollments(course.getTotalEnrollments() != null ?
                course.getTotalEnrollments() + 1 : 1);
        courseRepository.save(course);

        log.info("User {} enrolled in course {}", student.getId(), course.getId());


        // Send enrollment confirmation
        sendEnrollmentEmail(student, course);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Successfully enrolled in course")
                .build();
    }


    /// **ENROLL FROM CART WITH or Without COUPON*/

    @Override
    @Transactional
    public Response<?> enrollFromCart(EnrollmentRequest enrollmentRequest) {

        PaymentCurrency paymentCurrency = enrollmentRequest.getCurrency();
        String couponCode = enrollmentRequest.getCouponCode();
        BigDecimal totalAmount = enrollmentRequest.getTotalAmount();

        User student = userService.getCurrentLoggedInUser();

        Cart cart = cartRepository.findByUser(student)
                .orElseThrow(() -> new NotFoundException("Cart not found"));

        List<Course> coursesInCart = cart.getCourses();

        if (coursesInCart.isEmpty()) {
            throw new NotFoundException("No courses to enroll in");
        }

        List<Course> coursesToProcess = coursesInCart.stream()
                .filter(course -> {
                    boolean alreadyEnrolled = enrollmentRepository.existsByStudentAndCourseAndEnrollmentStatus(student, course, EnrollmentStatus.COMPLETED);
                    if (alreadyEnrolled) {
                        log.info("Student {} is already enrolled in course {}. Excluding from current enrollment process.", student.getEmail(), course.getTitle());
                    }
                    return !alreadyEnrolled;
                })
                .toList();

        if (coursesToProcess.isEmpty()) {
            cart.getCourses().clear();
            cartRepository.save(cart);
            return Response.builder()
                    .statusCode(HttpStatus.OK.value())
                    .message("All courses in your cart were already enrolled.")
                    .build();
        }

        List<Course> freeCourses = coursesToProcess.stream()
                .filter(Course::getIsFree)
                .toList();

        List<Course> paidCourses = coursesToProcess.stream()
                .filter(course -> !course.getIsFree())
                .toList();

        BigDecimal baseTotalAmountPaidCourses = paidCourses.stream()
                .map(course -> {
                    if (enrollmentRequest.getCurrency() == PaymentCurrency.NGN) {
                        return Optional.ofNullable(course.getPriceNaira()).orElse(BigDecimal.ZERO);
                    } else if (enrollmentRequest.getCurrency() == PaymentCurrency.USD) {
                        return Optional.ofNullable(course.getPriceUsd()).orElse(BigDecimal.ZERO);
                    }
                    throw new PaymentException("Course '" + course.getTitle() + "' has no price defined for currency: " + enrollmentRequest.getCurrency());
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal expectedFinalAmount = baseTotalAmountPaidCourses;

        if (enrollmentRequest.getCouponCode() != null && !enrollmentRequest.getCouponCode().trim().isEmpty()) {
            Coupon appliedCoupon = couponRepository.findByCode(enrollmentRequest.getCouponCode().trim())
                    .orElseThrow(() -> new BadRequestException("Invalid coupon code provided."));

            if (!appliedCoupon.isActive()) {
                throw new BadRequestException("Coupon '" + enrollmentRequest.getCouponCode() + "' is inactive.");
            }
            if (appliedCoupon.getExpirationDate() != null && appliedCoupon.getExpirationDate().isBefore(LocalDateTime.now())) {
                throw new BadRequestException("Coupon '" + enrollmentRequest.getCouponCode() + "' has expired.");
            }

            final Long applicableCourseId = appliedCoupon.getApplicableCourse().getId();

            Optional<Course> courseToDiscountOptional = paidCourses.stream()
                    .filter(c -> c.getId().equals(applicableCourseId))
                    .findAny();

            if (courseToDiscountOptional.isEmpty()) {
                throw new BadRequestException("Coupon '" + enrollmentRequest.getCouponCode() + "' is only applicable to the course '" + appliedCoupon.getApplicableCourse().getTitle() + "', which is not in your cart or is free.");
            }

            Course courseToDiscount = courseToDiscountOptional.get();
            BigDecimal originalCoursePrice;
            if (enrollmentRequest.getCurrency() == PaymentCurrency.NGN) {
                originalCoursePrice = Optional.ofNullable(courseToDiscount.getPriceNaira()).orElse(BigDecimal.ZERO);
            } else if (enrollmentRequest.getCurrency() == PaymentCurrency.USD) {
                originalCoursePrice = Optional.ofNullable(courseToDiscount.getPriceUsd()).orElse(BigDecimal.ZERO);
            } else {
                throw new PaymentException("Course '" + courseToDiscount.getTitle() + "' has no price defined for currency: " + enrollmentRequest.getCurrency());
            }

            BigDecimal discountAmount = originalCoursePrice.multiply(appliedCoupon.getDiscountPercentage());
            BigDecimal discountedCoursePrice = originalCoursePrice.subtract(discountAmount);

            if (discountedCoursePrice.compareTo(BigDecimal.ZERO) < 0) {
                discountedCoursePrice = BigDecimal.ZERO;
            }

            expectedFinalAmount = BigDecimal.ZERO;
            for (Course course : paidCourses) {
                if (course.getId().equals(applicableCourseId)) {
                    expectedFinalAmount = expectedFinalAmount.add(discountedCoursePrice);
                } else {
                    if (enrollmentRequest.getCurrency() == PaymentCurrency.NGN) {
                        expectedFinalAmount = expectedFinalAmount.add(Optional.ofNullable(course.getPriceNaira()).orElse(BigDecimal.ZERO));
                    } else { // USD
                        expectedFinalAmount = expectedFinalAmount.add(Optional.ofNullable(course.getPriceUsd()).orElse(BigDecimal.ZERO));
                    }
                }
            }
            log.info("Backend Re-validation: Course-specific coupon {} applied to course {}. Original price: {}, Discounted price: {}, Expected final amount: {}",
                    enrollmentRequest.getCouponCode(), courseToDiscount.getTitle(), originalCoursePrice, discountedCoursePrice, expectedFinalAmount);

        }

        expectedFinalAmount = expectedFinalAmount.setScale(2, RoundingMode.HALF_UP);

        if (enrollmentRequest.getTotalAmount().compareTo(expectedFinalAmount) != 0) {
            log.error("Payment amount mismatch detected for user {}. Expected: {}, Received: {}. Base: {}, Coupon: {}",
                    student.getEmail(), expectedFinalAmount, enrollmentRequest.getTotalAmount(), baseTotalAmountPaidCourses, enrollmentRequest.getCouponCode());
            throw new BadRequestException("Payment amount is incorrect. Please refresh your cart and try again. (Amount mismatch)");
        }

        freeCourses.forEach(course -> enrollStudent(student, course, BigDecimal.ZERO));
        cart.getCourses().removeAll(freeCourses);
        cartRepository.save(cart);

        if (!paidCourses.isEmpty()) {
            if (expectedFinalAmount.compareTo(BigDecimal.ZERO) <= 0) {
                paidCourses.forEach(course -> enrollStudent(student, course, BigDecimal.ZERO));
                cart.getCourses().removeAll(paidCourses);
                cartRepository.save(cart);
                return Response.builder()
                        .statusCode(HttpStatus.OK.value())
                        .message("Enrolled in paid courses with zero total successfully (due to coupon/free).")
                        .build();
            }

            List<Long> paidCourseIds = paidCourses.stream()
                    .map(Course::getId)
                    .collect(Collectors.toList());

            Response<String> paymentResponse = paystackService.initiatePayment(paidCourseIds, expectedFinalAmount, enrollmentRequest.getCurrency(),
                    enrollmentRequest.getCouponCode());

            return Response.<String>builder()
                    .statusCode(paymentResponse.getStatusCode())
                    .message(paymentResponse.getMessage())
                    .data(paymentResponse.getData())
                    .build();
        }

        cart.getCourses().clear();
        cartRepository.save(cart);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Enrolled in free courses successfully." + (coursesInCart.size() > coursesToProcess.size() ? " Some courses were already in your enrollment history." : ""))
                .build();
    }


    private void enrollStudent(User student, Course course, BigDecimal amountPaid) {
        Enrollment enrollment = Enrollment.builder()
                .student(student)
                .course(course)
                .enrolledAt(LocalDateTime.now())
                .amount(amountPaid)
                .enrollmentStatus(EnrollmentStatus.COMPLETED)
                .completionStatus(CompletionStatus.IN_PROGRESS)
                .enrolledAt(LocalDateTime.now())
                .build();

        enrollmentRepository.save(enrollment);


        // Increment the total enrollments for the course
        course.setTotalEnrollments(course.getTotalEnrollments() != null ?
                course.getTotalEnrollments() + 1 : 1);
        courseRepository.save(course);


        // Send enrollment confirmation email
        sendEnrollmentEmail(student, course);
//
//        Map<String, Object> templateVariables = new HashMap<>();
//        templateVariables.put("name", student.getFirstName());
//        templateVariables.put("courses", List.of(
//                Map.of(
//                        "id", course.getId(),
//                        "title", course.getTitle(),
//                        "description", course.getDescription()
//                )
//        ));
//
//        NotificationDTO enrollmentEmail = NotificationDTO.builder()
//                .recipient(student.getEmail())
//                .subject("You're enrolled in " + course.getTitle())
//                .templateName("email/enrollment-success")
//                .templateVariables(templateVariables)
//                .build();
//
//        emailService.sendEmail(enrollmentEmail);

        log.info("User {} enrolled in course {}", student.getId(), course.getId());
    }


    private void sendEnrollmentEmail(User student, Course course) {
        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("name", student.getFirstName());
        templateVariables.put("courseTitle", course.getTitle());
        templateVariables.put("subtitle", course.getSubtitle());

        NotificationDTO enrollmentEmail = NotificationDTO.builder()
                .recipient(student.getEmail())
                .subject("You're enrolled in " + course.getTitle())
                .templateName("email/enrollment-success")
                .templateVariables(templateVariables)
                .build();

        emailService.sendEmail(enrollmentEmail);
    }


}



