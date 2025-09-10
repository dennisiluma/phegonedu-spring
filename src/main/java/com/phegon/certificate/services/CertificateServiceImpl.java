package com.phegon.certificate.services;

import com.phegon.auth_user.entity.User;
import com.phegon.auth_user.repo.UserRepository;
import com.phegon.auth_user.service.UserService;
import com.phegon.certificate.dtos.CertificateDTO;
import com.phegon.certificate.entity.Certificate;
import com.phegon.certificate.repositories.CertificateRepository;
import com.phegon.course.entity.Course;
import com.phegon.course.repo.CourseRepository;
import com.phegon.exceptions.NotFoundException;
import com.phegon.response.Response;
import com.phegon.storage.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CertificateServiceImpl implements CertificateService {

    private final CertificateRepository certificateRepository;
    private final FileStorageService cloudFileStorageService;
    private final ModelMapper modelMapper;
    private final UserService userService;
    private final UserRepository repository;
    private final CourseRepository courseRepository;


    private static final String CHARACTERS = "0123456789";
    private static final int CERT_NUMBER_LENGTH = 10;
    private static final SecureRandom RANDOM = new SecureRandom();


    @Transactional
    @Override
    public void generateAndSaveCertificate(User student, Course course) {
        // Step 1: Check if a certificate for this user and course already exists

        Optional<Certificate> existingCertificate = certificateRepository.findByUserAndCourse(student, course);
        if (existingCertificate.isPresent()) {
            log.info("Certificate for user '{}' and course '{}' already exists. Skipping generation.", student.getFirstName(), course.getTitle());
            return; // Exit the method early
        }

        // Step 2: Generate a unique certificate number
        String certificateNumber = generateUniqueCertificateNumber();

        String recipientName = student.getFirstName();
        if (student.getLastName() != null) {
            recipientName += " " + student.getLastName();
        }

        try {
            // 3. Generate certificate image
            BufferedImage certificateImage = createCertificateImage(recipientName, course.getTitle(),certificateNumber);
            ByteArrayOutputStream imageOut = new ByteArrayOutputStream();
            ImageIO.write(certificateImage, "png", imageOut);
            byte[] imageBytes = imageOut.toByteArray();

            // 4. Generate certificate PDF using PDFBox (Note: you will need to add this logic)
            // Using a placeholder for now as PDFBox is not available in this scope
            byte[] pdfBytes = createPdfFromImage(certificateImage);

            // 5. Upload to R2
            String uuidShort = UUID.randomUUID().toString().substring(0, 5);
            String baseFileName = "certificate_" + student.getFirstName() + "_" + uuidShort + "_" + course.getId() + "_" + student.getId();
            String imageKey = "certificates/" + baseFileName + ".png";
            String pdfKey = "certificates/" + baseFileName + ".pdf";

            MultipartFile imageMultipartFile = new ByteArrayMultipartFile("file.png", imageKey, "image/png", imageBytes);
            MultipartFile pdfMultipartFile = new ByteArrayMultipartFile("file.pdf", pdfKey, "application/pdf", pdfBytes);

            String imageUrl = cloudFileStorageService.uploadFile(imageKey, imageMultipartFile).toString();
            String pdfUrl = cloudFileStorageService.uploadFile(pdfKey, pdfMultipartFile).toString();

            // 6. Save to database
            Certificate certificate = Certificate.builder()
                    .user(student)
                    .course(course)
                    .recipientName(recipientName)
                    .imageUrl(imageUrl)
                    .pdfUrl(pdfUrl)
                    .certificateNumber(certificateNumber) // Add the new unique number
                    .issuedAt(LocalDateTime.now())
                    .build();
            certificateRepository.save(certificate);

        } catch (IOException e) {
            log.error("Failed to generate or save certificate: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to generate certificate", e);
        }
    }

    @Override
    public Response<CertificateDTO> verifyCertificate(String certificateNumber) {

        Optional<Certificate> certificate = certificateRepository.findByCertificateNumber(certificateNumber);

        if (certificate.isPresent()) {
            CertificateDTO certificateDTO = modelMapper.map(certificate.get(), CertificateDTO.class);
            return Response.<CertificateDTO>builder()
                    .statusCode(HttpStatus.OK.value())
                    .message("Certificate found.")
                    .data(certificateDTO)
                    .build();
        } else {
            return Response.<CertificateDTO>builder()
                    .statusCode(HttpStatus.OK.value())
                    .message("Certificate with number '" + certificateNumber + "' not found.")
                    .build();
        }
    }

    @Override
    public Response<List<CertificateDTO>> getMyCertificates() {

        User currentUser = userService.getCurrentLoggedInUser();

        List<Certificate> certificates = certificateRepository.findByUserId(currentUser.getId());

        if (certificates.isEmpty()) {
            return Response.<List<CertificateDTO>>builder()
                    .statusCode(HttpStatus.OK.value())
                    .message("No certificates found")
                    .data(List.of())
                    .build();
        }

        List<CertificateDTO> certificateDTOs = certificates.stream()
                .map(certificate -> modelMapper.map(certificate, CertificateDTO.class))
                .collect(Collectors.toList());

        return Response.<List<CertificateDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Certificates retrieved successfully.")
                .data(certificateDTOs)
                .build();
    }



    @Override
    public Response<CertificateDTO> generateAndSaveCertificateManual(CertificateDTO certificateDTO) {

        String email = certificateDTO.getEmail();
        String courseTitle = certificateDTO.getCourseTitle();

        User student = repository.findByEmail(email).orElseThrow(()-> new NotFoundException("User Not Found"));
        Course course = courseRepository.findByTitleIgnoreCase(courseTitle).orElseThrow(()-> new NotFoundException("Course Not Found"));

        Optional<Certificate> existingCertificate = certificateRepository.findByUserAndCourse(student, course);

        if (existingCertificate.isPresent()) {
            return verifyCertificate(existingCertificate.get().getCertificateNumber());
        }

        // Step 2: Generate a unique certificate number
        String certificateNumber = generateUniqueCertificateNumber();

        String recipientName = student.getFirstName();
        if (student.getLastName() != null) {
            recipientName += " " + student.getLastName();
        }

        try {
            // 3. Generate certificate image
            BufferedImage certificateImage = createCertificateImage(recipientName, course.getTitle(),certificateNumber);
            ByteArrayOutputStream imageOut = new ByteArrayOutputStream();
            ImageIO.write(certificateImage, "png", imageOut);
            byte[] imageBytes = imageOut.toByteArray();

            // 4. Generate certificate PDF using PDFBox (Note: you will need to add this logic)
            // Using a placeholder for now as PDFBox is not available in this scope
            byte[] pdfBytes = createPdfFromImage(certificateImage);

            // 5. Upload to R2
            String uuidShort = UUID.randomUUID().toString().substring(0, 5);
            String baseFileName = "certificate_" + student.getFirstName() + "_" + uuidShort + "_" + course.getId() + "_" + student.getId();
            String imageKey = "certificates/" + baseFileName + ".png";
            String pdfKey = "certificates/" + baseFileName + ".pdf";

            MultipartFile imageMultipartFile = new ByteArrayMultipartFile("file.png", imageKey, "image/png", imageBytes);
            MultipartFile pdfMultipartFile = new ByteArrayMultipartFile("file.pdf", pdfKey, "application/pdf", pdfBytes);

            String imageUrl = cloudFileStorageService.uploadFile(imageKey, imageMultipartFile).toString();
            String pdfUrl = cloudFileStorageService.uploadFile(pdfKey, pdfMultipartFile).toString();

            // 6. Save to database
            Certificate certificate = Certificate.builder()
                    .user(student)
                    .course(course)
                    .recipientName(recipientName)
                    .imageUrl(imageUrl)
                    .pdfUrl(pdfUrl)
                    .certificateNumber(certificateNumber)
                    .issuedAt(LocalDateTime.now())
                    .build();

            Certificate savedCertificate = certificateRepository.save(certificate);

            CertificateDTO certificateDTOResp = modelMapper.map(savedCertificate, CertificateDTO.class);

            return Response.<CertificateDTO>builder()
                    .statusCode(HttpStatus.OK.value())
                    .message("Certificates retrieved successfully")
                    .data(certificateDTOResp)
                    .build();

        } catch (IOException e) {
            log.error("Failed to generate or save certificate: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to generate certificate", e);
        }
    }


    private String generateUniqueCertificateNumber() {
        String uniqueNumber;
        do {
            StringBuilder sb = new StringBuilder(CERT_NUMBER_LENGTH);
            for (int i = 0; i < CERT_NUMBER_LENGTH; i++) {
                sb.append(CHARACTERS.charAt(RANDOM.nextInt(CHARACTERS.length())));
            }
            uniqueNumber = sb.toString();
        } while (certificateRepository.existsByCertificateNumber(uniqueNumber));
        return uniqueNumber;
    }

    private BufferedImage createCertificateImage(String recipientName, String courseTitle, String certificateNumber) {
        int width = 1600;
        int height = 1131;
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = img.createGraphics();

        // Enable anti-aliasing for smoother text rendering
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, width, height);

        g2d.setColor(new Color(0, 64, 128));
        g2d.drawRect(20, 20, width - 40, height - 40);

        // --- Unique Certificate Number (Top Right) ---
        g2d.setFont(new Font("Serif", Font.BOLD, 28));
        g2d.setColor(new Color(0, 64, 128));
        String certNumberDisplay = "Certificate No: " + certificateNumber;
        int certNumberX = width - g2d.getFontMetrics().stringWidth(certNumberDisplay) - 50;
        g2d.drawString(certNumberDisplay, certNumberX, 70);

        // --- Institute Name ---
        g2d.setFont(new Font("Serif", Font.BOLD, 60));
        g2d.setColor(new Color(0, 64, 128));
        String instituteName = "Phegon Academy";
        int instituteX = (width - g2d.getFontMetrics().stringWidth(instituteName)) / 2;
        g2d.drawString(instituteName, instituteX, 150);

        // --- Certificate of Completion ---
        g2d.setFont(new Font("Serif", Font.PLAIN, 40));
        String certText = "CERTIFICATE OF COMPLETION";
        int certTextX = (width - g2d.getFontMetrics().stringWidth(certText)) / 2;
        g2d.drawString(certText, certTextX, 250);

        // --- Certifies that ---
        g2d.setFont(new Font("Serif", Font.PLAIN, 30));
        String certifiesText = "This certifies that";
        int certifiesX = (width - g2d.getFontMetrics().stringWidth(certifiesText)) / 2;
        g2d.drawString(certifiesText, certifiesX, 350);

        // --- Recipient Name ---
        g2d.setFont(new Font("Serif", Font.BOLD, 80));
        g2d.setColor(Color.BLACK);
        int nameX = (width - g2d.getFontMetrics().stringWidth(recipientName)) / 2;
        g2d.drawString(recipientName, nameX, 480);

        // --- Has successfully completed ---
        g2d.setFont(new Font("Serif", Font.PLAIN, 30));
        g2d.setColor(new Color(51, 51, 51));
        String completedText = "has successfully completed the course";
        int completedX = (width - g2d.getFontMetrics().stringWidth(completedText)) / 2;
        g2d.drawString(completedText, completedX, 600);

        // --- Course Title ---
        g2d.setFont(new Font("Serif", Font.BOLD, 50));
        g2d.setColor(new Color(0, 64, 128));
        int courseX = (width - g2d.getFontMetrics().stringWidth(courseTitle)) / 2;
        g2d.drawString(courseTitle, courseX, 700);

        // --- Date and Signature ---
        g2d.setFont(new Font("Serif", Font.PLAIN, 24));
        g2d.setColor(new Color(51, 51, 51));

        // Date
        String dateText = "Date: " + LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("MMMM d, yyyy"));
        g2d.drawString(dateText, 250, 900);

        // Instructor Name
        String instructorText = "Dennis Iluma";
        int instructorX = width - g2d.getFontMetrics().stringWidth("Dennis Iluma (Director)") - 250;
        int instructorY = 920;
        g2d.drawString(instructorText, instructorX, instructorY);

        // Instructor Title on a new line
        String instructorTitle = "(Director)";
        // Use FontMetrics to calculate the vertical spacing
        int lineHeight = g2d.getFontMetrics().getHeight();
        g2d.drawString(instructorTitle, instructorX, instructorY + lineHeight);


        // Load and draw the signature image
        // Load and draw the signature image
        try {
            // Use ClassLoader to read the image from the resources folder
            // The Objects.requireNonNull is good for early detection if the resource is missing
            BufferedImage signature = ImageIO.read(Objects.requireNonNull(getClass().getClassLoader().getResourceAsStream("signatures/dennis_signature.png")));
            if (signature != null) {
                // Calculate optimal signature width and height
                // Let's assume a desired signature width, and scale height proportionally
                // You might need to adjust signatureWidth and padding based on your image
                int desiredSignatureWidth = 200; // Example: Set your desired width for the signature
                int signatureHeight = (int) (signature.getHeight() * ((double) desiredSignatureWidth / signature.getWidth()));

                // Calculate X position: center it above the instructor text
                int signatureX = instructorX + (g2d.getFontMetrics().stringWidth(instructorText) - desiredSignatureWidth) / 2;

                // Calculate Y position: place it a bit above the instructor's text,
                // taking into account its own height.
                // instructorY is the baseline for text, so we subtract to go up.
                //int signatureY = instructorY - signatureHeight - 5; // 5 pixels padding above text
                int signatureY = instructorY - signatureHeight + 20;

                g2d.drawImage(signature, signatureX, signatureY, desiredSignatureWidth, signatureHeight, null);
            }
        } catch (IOException | IllegalArgumentException e) {
            // Log the error if the image cannot be loaded
            log.error("Failed to load signature image, using fallback line: {}", e.getMessage());
            // Fallback: draw the signature line if the image fails to load
            g2d.drawLine(instructorX, instructorY - 30, instructorX + g2d.getFontMetrics().stringWidth(instructorText), instructorY - 30);
        }
