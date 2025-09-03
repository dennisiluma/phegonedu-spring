package com.phegon.auth_user.service;


import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber;
import com.phegon.auth_user.dto.LoginRequest;
import com.phegon.auth_user.dto.LoginResponse;
import com.phegon.auth_user.dto.RegistrationRequest;
import com.phegon.auth_user.entity.PasswordResetCode;
import com.phegon.auth_user.entity.User;
import com.phegon.auth_user.repo.PasswordResetCodeRepository;
import com.phegon.auth_user.repo.UserRepository;
import com.phegon.enums.AuthProvider;
import com.phegon.exceptions.BadRequestException;
import com.phegon.exceptions.DuplicateResourceException;
import com.phegon.exceptions.InvalidCredentialsException;
import com.phegon.exceptions.NotFoundException;
import com.phegon.notification.dto.NotificationDTO;
import com.phegon.notification.service.EmailService;
import com.phegon.response.Response;
import com.phegon.role.entity.Role;
import com.phegon.role.repo.RoleRepository;
import com.phegon.security.JwtUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final RoleRepository roleRepository;
    private final EmailService emailService;
    private final PasswordResetCodeGenerator codeGenerator;
    private final PasswordResetCodeRepository passwordResetCodeRepository;
    private final PhoneNumberUtil phoneNumberUtil;


    @Value("${password.reset.link}")
    private String resetLink;


    @Override
    public Response<?> registerUser(RegistrationRequest registrationRequest) {

        log.info("INSIDE registerUser()");


        if (registrationRequest.getCountry() == null || registrationRequest.getCountry().isBlank()) {
            registrationRequest.setCountry("Nigeria");
        }

        if (registrationRequest.getCurrencyPrefix() == null || registrationRequest.getCountry().isBlank()) {
            registrationRequest.setCurrencyPrefix("NGN");
        }

        if (userRepository.existsByEmail(registrationRequest.getEmail())) {
            throw new DuplicateResourceException("Email already exists");
        }

        List<Role> userRoles;
        if (registrationRequest.getRoles() != null && !registrationRequest.getRoles().isEmpty()) {
            userRoles = registrationRequest.getRoles().stream()
                    .map(roleName -> roleRepository.findByName(roleName.toUpperCase())
                            .orElseThrow(() -> new NotFoundException("Role '" + roleName + "' Not Found")))
                    .collect(Collectors.toList());
        } else {
            Role defaultRole = roleRepository.findByName("STUDENT")
                    .orElseThrow(() -> new NotFoundException("Default STUDENT role Not Found"));
            userRoles = List.of(defaultRole);
        }

        String firstName = registrationRequest.getFirstName();
        String lastName = registrationRequest.getLastName();

        // Capitalize the first name
        if (firstName != null && !firstName.isEmpty()) {
            firstName = firstName.substring(0, 1).toUpperCase() + firstName.substring(1).toLowerCase();
        }

        // Capitalize the last name
        if (lastName != null && !lastName.isEmpty()) {
            lastName = lastName.substring(0, 1).toUpperCase() + lastName.substring(1).toLowerCase();
        }


        // --- PHONE NUMBER CLEANUP AND VALIDATION LOGIC ---
        String rawPhoneNumber = registrationRequest.getPhoneNumber();
        String cleanedAndFormattedPhoneNumber = null;

        if (rawPhoneNumber != null && !rawPhoneNumber.trim().isEmpty()) {
            try {
                // Parse the phone number.
                // The "ZZ" region code is a "unknown region" placeholder.
                // libphonenumber is smart enough to infer the country code from the '+' prefix.
                Phonenumber.PhoneNumber phoneNumberProto = phoneNumberUtil.parse(rawPhoneNumber, "ZZ");

                // Check if it's a valid number
                if (!phoneNumberUtil.isValidNumber(phoneNumberProto)) {
                    log.warn("Invalid phone number format or not a valid number: {}", rawPhoneNumber);
                    // Decide how to handle invalid numbers:
                    // 1. Throw an exception:
                    throw new BadRequestException("Invalid phone number: " + rawPhoneNumber);
                    // 2. Or, perhaps just log and proceed with the original number if you prefer
                    // cleanedAndFormattedPhoneNumber = rawPhoneNumber;
                }

                // Format the number to E.164 which is the international standard,
                // automatically removing national trunk prefixes (like the leading '0' after country code)
                cleanedAndFormattedPhoneNumber = phoneNumberUtil.format(phoneNumberProto, PhoneNumberUtil.PhoneNumberFormat.E164);


            } catch (NumberParseException e) {
                log.error("Error parsing phone number '{}': {}", rawPhoneNumber, e.getMessage());
                // Handle parsing errors, e.g., if it's not a recognizable phone number pattern
                // 1. Throw an exception:
                throw new IllegalArgumentException("Could not parse phone number: " + rawPhoneNumber, e);
                // 2. Or, use the raw number if you want to be more lenient:
                // cleanedAndFormattedPhoneNumber = rawPhoneNumber;
            }
        } else {
            // If the phone number is null or empty, save it as null/empty string
            cleanedAndFormattedPhoneNumber = rawPhoneNumber;
        }
        // --- END PHONE NUMBER CLEANUP AND VALIDATION LOGIC ---

        User userToSave = User.builder()
                .firstName(firstName)
                .lastName(lastName)
                .email(registrationRequest.getEmail().toLowerCase())
                .phoneNumber(cleanedAndFormattedPhoneNumber)
                .country(registrationRequest.getCountry())
                .currencyPrefix(registrationRequest.getCurrencyPrefix())
                .password(passwordEncoder.encode(registrationRequest.getPassword()))
                .roles(userRoles)
                .isActive(true)
                .authProvider(AuthProvider.LOCAL)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        userRepository.save(userToSave);

        // Send welcome email
        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("name", userToSave.getFirstName());

        NotificationDTO welcomeEmail = NotificationDTO.builder()
                .recipient(userToSave.getEmail())
                .subject("Welcome to Phegon!")
                .templateName("email/welcome-email")
                .templateVariables(templateVariables)
                .build();

        emailService.sendEmail(welcomeEmail);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("User Registered Successfully")
                .build();
    }


    @Override
    public Response<LoginResponse> loginUser(LoginRequest loginRequest) {

        log.info("INSIDE loginUser()");

        // Find the user by email
        User user = userRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() -> new NotFoundException("Account not found for the email: " + loginRequest.getEmail()));

        // Verify the password
        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            throw new NotFoundException("Invalid Password");
        }

        // Check if the user is active
        if (!user.getIsActive()) {
            throw new InvalidCredentialsException("User account is not active. Contact Admin for support");
        }


        // Generate a token
        String token = jwtUtils.generateToken(user.getEmail());

        // Extract role names as a list
        List<String> roleNames = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toList());

        LoginResponse loginData = LoginResponse.builder()
                .token(token)
                .id(user.getId())
                .currencyPrefix(user.getCurrencyPrefix())
                .country(user.getCountry())
                .roles(roleNames)
                .build();

        return Response.<LoginResponse>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Login Successful")
                .data(loginData)
                .build();
    }


    @Override
    @Transactional
    public Response<?> forgetPassword(String email) {

        log.info("INSIDE forgetPassword()");

        // Find user by email
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User with this email not found"));

        // Delete any existing codes for this user
        passwordResetCodeRepository.deleteByUserId(user.getId());

        // Generate unique code
        String code = codeGenerator.generateUniqueCode();

        // Create and save new code
        PasswordResetCode resetCode = PasswordResetCode.builder()
                .user(user)
                .code(code)
                .expiryDate(calculateExpiryDate())
                .used(false)
                .build();

        passwordResetCodeRepository.save(resetCode);

        // Send email with reset link
        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("name", user.getFirstName());
        templateVariables.put("resetLink", resetLink + code);

        NotificationDTO resetEmail = NotificationDTO.builder()
                .recipient(user.getEmail())
                .subject("Password Reset Code")
                .templateName("email/password-reset")
                .templateVariables(templateVariables)
                .build();

        emailService.sendEmail(resetEmail);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Password reset code sent to your email")
                .build();
    }


    @Override
    @Transactional
    public Response<?> updatePasswordViaResetCode(String code, String newPassword) {

        log.info("INSIDE updatePasswordViaResetCode()");

        // Find and validate code
        PasswordResetCode resetCode = passwordResetCodeRepository.findByCode(code)
                .orElseThrow(() -> new BadRequestException("Invalid reset code"));

        // Check expiration first
        if (resetCode.getExpiryDate().isBefore(LocalDateTime.now())) {
            passwordResetCodeRepository.delete(resetCode); // Clean up expired code
            throw new BadRequestException("Reset code has expired");
        }

        // Update user password
        User user = resetCode.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        // Delete the code immediately after successful use
        passwordResetCodeRepository.delete(resetCode);

        // Send confirmation email
        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("name", user.getFirstName());

        NotificationDTO confirmationEmail = NotificationDTO.builder()
                .recipient(user.getEmail())
                .subject("Password Updated Successfully")
                .templateName("email/password-update-confirmation")
                .templateVariables(templateVariables)
                .build();

        emailService.sendEmail(confirmationEmail);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Password updated successfully")
                .build();
    }



    @Override
    public Response<LoginResponse> loginRegisterByGoogleOAuth2(OAuth2AuthenticationToken auth2AuthenticationToken) {

        if (auth2AuthenticationToken == null) {
            log.error("OAuth2AuthenticationToken is null. Cannot process login/registration.");
            return Response.<LoginResponse>builder()
                    .statusCode(HttpStatus.BAD_REQUEST.value())
                    .message("Authentication token is missing")
                    .data(null)
                    .build();
        }

        System.out.println("Inside loginRegisterByGoogleOAuth2()");

        OAuth2User oAuth2User = auth2AuthenticationToken.getPrincipal();
        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");

        String firstName = oAuth2User.getAttribute("given_name");
        String lastName = oAuth2User.getAttribute("family_name");
        String locale = oAuth2User.getAttribute("locale");

        log.info("USER Email FROM GOOGLE IS {}", email);
        log.info("USER Name from GOOGLE IS {}", name);
        log.info("USER First Name from GOOGLE IS {}", firstName);
        log.info("USER Last Name from GOOGLE IS {}", lastName);
        log.info("USER Locale from GOOGLE IS {}", locale);

        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            List<Role> userRoles;
            Role defaultRole = roleRepository.findByName("STUDENT")
                    .orElseThrow(() -> new NotFoundException("Default STUDENT role Not Found"));

            userRoles = List.of(defaultRole);

            assert email != null;
            User userToSave = User.builder()
                    .firstName(firstName)
                    .lastName(lastName)
                    .email(email.toLowerCase())
                    .roles(userRoles)
                    .isActive(true)
                    .authProvider(AuthProvider.GOOGLE)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            user = userRepository.save(userToSave);
        }

        String token = jwtUtils.generateToken(user.getEmail());

        List<String> roleNames = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toList());

        LoginResponse loginData = LoginResponse.builder()
                .token(token)
                .id(user.getId())
                .currencyPrefix(user.getCurrencyPrefix())
                .country(user.getCountry())
                .roles(roleNames)
                .build();

        return Response.<LoginResponse>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Login Successful")
                .data(loginData)
                .build();
    }


