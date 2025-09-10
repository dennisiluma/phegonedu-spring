package com.phegon.newsletter.repositories;

import com.phegon.newsletter.entity.NewsletterSubscriber;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface NewsletterSubscriberRepository extends JpaRepository<NewsletterSubscriber, Long> {
    Optional<NewsletterSubscriber> findByEmail(String email);
    boolean existsByEmail(String email);
    
    @Modifying
    @Query("UPDATE NewsletterSubscriber n SET n.isActive = false, n.unsubscribedAt = CURRENT_TIMESTAMP WHERE n.email = :email")
    void deactivateByEmail(@Param("email") String email);
}