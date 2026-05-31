package com.jobassistant.dto.result;

import com.jobassistant.dto.WorkFormat;
import com.jobassistant.entity.SavedVacancy;
import com.jobassistant.entity.VacancyStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SavedVacancyResponse(
        Long id,
        String externalId,
        String source,
        String sourceUrl,
        String position,
        String companyName,
        String location,
        boolean remote,
        WorkFormat workFormat,
        BigDecimal salaryFrom,
        BigDecimal salaryTo,
        String currency,
        Boolean salaryGross,
        String experience,
        String employment,
        String schedule,
        List<String> skills,
        String requirements,
        String responsibilities,
        String description,
        BigDecimal matchScore,
        String matchCategory,
        VacancyStatus status,
        String notes,
        LocalDateTime nextActionAt,
        LocalDateTime savedAt,
        LocalDateTime updatedAt
) {

    public static SavedVacancyResponse from(SavedVacancy vacancy) {
        return new SavedVacancyResponse(
                vacancy.getId(),
                vacancy.getExternalId(),
                vacancy.getSource(),
                vacancy.getSourceUrl(),
                vacancy.getPosition(),
                vacancy.getCompanyName(),
                vacancy.getLocation(),
                vacancy.isRemote(),
                vacancy.getWorkFormat(),
                vacancy.getSalaryFrom(),
                vacancy.getSalaryTo(),
                vacancy.getCurrency(),
                vacancy.getSalaryGross(),
                vacancy.getExperience(),
                vacancy.getEmployment(),
                vacancy.getSchedule(),
                vacancy.getSkills(),
                vacancy.getRequirements(),
                vacancy.getResponsibilities(),
                vacancy.getDescription(),
                vacancy.getMatchScore(),
                vacancy.getMatchCategory(),
                vacancy.getStatus(),
                vacancy.getNotes(),
                vacancy.getNextActionAt(),
                vacancy.getSavedAt(),
                vacancy.getUpdatedAt()
        );
    }
}