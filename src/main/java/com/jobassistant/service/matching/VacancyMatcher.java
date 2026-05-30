package com.jobassistant.service.matching;

import com.jobassistant.dto.result.JobSearchResult;
import com.jobassistant.dto.result.MatchResult;
import com.jobassistant.entity.CandidateProfile;

public interface VacancyMatcher {

    String getName();

    MatchResult match(JobSearchResult vacancy, CandidateProfile profile);
}
