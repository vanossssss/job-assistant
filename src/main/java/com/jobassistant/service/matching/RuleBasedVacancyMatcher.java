package com.jobassistant.service.matching;

import com.jobassistant.dto.result.JobSearchResult;
import com.jobassistant.dto.result.MatchFactor;
import com.jobassistant.dto.result.MatchResult;
import com.jobassistant.dto.WorkFormat;
import com.jobassistant.entity.CandidateProfile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
public class RuleBasedVacancyMatcher implements VacancyMatcher {

    @Override
    public String getName() {
        return "Rule-based scoring";
    }

    @Override
    public MatchResult match(JobSearchResult vacancy, CandidateProfile profile) {
        List<WeightedScore> scores = new ArrayList<>();
        List<MatchFactor> factors = new ArrayList<>();

        Double positionScore = calculatePositionScore(vacancy, profile);
        Double skillsScore = calculateSkillsScore(vacancy, profile);
        Double salaryScore = calculateSalaryScore(vacancy, profile);
        Double formatScore = calculateWorkFormatScore(vacancy, profile);
        Double locationScore = calculateLocationScore(vacancy, profile);
        Double experienceScore = calculateExperienceScore(vacancy, profile);
        Double freshnessScore = calculateFreshnessScore(vacancy);
        Double exclusionScore = calculateExclusionScore(vacancy, profile);

        add(scores, factors, "Должность", positionScore, 0.20,
                "Совпадение названия вакансии с желаемой должностью.");

        add(scores, factors, "Навыки", skillsScore, 0.45,
                "Совпадение обязательных и дополнительных навыков.");

        add(scores, factors, "Зарплата", salaryScore, 0.12,
                "Соответствие зарплатным ожиданиям.");

        add(scores, factors, "Формат работы", formatScore, 0.10,
                "Соответствие формата работы предпочтениям кандидата.");

        add(scores, factors, "Локация", locationScore, 0.06,
                "Соответствие города или удалённого формата.");

        add(scores, factors, "Опыт", experienceScore, 0.10,
                "Соответствие требуемого опыта уровню кандидата.");

        add(scores, factors, "Актуальность", freshnessScore, 0.04,
                "Оценка по дате публикации вакансии.");

        add(scores, factors, "Исключающие слова", exclusionScore, 0.15,
                "Проверка нежелательных ключевых слов.");

        double score = calculateWeightedAverage(scores);

        if (exclusionScore != null && exclusionScore == 0) {
            score = Math.min(score, 35);
        }

        score = round(clamp(score));

        return new MatchResult(
                getName(),
                score,
                resolveCategory(score),
                factors
        );
    }

    private void add(List<WeightedScore> scores,
                     List<MatchFactor> factors,
                     String name,
                     Double score,
                     double weight,
                     String description) {
        if (score == null) {
            return;
        }

        scores.add(new WeightedScore(score, weight));
        factors.add(new MatchFactor(name, round(score), description));
    }

    private double calculateWeightedAverage(List<WeightedScore> scores) {
        if (scores.isEmpty()) {
            return 50;
        }

        double weightedSum = 0;
        double totalWeight = 0;

        for (WeightedScore score : scores) {
            weightedSum += score.score() * score.weight();
            totalWeight += score.weight();
        }

        if (totalWeight == 0) {
            return 50;
        }

        return weightedSum / totalWeight;
    }

    private Double calculatePositionScore(JobSearchResult vacancy, CandidateProfile profile) {
        if (profile.getDesiredPosition() == null || profile.getDesiredPosition().isBlank()) {
            return null;
        }

        String vacancyText = String.join(" ",
                nullToEmpty(vacancy.position()),
                nullToEmpty(vacancy.requirements()),
                nullToEmpty(vacancy.description())
        );

        List<String> desiredTokens = tokenize(profile.getDesiredPosition());

        if (desiredTokens.isEmpty()) {
            return null;
        }

        Set<String> vacancyTokens = new HashSet<>(tokenize(vacancyText));

        long matched = desiredTokens.stream()
                .filter(vacancyTokens::contains)
                .count();

        return 100.0 * matched / desiredTokens.size();
    }

