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
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Component
public class RuleBasedVacancyMatcher implements VacancyMatcher {

    @Override
    public String getName() {
        return "Rule-based scoring";
    }

    @Override
    public MatchResult match(JobSearchResult vacancy, CandidateProfile profile) {
        List<MatchFactor> factors = new ArrayList<>();

        double skillsScore = calculateSkillsScore(vacancy, profile);
        double salaryScore = calculateSalaryScore(vacancy, profile);
        double formatScore = calculateWorkFormatScore(vacancy, profile);
        double locationScore = calculateLocationScore(vacancy, profile);
        double experienceScore = calculateExperienceScore(vacancy, profile);
        double freshnessScore = calculateFreshnessScore(vacancy);
        double exclusionScore = calculateExclusionScore(vacancy, profile);

        factors.add(new MatchFactor("Навыки", round(skillsScore), "Совпадение обязательных и дополнительных навыков."));
        factors.add(new MatchFactor("Зарплата", round(salaryScore), "Соответствие зарплатным ожиданиям."));
        factors.add(new MatchFactor("Формат работы", round(formatScore), "Соответствие формата работы предпочтениям."));
        factors.add(new MatchFactor("Локация", round(locationScore), "Соответствие города или удалённого формата."));
        factors.add(new MatchFactor("Опыт", round(experienceScore), "Соответствие требуемого опыта уровню кандидата."));
        factors.add(new MatchFactor("Актуальность", round(freshnessScore), "Оценка по дате публикации вакансии."));
        factors.add(new MatchFactor("Исключающие слова", round(exclusionScore), "Проверка нежелательных ключевых слов."));

        double score =
                0.35 * skillsScore +
                        0.15 * salaryScore +
                        0.15 * formatScore +
                        0.10 * locationScore +
                        0.10 * experienceScore +
                        0.05 * freshnessScore +
                        0.10 * exclusionScore;

        if (exclusionScore == 0) {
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

    private double calculateSkillsScore(JobSearchResult vacancy, CandidateProfile profile) {
        String vacancyText = buildVacancyText(vacancy);

        double requiredScore = calculateKeywordCoverage(vacancyText, profile.getRequiredSkills());
        double optionalScore = calculateKeywordCoverage(vacancyText, profile.getOptionalSkills());

        boolean hasRequired = profile.getRequiredSkills() != null && !profile.getRequiredSkills().isEmpty();
        boolean hasOptional = profile.getOptionalSkills() != null && !profile.getOptionalSkills().isEmpty();

        if (!hasRequired && !hasOptional) {
            return 50;
        }

        if (!hasOptional) {
            return requiredScore;
        }

        if (!hasRequired) {
            return optionalScore;
        }

        return 0.75 * requiredScore + 0.25 * optionalScore;
    }

    private double calculateKeywordCoverage(String text, List<String> keywords) {
        if (keywords == null || keywords.isEmpty()) {
            return 50;
        }

        long matched = keywords.stream()
                .filter(keyword -> containsTerm(text, keyword))
                .count();

        return 100.0 * matched / keywords.size();
    }

    private double calculateSalaryScore(JobSearchResult vacancy, CandidateProfile profile) {
        BigDecimal expectedSalary = profile.getExpectedSalary();

        if (expectedSalary == null) {
            return 50;
        }

        if (vacancy.salaryFrom() == null && vacancy.salaryTo() == null) {
            return profile.isSalaryRequired() ? 0 : 50;
        }

        if (vacancy.salaryFrom() != null
                && vacancy.salaryFrom().compareTo(expectedSalary) >= 0) {
            return 100;
        }

        if (vacancy.salaryTo() != null
                && vacancy.salaryTo().compareTo(expectedSalary) >= 0) {
            return 90;
        }

        BigDecimal minimumAcceptable = expectedSalary.multiply(BigDecimal.valueOf(0.8));

        if (vacancy.salaryTo() != null
                && vacancy.salaryTo().compareTo(minimumAcceptable) >= 0) {
            return 60;
        }

        return 25;
    }

    private double calculateWorkFormatScore(JobSearchResult vacancy, CandidateProfile profile) {
        WorkFormat preferred = profile.getPreferredWorkFormat();
        WorkFormat actual = resolveVacancyWorkFormat(vacancy);

        if (preferred == null || preferred == WorkFormat.UNKNOWN) {
            return 50;
        }

        if (profile.isRemoteRequired() && actual != WorkFormat.REMOTE) {
            return 0;
        }

        if (actual == preferred) {
            return 100;
        }

        if (preferred == WorkFormat.REMOTE && actual == WorkFormat.HYBRID) {
            return 70;
        }

        if (actual == WorkFormat.UNKNOWN) {
            return 50;
        }

        return 35;
    }

    private double calculateLocationScore(JobSearchResult vacancy, CandidateProfile profile) {
        WorkFormat workFormat = resolveVacancyWorkFormat(vacancy);

        if (workFormat == WorkFormat.REMOTE) {
            return 100;
        }

        if (profile.getLocation() == null || profile.getLocation().isBlank()) {
            return 50;
        }

        if (containsTerm(vacancy.location(), profile.getLocation())) {
            return 100;
        }

        if (workFormat == WorkFormat.HYBRID) {
            return 60;
        }

        return 30;
    }

    private double calculateExperienceScore(JobSearchResult vacancy, CandidateProfile profile) {
        int profileLevel = levelToNumber(profile.getLevel());
        int vacancyLevel = vacancyLevelToNumber(vacancy);

        if (profileLevel < 0 || vacancyLevel < 0) {
            return 50;
        }

        if (profileLevel >= vacancyLevel) {
            return 100;
        }

        if (profileLevel + 1 == vacancyLevel) {
            return 60;
        }

        return 20;
    }

    private double calculateFreshnessScore(JobSearchResult vacancy) {
        OffsetDateTime publishedAt = vacancy.publishedAt();

        if (publishedAt == null) {
            return 50;
        }

        long days = ChronoUnit.DAYS.between(publishedAt, LocalDate.now());

        if (days <= 3) return 100;
        if (days <= 7) return 80;
        if (days <= 14) return 60;
        if (days <= 30) return 35;

        return 10;
    }

    private double calculateExclusionScore(JobSearchResult vacancy, CandidateProfile profile) {
        if (profile.getExcludedKeywords() == null || profile.getExcludedKeywords().isEmpty()) {
            return 100;
        }

        String text = buildVacancyText(vacancy);

        boolean hasExcluded = profile.getExcludedKeywords().stream()
                .anyMatch(keyword -> containsTerm(text, keyword));

        return hasExcluded ? 0 : 100;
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

        String normalizedText = normalize(text);
        String normalizedTerm = normalize(term);

        if (normalizedTerm.length() <= 2) {
            return normalizedText.contains(normalizedTerm);
        }

        String regex = "(?iu)(^|[^\\p{L}\\p{N}+#.])"
                + Pattern.quote(normalizedTerm)
                + "([^\\p{L}\\p{N}+#.]|$)";

        return Pattern.compile(regex).matcher(normalizedText).find();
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
        return value == null ? "" : value.toLowerCase(Locale.ROOT).trim();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
