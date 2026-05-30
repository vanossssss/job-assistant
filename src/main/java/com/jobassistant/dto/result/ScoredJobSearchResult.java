package com.jobassistant.dto.result;

public record ScoredJobSearchResult(
        JobSearchResult vacancy,
        MatchResult match
) {
}