//        try {
//            // Use ClassLoader to read the image from the resources folder
//            BufferedImage signature = ImageIO.read(Objects.requireNonNull(getClass().getClassLoader().getResourceAsStream("signatures/dennis_signature.png")));
//            if (signature != null) {
//                // Adjust the Y-coordinate to place the signature above the name
//                g2d.drawImage(signature, instructorX, instructorY - signature.getHeight() - 10, null);
//            }
//        } catch (IOException | IllegalArgumentException e) {
//            // Log the error if the image cannot be loaded
//            log.error("Failed to load signature image: {}", e.getMessage());
//            // Fallback: draw the signature line if the image fails to load
//            g2d.drawLine(instructorX, instructorY - 30, instructorX + g2d.getFontMetrics().stringWidth(instructorText), instructorY - 30);
//        }

        g2d.drawString(instructorText, instructorX, instructorY);

        g2d.dispose();
        return img;
    }
//    private BufferedImage createCertificateImage(String recipientName, String courseTitle, String certificateNumber) {
//        int width = 1600;
//        int height = 1131;
//        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
//        Graphics2D g2d = img.createGraphics();
//
//        // Enable anti-aliasing for smoother text rendering
//        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
//        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
//
//        g2d.setColor(Color.WHITE);
//        g2d.fillRect(0, 0, width, height);
//
//        g2d.setColor(new Color(0, 64, 128));
//        g2d.drawRect(20, 20, width - 40, height - 40);
//
//        // --- Unique Certificate Number (Top Right) ---
//        g2d.setFont(new Font("Serif", Font.BOLD, 28));
//        g2d.setColor(new Color(0, 64, 128));
//        String certNumberDisplay = "Certificate No: " + certificateNumber;
//        int certNumberX = width - g2d.getFontMetrics().stringWidth(certNumberDisplay) - 50;
//        g2d.drawString(certNumberDisplay, certNumberX, 70);
//
//        // --- Institute Name ---
//        g2d.setFont(new Font("Serif", Font.BOLD, 60));
//        g2d.setColor(new Color(0, 64, 128));
//        String instituteName = "Phegon Institute of Technology";
//        int instituteX = (width - g2d.getFontMetrics().stringWidth(instituteName)) / 2;
//        g2d.drawString(instituteName, instituteX, 150);
//
//        // --- Certificate of Completion ---
//        g2d.setFont(new Font("Serif", Font.PLAIN, 40));
//        String certText = "CERTIFICATE OF COMPLETION";
//        int certTextX = (width - g2d.getFontMetrics().stringWidth(certText)) / 2;
//        g2d.drawString(certText, certTextX, 250);
//
//        // --- Certifies that ---
//        g2d.setFont(new Font("Serif", Font.PLAIN, 30));
//        String certifiesText = "This certifies that";
//        int certifiesX = (width - g2d.getFontMetrics().stringWidth(certifiesText)) / 2;
//        g2d.drawString(certifiesText, certifiesX, 350);
//
//        // --- Recipient Name ---
//        g2d.setFont(new Font("Serif", Font.BOLD, 80));
//        g2d.setColor(Color.BLACK);
//        int nameX = (width - g2d.getFontMetrics().stringWidth(recipientName)) / 2;
//        g2d.drawString(recipientName, nameX, 480);
//
//        // --- Has successfully completed ---
//        g2d.setFont(new Font("Serif", Font.PLAIN, 30));
//        g2d.setColor(new Color(51, 51, 51));
//        String completedText = "has successfully completed the course";
//        int completedX = (width - g2d.getFontMetrics().stringWidth(completedText)) / 2;
//        g2d.drawString(completedText, completedX, 600);
//
//        // --- Course Title ---
//        g2d.setFont(new Font("Serif", Font.BOLD, 50));
//        g2d.setColor(new Color(0, 64, 128));
//        int courseX = (width - g2d.getFontMetrics().stringWidth(courseTitle)) / 2;
//        g2d.drawString(courseTitle, courseX, 700);
//
//        // --- Date and Signature ---
//        g2d.setFont(new Font("Serif", Font.PLAIN, 24));
//        g2d.setColor(new Color(51, 51, 51));
//
//        // Date
//        String dateText = "Date: " + LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("MMMM d, yyyy"));
//        g2d.drawString(dateText, 250, 900);
//
//        // Signature Line
//        g2d.drawLine(width - g2d.getFontMetrics().stringWidth("Dennis Iluma (Director)") - 250, 890, width - 250, 890);
//
//        // Instructor Name/Title
//        String instructorText = "Dennis Iluma (Director)";
//        g2d.drawString(instructorText, width - g2d.getFontMetrics().stringWidth(instructorText) - 250, 920);
//
//        g2d.dispose();
//        return img;
//    }


    private byte[] createPdfFromImage(BufferedImage image) throws IOException {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             PDDocument document = new PDDocument()) {

            PDPage page = new PDPage(new PDRectangle(image.getWidth(), image.getHeight()));
            document.addPage(page);

            PDImageXObject pdImage = LosslessFactory.createFromImage(document, image);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                contentStream.drawImage(pdImage, 0, 0, page.getMediaBox().getWidth(), page.getMediaBox().getHeight());
            }

            document.save(baos);
            return baos.toByteArray();
        }
    }

}