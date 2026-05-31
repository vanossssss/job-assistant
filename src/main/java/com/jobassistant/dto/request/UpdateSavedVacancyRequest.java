package com.jobassistant.dto.request;

import com.jobassistant.entity.VacancyStatus;

import java.time.LocalDateTime;

public record UpdateSavedVacancyRequest(
        VacancyStatus status,
        String notes,
        LocalDateTime nextActionAt
) {
}
