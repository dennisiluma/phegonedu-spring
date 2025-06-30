package com.phegonedu.auth_user.entity;

import com.phegonedu.enums.SocialLinkType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "user_social_links")
public class UserSocialLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING) // Store enum name as a String in the database
    @Column(nullable = false, length = 20) // Ensure enough length for enum names (e.g., 'INSTAGRAM', 'PORTFOLIO')
    private SocialLinkType socialLinkType; // Now uses the simple enum

    @Column(nullable = false, length = 255)
    private String url;

}