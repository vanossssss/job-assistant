package com.jobassistant.service.matching;

import com.jobassistant.dto.result.JobSearchResult;
import com.jobassistant.dto.result.MatchFactor;
import com.jobassistant.dto.result.MatchResult;
import com.jobassistant.entity.CandidateProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class HybridVacancyMatcher {

    private final RuleBasedVacancyMatcher ruleBasedVacancyMatcher;

    public MatchResult match(JobSearchResult vacancy,
                             CandidateProfile profile,
                             FieldWeightedTfidfMatcher tfidfMatcher) {
        MatchResult ruleResult = ruleBasedVacancyMatcher.match(vacancy, profile);
        double textScore = tfidfMatcher.score(vacancy, profile);

        List<MatchFactor> factors = new ArrayList<>();

        factors.add(new MatchFactor(
                "Формальная оценка",
                ruleResult.score(),
                "Оценка по навыкам, зарплате, опыту, формату работы, локации и актуальности."
        ));

        factors.add(new MatchFactor(
                "Текстовая оценка",
                textScore,
                "Оценка текстовой близости вакансии к профилю кандидата."
        ));

        double textCorrection = calculateTextCorrection(textScore);
        double finalScore = ruleResult.score() + textCorrection;

        factors.add(new MatchFactor(
                "Текстовая корректировка",
                round(textCorrection),
                "TF-IDF используется как небольшая корректировка к основной оценке."
        ));

        factors.addAll(ruleResult.factors());

        finalScore = round(clamp(finalScore));

        return new MatchResult(
                "Hybrid scoring",
                finalScore,
                resolveCategory(finalScore),
                factors
        );
    }

    private double calculateTextCorrection(double textScore) {
        if (textScore >= 80) return 5;
        if (textScore >= 65) return 3;
        if (textScore >= 45) return 0;
        if (textScore >= 30) return -2;
        return -5;
    }

    private String resolveCategory(double score) {
        if (score >= 80) return "Подходит";
        if (score >= 60) return "Частично подходит";
        if (score >= 40) return "Слабо подходит";
        return "Не подходит";
    }

    private double clamp(double value) {
        return Math.max(0, Math.min(100, value));
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
