package com.jobassistant.dto.result;

import java.util.List;

public record MatchResult(
        String algorithm,
        double score,
        String category,
        List<MatchFactor> factors
) {
}
