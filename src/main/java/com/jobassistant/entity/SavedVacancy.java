package com.jobassistant.entity;

import com.jobassistant.dto.WorkFormat;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "saved_vacancy",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_saved_vacancy_user_source_url",
                        columnNames = {"user_id", "source_url"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class SavedVacancy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String externalId;

    private String source;

    @Column(nullable = false, length = 1000)
    private String sourceUrl;

    private String position;

    private String companyName;

    private String location;

    private boolean remote;

    @Enumerated(EnumType.STRING)
    private WorkFormat workFormat;

    private BigDecimal salaryFrom;

    private BigDecimal salaryTo;

    private String currency;

    private Boolean salaryGross;

    private String experience;

    private String employment;

    private String schedule;

    @Column(columnDefinition = "TEXT")
    private String requirements;

    @Column(columnDefinition = "TEXT")
    private String responsibilities;

    @Column(columnDefinition = "TEXT")
    private String description;

    private BigDecimal matchScore;

    private String matchCategory;

    @Enumerated(EnumType.STRING)
    private VacancyStatus status = VacancyStatus.SAVED;

    @Column(columnDefinition = "TEXT")
    private String notes;

    private LocalDateTime nextActionAt;

    private LocalDateTime savedAt;

    private LocalDateTime updatedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "saved_vacancy_skills",
            joinColumns = @JoinColumn(name = "saved_vacancy_id")
    )
    @Column(name = "skill")
    private List<String> skills = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        savedAt = now;
        updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
