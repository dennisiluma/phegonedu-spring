package com.phegon.lunchpad.repo;

import com.phegon.lunchpad.entity.LunchpadCandidate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface LunchpadCandidateRepo extends JpaRepository<LunchpadCandidate, Long> {

    @Query("SELECT AVG(l.overallPercentage) FROM LunchpadCandidate l")
    Double getAverageOverallScore();

    @Query("SELECT l.track, COUNT(l), AVG(l.overallPercentage) FROM LunchpadCandidate l GROUP BY l.track")
    List<Object[]> getTrackStatistics();

    @Query("SELECT DATE(l.createdAt), COUNT(l) FROM LunchpadCandidate l " +
           "WHERE l.createdAt BETWEEN :startDate AND :endDate " +
           "GROUP BY DATE(l.createdAt) ORDER BY DATE(l.createdAt) DESC")
    List<Object[]> getDailySubmissions(@Param("startDate") LocalDateTime startDate,
                                       @Param("endDate") LocalDateTime endDate);


    @Query("SELECT l FROM LunchpadCandidate l WHERE " +
            "LOWER(l.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(l.email) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(l.track) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<LunchpadCandidate> searchCandidates(@Param("search") String search, Pageable pageable);


    boolean existsByEmail(String email);

    long countByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate);
}