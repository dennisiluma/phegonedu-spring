package com.phegonedu.utils;

import com.phegonedu.lecture.entity.Lecture;
import com.phegonedu.section.entity.Section;
import com.phegonedu.section.repo.SectionRepository;

import java.time.Duration;
import java.util.Objects;

public class SectionDurationCalculator {

    public static void updateSectionDuration(Section section, SectionRepository sectionRepository) {

        Duration totalDuration = calculateTotalDuration(section);
        Integer totalLectures = calculateTotalLectures(section);
        section.setDuration(totalDuration);
        section.setDurationString(formatDuration(totalDuration));
        section.setTotalLectures(totalLectures);
        sectionRepository.save(section);

    }


    private static Integer calculateTotalLectures(Section section) {
        return section.getLectures().size();
    }


    public static Duration calculateTotalDuration(Section section) {
        if (section.getLectures() == null) return Duration.ZERO;

        return section.getLectures().stream()
                .filter(Objects::nonNull)
                .map(Lecture::getDuration)
                .filter(Objects::nonNull)
                .reduce(Duration.ZERO, Duration::plus);
    }

    // Reuse the same formatDuration from CourseDurationCalculator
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