    private Double calculateSkillsScore(JobSearchResult vacancy, CandidateProfile profile) {
        String vacancyText = buildVacancyText(vacancy);

        Double requiredScore = calculateKeywordCoverage(vacancyText, profile.getRequiredSkills());
        Double optionalScore = calculateKeywordCoverage(vacancyText, profile.getOptionalSkills());

        if (requiredScore == null && optionalScore == null) {
            return null;
        }

        if (requiredScore != null && optionalScore != null) {
            return 0.80 * requiredScore + 0.20 * optionalScore;
        }

        if (requiredScore != null) {
            return requiredScore;
        }

        return optionalScore;
    }

    private Double calculateKeywordCoverage(String text, List<String> keywords) {
        if (keywords == null || keywords.isEmpty()) {
            return null;
        }

        long matched = keywords.stream()
                .filter(keyword -> containsTerm(text, keyword))
                .count();

        return 100.0 * matched / keywords.size();
    }

    private Double calculateSalaryScore(JobSearchResult vacancy, CandidateProfile profile) {
        BigDecimal expectedSalary = profile.getExpectedSalary();

        if (expectedSalary == null) {
            return null;
        }

        if (vacancy.salaryFrom() == null && vacancy.salaryTo() == null) {
            return profile.isSalaryRequired() ? 0.0 : null;
        }

        if (vacancy.salaryFrom() != null
                && vacancy.salaryFrom().compareTo(expectedSalary) >= 0) {
            return 100.0;
        }

        if (vacancy.salaryTo() != null
                && vacancy.salaryTo().compareTo(expectedSalary) >= 0) {
            return 90.0;
        }

        BigDecimal minimumAcceptable = expectedSalary.multiply(BigDecimal.valueOf(0.8));

        if (vacancy.salaryTo() != null
                && vacancy.salaryTo().compareTo(minimumAcceptable) >= 0) {
            return 60.0;
        }

        return 25.0;
    }

    private Double calculateWorkFormatScore(JobSearchResult vacancy, CandidateProfile profile) {
        WorkFormat preferred = profile.getPreferredWorkFormat();
        WorkFormat actual = resolveVacancyWorkFormat(vacancy);

        if ((preferred == null || preferred == WorkFormat.UNKNOWN) && !profile.isRemoteRequired()) {
            return null;
        }

        if (actual == WorkFormat.UNKNOWN && !profile.isRemoteRequired()) {
            return null;
        }

        if (profile.isRemoteRequired()) {
            return actual == WorkFormat.REMOTE ? 100.0 : 0.0;
        }

        if (actual == preferred) {
            return 100.0;
        }

        if (preferred == WorkFormat.REMOTE && actual == WorkFormat.HYBRID) {
            return 70.0;
        }

        if (preferred == WorkFormat.HYBRID && actual == WorkFormat.REMOTE) {
            return 85.0;
        }

        return 35.0;
    }

    private Double calculateLocationScore(JobSearchResult vacancy, CandidateProfile profile) {
        if (profile.getLocation() == null || profile.getLocation().isBlank()) {
            return null;
        }

        WorkFormat workFormat = resolveVacancyWorkFormat(vacancy);

        if (workFormat == WorkFormat.REMOTE || vacancy.remote()) {
            return 100.0;
        }

        if (vacancy.location() == null || vacancy.location().isBlank()) {
            return null;
        }

        if (containsTerm(vacancy.location(), profile.getLocation())) {
            return 100.0;
        }

        if (workFormat == WorkFormat.HYBRID) {
            return 60.0;
        }

        return 30.0;
    }

    private Double calculateExperienceScore(JobSearchResult vacancy, CandidateProfile profile) {
        int profileLevel = levelToNumber(profile.getLevel());
        int vacancyLevel = vacancyLevelToNumber(vacancy);

        if (profileLevel < 0 || vacancyLevel < 0) {
            return null;
        }

        if (profileLevel >= vacancyLevel) {
            return 100.0;
        }

        if (profileLevel + 1 == vacancyLevel) {
            return 60.0;
        }

        return 20.0;
    }

    private Double calculateFreshnessScore(JobSearchResult vacancy) {
        OffsetDateTime publishedAt = vacancy.publishedAt();

        if (publishedAt == null) {
            return null;
        }

        long days = ChronoUnit.DAYS.between(publishedAt, LocalDate.now());

        if (days <= 3) return 100.0;
        if (days <= 7) return 80.0;
        if (days <= 14) return 60.0;
        if (days <= 30) return 35.0;

        return 10.0;
    }

