package com.phegon.lunchpad.service;

import com.phegon.exceptions.BadRequestException;
import com.phegon.lunchpad.dto.AssessmentRequest;
import com.phegon.lunchpad.dto.CategoryScoreDTO;
import com.phegon.lunchpad.dto.LunchpadStudentDTO;
import com.phegon.lunchpad.entity.LunchpadCandidate;
import com.phegon.lunchpad.repo.LunchpadCandidateRepo;
import com.phegon.notification.dto.NotificationDTO;
import com.phegon.notification.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class LunchpadServiceImpl implements LunchpadService {

    private final LunchpadCandidateRepo lunchpadCandidateRepo;
    private final EmailService emailService;

    private static final String ADMIN_EMAIL = "lunchpadtech@gmail.com";

    @Override
    @Transactional
    public LunchpadStudentDTO submitAssessment(AssessmentRequest request) {
        log.info("Submitting assessment for email: {}", request.getEmail());

        // Check if email already exists
        boolean emailExists = lunchpadCandidateRepo.existsByEmail(request.getEmail());
        if (emailExists) {
            log.warn("Assessment already submitted for email: {}", request.getEmail());
            throw new BadRequestException("Assessment already submitted for this email. We'll get back to you shortly. Thank you!");
        }

        // Extract category percentages
        int webDevPercentage = 0;
        int mathPercentage = 0;
        int logicalPercentage = 0;
        int englishPercentage = 0;
        int mixedPercentage = 0;

        if (request.getCategoryScores() != null) {
            for (CategoryScoreDTO category : request.getCategoryScores()) {
                String name = category.getName();
                Integer percentage = category.getPercentage();
                
                if (name != null && percentage != null) {
                    switch (name) {
                        case "Web Development Basics":
                            webDevPercentage = percentage;
                            break;
                        case "Basic Mathematics":
                            mathPercentage = percentage;
                            break;
                        case "Logical Reasoning":
                            logicalPercentage = percentage;
                            break;
                        case "Basic English":
                            englishPercentage = percentage;
                            break;
                        case "Mixed Assessment":
                            mixedPercentage = percentage;
                            break;
                    }
                }
            }
        }

        // Create and save candidate
        LunchpadCandidate candidate = LunchpadCandidate.builder()
                .name(request.getName())
                .email(request.getEmail())
                .hasDevice(request.getHasDevice())
                .hasInternet(request.getHasInternet())
                .whatsapp(request.getWhatsapp())
                .track(request.getTrack())
                .comments(request.getComments())
                .overallPercentage(request.getOverallPercentage())
                .webDevPercentage(webDevPercentage)
                .mathPercentage(mathPercentage)
                .logicalPercentage(logicalPercentage)
                .englishPercentage(englishPercentage)
                .mixedPercentage(mixedPercentage)
                .build();

        LunchpadCandidate savedCandidate = lunchpadCandidateRepo.save(candidate);
        log.info("Assessment saved with ID: {}", savedCandidate.getId());

        // Send email notification to admin
        sendAssessmentNotificationEmail(savedCandidate, request.getCategoryScores());


        // Send email confirmation to user with their results
        sendUserConfirmationEmail(savedCandidate, request.getCategoryScores());

        return convertToDTO(savedCandidate);
    }

    @Override
    public LunchpadStudentDTO getCandidateById(Long id) {
        log.info("Fetching candidate by ID: {}", id);
        LunchpadCandidate candidate = lunchpadCandidateRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Candidate not found with ID: " + id));
        return convertToDTO(candidate);
    }


    @Override
    public Page<LunchpadStudentDTO> getAllCandidates(Pageable pageable) {
        log.info("Fetching all candidates with pagination");
        return lunchpadCandidateRepo.findAll(pageable)
                .map(this::convertToDTO);
    }

    @Override
    public Page<LunchpadStudentDTO> searchCandidates(String search, Pageable pageable) {
        log.info("Searching candidates for: {}", search);
        return lunchpadCandidateRepo.searchCandidates(search, pageable)
                .map(this::convertToDTO);
    }

    @Override
    public Object getStatistics() {
        log.info("Calculating assessment statistics");

        Double averageScore = lunchpadCandidateRepo.getAverageOverallScore();
        List<Object[]> trackStatsRaw = lunchpadCandidateRepo.getTrackStatistics();

        List<Map<String, Object>> trackStats = trackStatsRaw.stream()
                .map(stat -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("track", (String) stat[0]);
                    map.put("count", (Long) stat[1]);
                    map.put("averageScore", (Double) stat[2]);
                    return map;
                })
                .collect(Collectors.toList());

        // Last 7 days submissions
        LocalDateTime endDate = LocalDateTime.now();
        LocalDateTime startDate = endDate.minusDays(7);
        List<Object[]> dailyRaw = lunchpadCandidateRepo.getDailySubmissions(startDate, endDate);

        List<Map<String, Object>> dailySubmissions = dailyRaw.stream()
                .map(day -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("date", ((java.sql.Date) day[0]).toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE));
                    map.put("count", (Long) day[1]);
                    return map;
                })
                .collect(Collectors.toList());

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalAssessments", lunchpadCandidateRepo.count());
        stats.put("averageOverallScore", averageScore != null ? averageScore : 0.0);
        stats.put("byTrack", trackStats);
        stats.put("dailySubmissions", dailySubmissions);

        return stats;
    }

    @Override
    public long getSubmissionCountBetween(LocalDateTime startDate, LocalDateTime endDate) {
        return lunchpadCandidateRepo.countByCreatedAtBetween(startDate, endDate);
    }

    private LunchpadStudentDTO convertToDTO(LunchpadCandidate candidate) {
        return LunchpadStudentDTO.builder()
                .id(candidate.getId())
                .name(candidate.getName())
                .email(candidate.getEmail())
                .whatsapp(candidate.getWhatsapp())
                .hasInternet(candidate.getHasInternet())
                .hasDevice(candidate.getHasDevice())
                .track(candidate.getTrack())
                .comments(candidate.getComments())
                .overallPercentage(candidate.getOverallPercentage())
                .webDevPercentage(candidate.getWebDevPercentage())
                .mathPercentage(candidate.getMathPercentage())
                .logicalPercentage(candidate.getLogicalPercentage())
                .englishPercentage(candidate.getEnglishPercentage())
                .mixedPercentage(candidate.getMixedPercentage())
                .createdAt(candidate.getCreatedAt())
                .build();
    }





    private void sendAssessmentNotificationEmail(LunchpadCandidate candidate, List<CategoryScoreDTO> categoryScores) {
        log.info("sending email to admin");

        try {
            Map<String, Object> templateVariables = new HashMap<>();

            // User details
            templateVariables.put("name", candidate.getName());
            templateVariables.put("email", candidate.getEmail());
            templateVariables.put("whatsapp", candidate.getWhatsapp() != null ? candidate.getWhatsapp() : "Not provided");
            templateVariables.put("track", candidate.getTrack());
            templateVariables.put("comments", candidate.getComments() != null ? candidate.getComments() : "No comments");
            templateVariables.put("submittedAt", candidate.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

            // Basic Requirements (Technical Readiness)
            templateVariables.put("hasInternet", candidate.getHasInternet() != null ? candidate.getHasInternet() : "Not specified");
            templateVariables.put("hasDevice", candidate.getHasDevice() != null ? candidate.getHasDevice() : "Not specified");

            // Scores
            templateVariables.put("overallPercentage", candidate.getOverallPercentage());
            templateVariables.put("webDevPercentage", candidate.getWebDevPercentage());
            templateVariables.put("mathPercentage", candidate.getMathPercentage());
            templateVariables.put("logicalPercentage", candidate.getLogicalPercentage());
            templateVariables.put("englishPercentage", candidate.getEnglishPercentage());
            templateVariables.put("mixedPercentage", candidate.getMixedPercentage());

            // Category scores list for detailed breakdown
            templateVariables.put("categoryScores", categoryScores);

            // Determine performance level
            String performanceLevel;
            if (candidate.getOverallPercentage() >= 80) {
                performanceLevel = "Excellent";
            } else if (candidate.getOverallPercentage() >= 60) {
                performanceLevel = "Good";
            } else if (candidate.getOverallPercentage() >= 40) {
                performanceLevel = "Average";
            } else {
                performanceLevel = "Needs Improvement";
            }
            templateVariables.put("performanceLevel", performanceLevel);

            NotificationDTO emailNotification = NotificationDTO.builder()
                    .recipient(ADMIN_EMAIL)
                    .subject("🔔 New Assessment Submission - " + candidate.getName())
                    .templateName("email/lunchpad/assessment-notification")
                    .templateVariables(templateVariables)
                    .build();

            emailService.sendEmail(emailNotification);
            log.info("Assessment notification email sent to admin for candidate: {}", candidate.getEmail());

        } catch (Exception e) {
            log.error("Failed to send assessment notification email: {}", e.getMessage());
        }
    }



    private void sendUserConfirmationEmail(LunchpadCandidate candidate, List<CategoryScoreDTO> categoryScores) {
        log.info("sending email to student");

        try {
            Map<String, Object> templateVariables = new HashMap<>();

            // User details
            templateVariables.put("name", candidate.getName());
            templateVariables.put("email", candidate.getEmail());
            templateVariables.put("track", candidate.getTrack());
            templateVariables.put("submittedAt", candidate.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

            // Scores
            templateVariables.put("overallPercentage", candidate.getOverallPercentage());
            templateVariables.put("webDevPercentage", candidate.getWebDevPercentage());
            templateVariables.put("mathPercentage", candidate.getMathPercentage());
            templateVariables.put("logicalPercentage", candidate.getLogicalPercentage());
            templateVariables.put("englishPercentage", candidate.getEnglishPercentage());
            templateVariables.put("mixedPercentage", candidate.getMixedPercentage());

            templateVariables.put("categoryScores", categoryScores);

            templateVariables.put("currentYear", Year.now().getValue());

            // Determine performance level
            String performanceLevel;
            if (candidate.getOverallPercentage() >= 80) {
                performanceLevel = "Excellent";
            } else if (candidate.getOverallPercentage() >= 60) {
                performanceLevel = "Good";
            } else if (candidate.getOverallPercentage() >= 40) {
                performanceLevel = "Average";
            } else {
                performanceLevel = "Needs Improvement";
            }
            templateVariables.put("performanceLevel", performanceLevel);

            // Message based on performance
            String encouragementMessage;
            if (candidate.getOverallPercentage() >= 80) {
                encouragementMessage = "Excellent work! Your strong foundation shows great potential. Our team will reach out shortly to discuss next steps.";
            } else if (candidate.getOverallPercentage() >= 60) {
                encouragementMessage = "Good job! You have a solid understanding of the basics. We'll contact you soon to guide you on your learning journey.";
            } else if (candidate.getOverallPercentage() >= 40) {
                encouragementMessage = "Thank you for completing the assessment! Our mentorship program is designed to help you build from this foundation. We'll reach out shortly.";
            } else {
                encouragementMessage = "Thank you for your interest! Our program is perfect for beginners. We'll contact you soon to help you start your tech journey.";
            }
            templateVariables.put("encouragementMessage", encouragementMessage);

            NotificationDTO userEmail = NotificationDTO.builder()
                    .recipient(candidate.getEmail())
                    .subject("Your Tech Readiness Assessment Results - Lunchpad")
                    .templateName("email/lunchpad/user-assessment-results")
                    .templateVariables(templateVariables)
                    .build();

            emailService.sendEmail(userEmail);
            log.info("User confirmation email sent to: {}", candidate.getEmail());

        } catch (Exception e) {
            log.error("Failed to send user confirmation email to {}: {}", candidate.getEmail(), e.getMessage());
        }
    }

}