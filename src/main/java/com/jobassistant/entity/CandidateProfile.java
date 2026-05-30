package com.jobassistant.entity;

import com.jobassistant.dto.WorkFormat;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "candidate_profile")
@Getter
@Setter
@NoArgsConstructor
public class CandidateProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    private String desiredPosition;

    private String level;

    private String location;

    @Enumerated(EnumType.STRING)
    private WorkFormat preferredWorkFormat = WorkFormat.UNKNOWN;

    private BigDecimal expectedSalary;

    private boolean remoteRequired;

    private boolean salaryRequired;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "candidate_profile_required_skills",
            joinColumns = @JoinColumn(name = "candidate_profile_id")
    )
    @Column(name = "skill")
    private List<String> requiredSkills = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "candidate_profile_optional_skills",
            joinColumns = @JoinColumn(name = "candidate_profile_id")
    )
    @Column(name = "skill")
    private List<String> optionalSkills = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "candidate_profile_excluded_keywords",
            joinColumns = @JoinColumn(name = "candidate_profile_id")
    )
    @Column(name = "keyword")
    private List<String> excludedKeywords = new ArrayList<>();
}
