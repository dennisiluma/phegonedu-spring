package com.phegon.contact.service;

import com.phegon.contact.entity.ContactRequest;
import com.phegon.contact.repo.ContactRequestRepository;
import com.phegon.notification.dto.NotificationDTO;
import com.phegon.notification.service.EmailService;
import com.phegon.response.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class ContactServiceImpl implements ContactService {

    private final ContactRequestRepository contactRequestRepository;
    private final EmailService emailService;

    // Define the recipient email for contact requests

    @Value("${phegontech.support.email}")
    private String CONTACT_SUPPORT_EMAIL;

    @Transactional
    @Override
    public Response<ContactRequest> contactUs(ContactRequest contactRequest) {

        // 1. Determine if we should save to DB (DevDen doesn't save, others do)
        ContactRequest dataToProcess = contactRequest;
        String subjectPrefix = "New Contact Request: ";

        if ("DevDen".equalsIgnoreCase(contactRequest.getProjectType())) {
            subjectPrefix = "Topic Request from Dev Den: ";
        } else {
            // Save to database for non-DevDen requests
            dataToProcess = contactRequestRepository.save(contactRequest);
        }

        // 2. Prepare common template variables
        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("fullName", dataToProcess.getName());
        templateVariables.put("email", dataToProcess.getEmail());
        templateVariables.put("phoneNumber", dataToProcess.getPhoneNumber());
        templateVariables.put("companyName", dataToProcess.getCompanyName());
        templateVariables.put("projectType", dataToProcess.getProjectType());
        templateVariables.put("message", dataToProcess.getMessage());
        templateVariables.put("createdAt", dataToProcess.getCreatedAt());

        // 3. Construct Subject
        String emailSubject = subjectPrefix + dataToProcess.getName();
        if (dataToProcess.getProjectType() != null && !dataToProcess.getProjectType().isEmpty()) {
            emailSubject += " (" + dataToProcess.getProjectType() + ")";
        }

        // 4. Send Email
        NotificationDTO supportNotification = NotificationDTO.builder()
                .recipient(CONTACT_SUPPORT_EMAIL)
                .subject(emailSubject)
                .templateName("email/contact-request")
                .templateVariables(templateVariables)
                .build();

        emailService.sendEmail(supportNotification);

        return Response.<ContactRequest>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Contact request sent successfully. We'll get back to you soon!")
                .data(dataToProcess)
                .build();


    }
}







//
//package com.phegon.contact.service;
//
//import com.phegon.contact.entity.ContactRequest;
//import com.phegon.contact.repo.ContactRequestRepository;
//import com.phegon.notification.dto.NotificationDTO;
//import com.phegon.notification.service.EmailService;
//import com.phegon.response.Response;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.http.HttpStatus;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.util.HashMap;
//import java.util.Map;
//
//@Service
//@Slf4j
//@RequiredArgsConstructor
//public class ContactServiceImpl implements ContactService {
//
//    private final ContactRequestRepository contactRequestRepository;
//    private final EmailService emailService;
//
//    // Define the recipient email for contact requests
//
//    @Value("${phegontech.support.email}")
//    private String CONTACT_SUPPORT_EMAIL;
//
//    @Transactional
//    @Override
//    public Response<ContactRequest> contactUs(ContactRequest contactRequest) {
//
//        ContactRequest savedContactRequest = contactRequestRepository.save(contactRequest);
//
//        // Prepare template variables for the email
//        Map<String, Object> templateVariables = new HashMap<>();
//        templateVariables.put("fullName", savedContactRequest.getName());
//        templateVariables.put("email", savedContactRequest.getEmail());
//        templateVariables.put("phoneNumber", savedContactRequest.getPhoneNumber()); // Can be null/empty
//        templateVariables.put("companyName", savedContactRequest.getCompanyName()); // Can be null/empty
//        templateVariables.put("projectType", savedContactRequest.getProjectType());
//        templateVariables.put("message", savedContactRequest.getMessage());
//        templateVariables.put("createdAt", savedContactRequest.getCreatedAt()); // Pass LocalDateTime for formatting in template
//
//        // Construct the subject line
//        String emailSubject = "New Contact Request: " + savedContactRequest.getName();
//        if (savedContactRequest.getProjectType() != null && !savedContactRequest.getProjectType().isEmpty()) {
//            emailSubject += " (" + savedContactRequest.getProjectType() + ")";
//        }
//
//        // Build the NotificationDTO for the support email
//        NotificationDTO supportNotification = NotificationDTO.builder()
//                .recipient(CONTACT_SUPPORT_EMAIL)
//                .subject(emailSubject)
//                .templateName("email/contact-request") // Path to your new template
//                .templateVariables(templateVariables)
//                .build();
//
//        // Send the email asynchronously
//        emailService.sendEmail(supportNotification);
//
//        return Response.<ContactRequest>builder()
//                .statusCode(HttpStatus.OK.value())
//                .message("Contact request sent successfully. We'll get back to you soon!")
//                .data(savedContactRequest)
//                .build();
//    }
//}