//
//    @Override
//    public Response<LoginResponse> loginRegisterByGoogleOAuth2(OAuth2AuthenticationToken auth2AuthenticationToken) {
//
//
//        System.out.println("Inside loginRegisterByGoogleOAuth2()");
//
//        OAuth2User oAuth2User = auth2AuthenticationToken.getPrincipal();
//        String email = oAuth2User.getAttribute("email");
//        String name = oAuth2User.getAttribute("name");
//
//        String firstName = oAuth2User.getAttribute("given_name");
//        String lastName = oAuth2User.getAttribute("family_name");
//        String locale = oAuth2User.getAttribute("locale");
//
//        log.info("USER Email FROM GOOGLE IS {}", email);
//        log.info("USER Name from GOOGLE IS {}", name);
//        log.info("USER First Name from GOOGLE IS {}", firstName);
//        log.info("USER Last Name from GOOGLE IS {}", lastName);
//        log.info("USER Locale from GOOGLE IS {}", locale);
//
//        User user = userRepository.findByEmail(email).orElse(null);
//
//        if (user == null) {
//            List<Role> userRoles;
//            Role defaultRole = roleRepository.findByName("STUDENT")
//                    .orElseThrow(() -> new NotFoundException("Default STUDENT role Not Found"));
//
//            userRoles = List.of(defaultRole);
//
//            assert email != null;
//            User userToSave = User.builder()
//                    .firstName(firstName)
//                    .lastName(lastName)
//                    .email(email.toLowerCase())
//                    .roles(userRoles)
//                    .isActive(true)
//                    .authProvider(AuthProvider.GOOGLE)
//                    .createdAt(LocalDateTime.now())
//                    .updatedAt(LocalDateTime.now())
//                    .build();
//
//            user = userRepository.save(userToSave);
//        }
//
//        String token = jwtUtils.generateToken(user.getEmail());
//
//        List<String> roleNames = user.getRoles().stream()
//                .map(Role::getName)
//                .collect(Collectors.toList());
//
//        LoginResponse loginData = LoginResponse.builder()
//                .token(token)
//                .id(user.getId())
//                .currencyPrefix(user.getCurrencyPrefix())
//                .country(user.getCountry())
//                .roles(roleNames)
//                .build();
//
//        return Response.<LoginResponse>builder()
//                .statusCode(HttpStatus.OK.value())
//                .message("Login Successful")
//                .data(loginData)
//                .build();
//    }


    private LocalDateTime calculateExpiryDate() {
        return LocalDateTime.now().plusHours(5); // 5 hours expiry
    }

}