    private Double calculateExclusionScore(JobSearchResult vacancy, CandidateProfile profile) {
        if (profile.getExcludedKeywords() == null || profile.getExcludedKeywords().isEmpty()) {
            return null;
        }

        String text = buildVacancyText(vacancy);

        boolean hasExcluded = profile.getExcludedKeywords().stream()
                .anyMatch(keyword -> containsTerm(text, keyword));

        return hasExcluded ? 0.0 : 100.0;
    }

    private WorkFormat resolveVacancyWorkFormat(JobSearchResult vacancy) {
        if (vacancy.workFormat() != null) {
            return vacancy.workFormat();
        }

        if (vacancy.remote()) {
            return WorkFormat.REMOTE;
        }

        return WorkFormat.UNKNOWN;
    }

    private int levelToNumber(String level) {
        String text = normalize(level);

        if (text.contains("intern") || text.contains("стаж")) return 0;
        if (text.contains("junior") || text.contains("джун")) return 1;
        if (text.contains("middle") || text.contains("мидл")) return 2;
        if (text.contains("senior") || text.contains("сеньор")) return 3;
        if (text.contains("lead") || text.contains("лид")) return 4;

        return -1;
    }

    private int vacancyLevelToNumber(JobSearchResult vacancy) {
        String text = normalize(String.join(" ",
                nullToEmpty(vacancy.position()),
                nullToEmpty(vacancy.experience()),
                nullToEmpty(vacancy.requirements()),
                nullToEmpty(vacancy.description())
        ));

        if (text.isBlank()) return -1;

        if (text.contains("нет опыта") || text.contains("intern") || text.contains("стаж")) return 0;
        if (text.contains("junior") || text.contains("джун") || text.contains("1-3") || text.contains("1–3")) return 1;
        if (text.contains("middle") || text.contains("мидл") || text.contains("3-6") || text.contains("3–6")) return 2;
        if (text.contains("senior") || text.contains("сеньор") || text.contains("более 6") || text.contains("от 6 лет")) return 3;
        if (text.contains("lead") || text.contains("лид")) return 4;

        return -1;
    }

    private String buildVacancyText(JobSearchResult vacancy) {
        return normalize(String.join(" ",
                nullToEmpty(vacancy.position()),
                nullToEmpty(vacancy.companyName()),
                nullToEmpty(vacancy.location()),
                nullToEmpty(vacancy.experience()),
                nullToEmpty(vacancy.employment()),
                nullToEmpty(vacancy.schedule()),
                vacancy.skills() == null ? "" : String.join(" ", vacancy.skills()),
                nullToEmpty(vacancy.requirements()),
                nullToEmpty(vacancy.responsibilities()),
                nullToEmpty(vacancy.description())
        ));
    }

    private boolean containsTerm(String text, String term) {
        if (text == null || text.isBlank() || term == null || term.isBlank()) {
            return false;
        }

        List<String> termTokens = tokenize(term);

        if (termTokens.isEmpty()) {
            return false;
        }

        Set<String> textTokens = new HashSet<>(tokenize(text));

        if (termTokens.size() == 1) {
            return textTokens.contains(termTokens.get(0));
        }

        return textTokens.containsAll(termTokens)
                || compact(text).contains(compact(term));
    }

    private List<String> tokenize(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }

        return normalize(value)
                .replace("c#", "csharp")
                .replace("c++", "cplusplus")
                .replace(".net", "dotnet")
                .replaceAll("[^\\p{L}\\p{N}+#]+", " ")
                .trim()
                .split("\\s+").length == 1
                ? List.of(normalize(value)
                .replace("c#", "csharp")
                .replace("c++", "cplusplus")
                .replace(".net", "dotnet")
                .replaceAll("[^\\p{L}\\p{N}+#]+", " ")
                .trim())
                : List.of(normalize(value)
                .replace("c#", "csharp")
                .replace("c++", "cplusplus")
                .replace(".net", "dotnet")
                .replaceAll("[^\\p{L}\\p{N}+#]+", " ")
                .trim()
                .split("\\s+"));
    }

    private String compact(String value) {
        return normalize(value).replaceAll("[^\\p{L}\\p{N}+#]+", "");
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

    private String normalize(String value) {
        return value == null
                ? ""
                : value.toLowerCase(Locale.ROOT).replace('ё', 'е').trim();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private record WeightedScore(double score, double weight) {
    }
}