package com.phegonedu.cart.services;

import com.phegonedu.auth_user.entity.User;
import com.phegonedu.auth_user.service.UserService;
import com.phegonedu.cart.dtos.CartDTO;
import com.phegonedu.cart.entity.Cart;
import com.phegonedu.cart.repositories.CartRepository;
import com.phegonedu.course.entity.Course;
import com.phegonedu.course.repo.CourseRepository;
import com.phegonedu.enrollment.repo.EnrollmentRepository;
import com.phegonedu.enums.EnrollmentStatus;
import com.phegonedu.exceptions.BadRequestException;
import com.phegonedu.exceptions.NotFoundException;
import com.phegonedu.response.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;


@Service
@RequiredArgsConstructor
@Slf4j
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CourseRepository courseRepository;
    private final ModelMapper modelMapper;
    private final UserService userService;
    private final EnrollmentRepository enrollmentRepository;


    @Override
    @Transactional
    public Response<?> addCourseToCart(Long courseId) {

        User currentUser = userService.getCurrentLoggedInUser();

        Cart cart = cartRepository.findByUser(currentUser)
                .orElseGet(() -> cartRepository.save(Cart.builder().user(currentUser).build()));

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found with ID: " + courseId));

        if (enrollmentRepository.existsByStudentAndCourseAndEnrollmentStatus(currentUser, course, EnrollmentStatus.COMPLETED)) {
            throw new BadRequestException("You are already enrolled in this course");
        }

        if (!cart.getCourses().contains(course)) {
            cart.getCourses().add(course);
            cartRepository.save(cart);
        }

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Course added to cart successfully")
                .build();
    }


    @Override
    @Transactional
    public Response<?> removeCourseFromCart(Long courseId) {

        User currentUser = userService.getCurrentLoggedInUser();

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found with ID: " + courseId));

        Cart cart = cartRepository.findByUser(currentUser)
                .orElseGet(() -> cartRepository.save(Cart.builder().user(currentUser).build()));

        cart.getCourses().remove(course);
        cartRepository.save(cart);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Course removed from cart successfully")
                .build();
    }


    @Override
    public Response<CartDTO> getShoppingCart() {

        User currentUser = userService.getCurrentLoggedInUser();

        Cart cart = cartRepository.findByUser(currentUser)
                .orElseGet(() -> cartRepository.save(Cart.builder().user(currentUser).build()));

        CartDTO cartDTO = modelMapper.map(cart, CartDTO.class);

        cartDTO.getCourses().forEach(courseDTO -> {
            courseDTO.setSections(null);
            courseDTO.setReviews(null);
        });


        if (cart.getUser() != null) {
            cartDTO.setUserId(cart.getUser().getId());
        }

        // 🧮 Calculate total amount
        BigDecimal total = cart.getCourses() == null
                ? BigDecimal.ZERO
                : cart.getCourses().stream()
                .map(course -> course.getPriceNaira() != null ? course.getPriceNaira() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        cartDTO.setTotalAmount(total);

        return Response.<CartDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Shopping cart retrieved successfully")
                .data(cartDTO)
                .build();
    }


    @Override
    @Transactional
    public Response<?> clearShoppingCart() {

        User currentUser = userService.getCurrentLoggedInUser();

        cartRepository.findByUser(currentUser)
                .ifPresent(cart -> {
                    cart.getCourses().clear();
                    cartRepository.save(cart);
                });

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Shopping cart cleared successfully")
                .build();
    }

}