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

        double textCorrection = calculateTextCorrection(ruleResult.score(), textScore);
        double finalScore = round(clamp(ruleResult.score() + textCorrection));

        List<MatchFactor> factors = new ArrayList<>();

        factors.add(new MatchFactor(
                "Формальная оценка",
                ruleResult.score(),
                "Оценка по должности, навыкам, зарплате, опыту, формату работы и локации."
        ));

        factors.add(new MatchFactor(
                "Текстовая оценка",
                textScore,
                "Оценка текстовой близости вакансии к профилю кандидата."
        ));

        factors.add(new MatchFactor(
                "Текстовая корректировка",
                round(textCorrection),
                "TF-IDF используется как вспомогательная корректировка к основной оценке."
        ));

        factors.addAll(ruleResult.factors());

        return new MatchResult(
                "Hybrid scoring",
                finalScore,
                resolveCategory(finalScore),
                factors
        );
    }

    private double calculateTextCorrection(double ruleScore, double textScore) {
        if (textScore >= 80) return 6;
        if (textScore >= 65) return 4;
        if (textScore >= 45) return 1;
        if (textScore >= 30) return 0;

        if (ruleScore >= 80) {
            return 0;
        }

        return -3;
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