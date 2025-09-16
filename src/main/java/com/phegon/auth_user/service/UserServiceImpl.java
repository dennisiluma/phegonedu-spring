package com.phegon.auth_user.service;

import com.phegon.auth_user.dto.UpdatePasswordRequest;
import com.phegon.auth_user.dto.UserDTO;
import com.phegon.auth_user.dto.UserSocialLinkDTO;
import com.phegon.auth_user.entity.User;
import com.phegon.auth_user.entity.UserSocialLink;
import com.phegon.auth_user.repo.UserRepository;
import com.phegon.exceptions.BadRequestException;
import com.phegon.exceptions.DuplicateResourceException;
import com.phegon.exceptions.NotFoundException;
import com.phegon.notification.dto.NotificationDTO;
import com.phegon.notification.service.EmailService;
import com.phegon.response.Response;
import com.phegon.storage.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.net.URL;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ModelMapper modelMapper;
    private final EmailService emailService;
    private final FileStorageService cloudFileStorageService;


    @Override
    public Response<List<UserDTO>> getAllUsers() {
        List<User> userList = userRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));

        List<UserDTO> userDTOS = modelMapper.map(userList, new TypeToken<List<UserDTO>>() {
        }.getType());

        return Response.<List<UserDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("success")
                .data(userDTOS)
                .build();
    }


    @Override
    public Response<UserDTO> getOwnAccountDetails() {

        String email = SecurityContextHolder.getContext().getAuthentication().getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User Not Found"));

        UserDTO userDTO = modelMapper.map(user, UserDTO.class);

        return Response.<UserDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("success")
                .data(userDTO)
                .build();
    }


    @Override
    public User getCurrentLoggedInUser() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new NotFoundException("User is not authenticated. Authentication object is null.");
        }
        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User Not Found"));
    }


    @Override
    public Response<?> updateOwnAccount(UserDTO userDTO) {
        // Fetch the currently logged-in user
        User user = getCurrentLoggedInUser();

        String profileUrl = user.getProfileUrl();
        MultipartFile file = userDTO.getFile();


        // Check if a new imageFile was provided
        if (file != null && !file.isEmpty()) {
            // Delete the old image from S3 if it exists
            if (profileUrl != null && !profileUrl.isEmpty()) {
                cloudFileStorageService.deleteFileByUrl(profileUrl);
            }
            //upload new image
            String imageName = UUID.randomUUID() + "_" + file.getOriginalFilename();

            String cleanedFilename = imageName
                    .replaceAll("\\s+", "_")          // Replace all spaces with underscores
                    .replaceAll("[^a-zA-Z0-9._-]", "_") // Replace other special characters
                    .replaceAll("_{2,}", "_")         // Replace multiple underscores with single
                    .replaceAll("^_|_$", "");

            URL newImageUrl = cloudFileStorageService.uploadFile("profile/"+cleanedFilename, file);

            user.setProfileUrl(newImageUrl.toString());
        }

        // Update user details
        if (userDTO.getFirstName() != null) {
            user.setFirstName(capitalize(userDTO.getFirstName()));
        }
        if (userDTO.getLastName() != null) {
            user.setLastName(capitalize(userDTO.getLastName()));
        }
        if (userDTO.getPhoneNumber() != null) {
            user.setPhoneNumber(userDTO.getPhoneNumber());
        }

        if (userDTO.getAbout() != null) {
            user.setAbout(userDTO.getAbout());
        }
        user.setUpdatedAt(LocalDateTime.now());

        // Save the updated user
        userRepository.save(user);

        // Return a success response with the updated user details

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Account updated successfully")
                .build();
    }


    @Override
    public Response<?> deactivateOwnAccount() {

        User user = getCurrentLoggedInUser();

        // Deactivate the user
        user.setIsActive(false);
        userRepository.save(user);

        //SEND EMAIL AFTER DEACTIVATION

        // Send email notification
        NotificationDTO notificationDTO = NotificationDTO.builder()
                .recipient(user.getEmail())
                .subject("Account Deactivated")
                .body("Your account has been deactivated. If this was a mistake, please contact support.")
                .build();
        emailService.sendEmail(notificationDTO);

        // Return a success response
        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Account deactivated successfully")
                .build();
    }


    @Override
    public Response<?> updatePassword(UpdatePasswordRequest updatePasswordRequest) {
        User user = getCurrentLoggedInUser();

        String newPassword = updatePasswordRequest.getNewPassword();

        // Check if the user's current password is NOT null.
        // This is the correct condition for a user with a password set.
        if (user.getPassword() != null) {
            String oldPassword = updatePasswordRequest.getOldPassword();

            // For a LOCAL user, both old and new passwords are required to change it.
            if (oldPassword == null || newPassword == null || oldPassword.isBlank() || newPassword.isBlank()) {
                throw new BadRequestException("Old and New Password Required");
            }

            // Validate the old password.
            if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
                throw new BadRequestException("Old Password not Correct");
            }

        } else {
            // If the user's current password is null (e.g., they authenticated via OAuth),
            // we just need a new password to set one.
            if (newPassword == null || newPassword.isBlank()) {
                throw new BadRequestException("New Password Required");
            }
        }

        // Set the new password regardless of whether the old one was checked.
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        // Send password change confirmation email.
        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("name", user.getFirstName());

        NotificationDTO passwordChangeEmail = NotificationDTO.builder()
                .recipient(user.getEmail())
                .subject("Your Password Was Successfully Changed")
                .templateName("email/password-change")
                .templateVariables(templateVariables)
                .build();

        emailService.sendEmail(passwordChangeEmail);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Password Changed Successfully")
                .build();
    }


    @Override
    public Response<UserDTO> getPublicProfile(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Public Information Not Found"));

        UserDTO userDTO = modelMapper.map(user, UserDTO.class);

        return Response.<UserDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("success")
                .data(userDTO)
                .build();
    }


    @Override
    @Transactional
    public Response<?> updateUserSocialLinks(List<UserSocialLinkDTO> socialLinkDTOS) {
        User user = getCurrentLoggedInUser();

        Map<Long, UserSocialLink> existingLinksMap = user.getUserLinks().stream()
                .filter(link -> link.getId() != null) // Only map existing links with an ID
                .collect(Collectors.toMap(UserSocialLink::getId, link -> link));

        List<UserSocialLink> updatedUserLinksCollection = new ArrayList<>();

        // Step 2: Process incoming DTOs (new or updated links)
        if (socialLinkDTOS != null) {
            for (UserSocialLinkDTO dto : socialLinkDTOS) {
                // Basic validation for incoming DTO
                if (dto.getSocialLinkType() == null || dto.getUrl() == null || dto.getUrl().isBlank()) {
                    throw new BadRequestException("Social link type and URL are required for all links.");
                }

                if (dto.getId() != null) {
                    // This DTO has an ID, meaning it's an attempt to update an existing link.
                    UserSocialLink existingLink = existingLinksMap.remove(dto.getId()); // Remove from map as it's being processed

                    if (existingLink != null) {
                        // Found an existing link for *this user* with the provided ID. Update it.
                        existingLink.setSocialLinkType(dto.getSocialLinkType());
                        existingLink.setUrl(dto.getUrl());
                        updatedUserLinksCollection.add(existingLink); // Add the managed, updated entity to our new collection
                    } else {
                        log.warn("Attempted to update social link with ID {} not found for current user. Ignoring this link from the request.", dto.getId());
                    }
                } else {
                    // This DTO has no ID, meaning it's a new social link to be created.
                    UserSocialLink newLink = modelMapper.map(dto, UserSocialLink.class);
                    newLink.setUser(user); // Important: Associate the new link with the current user
                    updatedUserLinksCollection.add(newLink); // Add the new entity to our collection
                }
            }
        }

        user.getUserLinks().clear(); // This removes all existing associations from the collection
        user.getUserLinks().addAll(updatedUserLinksCollection); // This adds back the (updated) existing and new links

        // Step 4: Save the user. JPA will detect changes to the 'userLinks' collection
        // and perform the necessary INSERTs, UPDATEs, and DELETEs due to CascadeType.ALL.
        userRepository.save(user);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("User social links updated successfully")
                .build();
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }

}
