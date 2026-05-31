package com.jobassistant.dto.request;

import com.jobassistant.dto.result.JobSearchResult;
import com.jobassistant.dto.result.MatchResult;

public record SaveVacancyRequest(
        JobSearchResult vacancy,
        MatchResult match
) {
}
