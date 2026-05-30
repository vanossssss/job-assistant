package com.jobassistant.dto.request;

import com.jobassistant.dto.WorkFormat;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CandidateProfileRequest {

    private String desiredPosition;

    private String level;

    private String location;

    private WorkFormat preferredWorkFormat;

    private BigDecimal expectedSalary;

    private boolean remoteRequired;

    private boolean salaryRequired;

    private String requiredSkills;

    private String optionalSkills;

    private String excludedKeywords;
}
