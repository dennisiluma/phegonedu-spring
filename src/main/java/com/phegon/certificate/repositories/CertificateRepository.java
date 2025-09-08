package com.phegon.certificate.repositories;

import com.phegon.auth_user.entity.User;
import com.phegon.certificate.entity.Certificate;
import com.phegon.course.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    List<Certificate> findByUserId(Long userId);

    Optional<Certificate> findByUserAndCourse(User user, Course course);

    boolean existsByCertificateNumber(String certificateNumber);

    Optional<Certificate> findByCertificateNumber(String certificateNumber);
}