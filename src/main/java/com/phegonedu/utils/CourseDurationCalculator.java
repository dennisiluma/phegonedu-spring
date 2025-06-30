package com.phegonedu.utils;

import com.phegonedu.course.entity.Course;
import com.phegonedu.course.repo.CourseRepository;
import com.phegonedu.lecture.entity.Lecture;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

public class CourseDurationCalculator {

    public static void updateCourseDuration(Course course, CourseRepository courseRepository) {
        Duration totalDuration = calculateTotalDuration(course);
        Integer totalSections = calculateTotalSections(course);
        Integer totalLectures = calculateTotalLectures(course);
        Integer totalEnrollments = calculateTotalEnrollments(course);

        course.setDuration(totalDuration);
        course.setDurationString(formatDuration(totalDuration));

        course.setTotalSections(totalSections);
        course.setTotalLectures(totalLectures);
        course.setTotalEnrollments(totalEnrollments);
        course.setUpdatedAt(LocalDateTime.now());

        courseRepository.save(course);
    }


    private static Integer calculateTotalSections(Course course) {
        return course.getSections() != null ? course.getSections().size() : 0;
    }

    /* Calculation Methods */
    private static Integer calculateTotalLectures(Course course) {
        return course.getSections() != null
                ? course.getSections().stream()
                .filter(Objects::nonNull)
                .mapToInt(s -> s.getLectures() != null ? s.getLectures().size() : 0)
                .sum()
                : 0;
    }

    private static Integer calculateTotalEnrollments(Course course) {
        return course.getEnrollments() != null ? course.getEnrollments().size() : 0;
    }


    public static Duration calculateTotalDuration(Course course) {
        if (course.getSections() == null) return Duration.ZERO;

        return course.getSections().stream()
                .filter(Objects::nonNull)
                .flatMap(section -> section.getLectures().stream())
                .filter(Objects::nonNull)
                .map(Lecture::getDuration)
                .filter(Objects::nonNull)
                .reduce(Duration.ZERO, Duration::plus);
    }

    private static String formatDuration(Duration duration) {
        if (duration == null) return "N/A";
        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();
        long seconds = duration.toSecondsPart();

        if (hours > 0) return String.format("%dh %02dm", hours, minutes);
        if (minutes > 0) return String.format("%dm %02ds", minutes, seconds);
        return String.format("%ds", seconds);
    }
}