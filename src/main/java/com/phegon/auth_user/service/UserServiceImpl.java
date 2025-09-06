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
import com.phegon.storage.cloudflare.r2.R2StorageServiceImpl;
import com.phegon.storage.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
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
    private final R2StorageServiceImpl r2StorageService;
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

        String email = SecurityContextHolder.getContext().getAuthentication().getName();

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
            user.setFirstName(userDTO.getFirstName());
        }
        if (userDTO.getLastName() != null) {
            user.setLastName(userDTO.getLastName());
        }
        if (userDTO.getPhoneNumber() != null) {
            user.setPhoneNumber(userDTO.getPhoneNumber());
        }
        if (userDTO.getEmail() != null && !userDTO.getEmail().equals(user.getEmail())) {
            // Check if the new email is already taken
            if (userRepository.existsByEmail(userDTO.getEmail())) {
                throw new DuplicateResourceException("Email already exists");
            }
            user.setEmail(userDTO.getEmail());
        }
        if (userDTO.getAbout() != null) {
            user.setAbout(userDTO.getAbout());
        }
        if (userDTO.getPassword() != null) {
            user.setPassword(passwordEncoder.encode(userDTO.getPassword()));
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

        log.info("User account deactivated: {}", user.getEmail());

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
    @Transactional // Ensures that the collection operations are atomic
    public Response<?> updateUserSocialLinks(List<UserSocialLinkDTO> socialLinkDTOS) {
        // Fetch the user using the method that eagerly loads social links
        User user = getCurrentLoggedInUser();

        // No need for user.getUserLinks().size(); here, as findByEmailWithSocialLinks handles it.
        // It's already guaranteed to be initialized and managed within this transaction.

        // Step 1: Create a map of existing social links by their ID for efficient lookup
        // Collect existing links that *have an ID*. New ones from DB won't have an ID unless saved already.
        // We ensure we only map links that have an ID for lookup.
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
                        // Scenario: DTO has an ID, but that ID does not belong to this user's existing links.
                        // This means either:
                        // 1. The ID is invalid or belongs to another user (malicious/stale data).
                        // 2. The link was previously deleted from this user's profile but frontend still has its ID.
                        // Throwing an exception here makes the API very strict.
                        // If you prefer to silently ignore invalid IDs, just log a warning and don't add it.
                        log.warn("Attempted to update social link with ID {} not found for current user. Ignoring this link from the request.", dto.getId());
                        // Option for strictness: throw new BadRequestException("Social link with ID " + dto.getId() + " does not belong to your account.");
                    }
                } else {
                    // This DTO has no ID, meaning it's a new social link to be created.
                    UserSocialLink newLink = modelMapper.map(dto, UserSocialLink.class);
                    newLink.setUser(user); // Important: Associate the new link with the current user
                    updatedUserLinksCollection.add(newLink); // Add the new entity to our collection
                }
            }
        }

        // Step 3: Synchronize the user's social links collection.
        // This is the core logic that handles additions, updates, and deletions.
        // When user.getUserLinks().clear() is called, any UserSocialLink entities
        // that were in the original 'user.getUserLinks()' list but are *not*
        // re-added in 'updatedUserLinksCollection' become "orphans" and are
        // deleted from the database due to 'orphanRemoval = true'.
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

}
