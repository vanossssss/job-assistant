package com.jobassistant.service.matching;

import com.jobassistant.dto.result.JobSearchResult;
import com.jobassistant.entity.CandidateProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class FieldWeightedTfidfMatcher {

    private static final double TITLE_WEIGHT = 0.30;
    private static final double SKILLS_WEIGHT = 0.35;
    private static final double REQUIREMENTS_WEIGHT = 0.20;
    private static final double RESPONSIBILITIES_WEIGHT = 0.10;
    private static final double DESCRIPTION_WEIGHT = 0.05;
    private static final int DESCRIPTION_LIMIT = 700;

    private final TfidfVectorizer vectorizer;
    private final CosineSimilarity cosineSimilarity;

    public FieldWeightedTfidfMatcher(List<JobSearchResult> vacancies, CandidateProfile profile) {
        TextPreprocessor preprocessor = new TextPreprocessor();

        this.vectorizer = new TfidfVectorizer(preprocessor);
        this.cosineSimilarity = new CosineSimilarity();

        List<String> documents = new ArrayList<>();

        documents.add(buildProfileTitleText(profile));
        documents.add(buildProfileSkillsText(profile));
        documents.add(buildProfileRequirementsText(profile));
        documents.add(buildProfileResponsibilitiesText(profile));
        documents.add(buildProfileDescriptionText(profile));

        for (JobSearchResult vacancy : vacancies) {
            documents.add(nullToEmpty(vacancy.position()));
            documents.add(buildVacancySkillsText(vacancy));
            documents.add(nullToEmpty(vacancy.requirements()));
            documents.add(nullToEmpty(vacancy.responsibilities()));
            documents.add(limit(nullToEmpty(vacancy.description()), DESCRIPTION_LIMIT));
        }

        this.vectorizer.fit(documents);
    }

    public double score(JobSearchResult vacancy, CandidateProfile profile) {
        double titleScore = similarity(
                buildProfileTitleText(profile),
                nullToEmpty(vacancy.position())
        );

        double skillsScore = similarity(
                buildProfileSkillsText(profile),
                buildVacancySkillsText(vacancy)
        );

        double requirementsScore = similarity(
                buildProfileRequirementsText(profile),
                nullToEmpty(vacancy.requirements())
        );

        double responsibilitiesScore = similarity(
                buildProfileResponsibilitiesText(profile),
                nullToEmpty(vacancy.responsibilities())
        );

        double descriptionScore = similarity(
                buildProfileDescriptionText(profile),
                limit(nullToEmpty(vacancy.description()), DESCRIPTION_LIMIT)
        );

        double result =
                TITLE_WEIGHT * titleScore +
                        SKILLS_WEIGHT * skillsScore +
                        REQUIREMENTS_WEIGHT * requirementsScore +
                        RESPONSIBILITIES_WEIGHT * responsibilitiesScore +
                        DESCRIPTION_WEIGHT * descriptionScore;

        return round(result);
    }

    private double similarity(String firstText, String secondText) {
        Map<String, Double> firstVector = vectorizer.transform(firstText);
        Map<String, Double> secondVector = vectorizer.transform(secondText);

        double cosine = cosineSimilarity.calculate(firstVector, secondVector);
        double score = cosine * 100.0;
        double calibratedScore = score / 55.0 * 100.0;

        return Math.min(100.0, calibratedScore);
    }

    private String buildProfileTitleText(CandidateProfile profile) {
        return String.join(" ",
                nullToEmpty(profile.getDesiredPosition()),
                nullToEmpty(profile.getLevel())
        );
    }

    private String buildProfileSkillsText(CandidateProfile profile) {
        return String.join(" ",
                String.join(" ", safeList(profile.getRequiredSkills())),
                String.join(" ", safeList(profile.getOptionalSkills()))
        );
    }

    private String buildProfileRequirementsText(CandidateProfile profile) {
        return String.join(" ",
                nullToEmpty(profile.getDesiredPosition()),
                nullToEmpty(profile.getLevel()),
                String.join(" ", safeList(profile.getRequiredSkills()))
        );
    }

    private String buildProfileResponsibilitiesText(CandidateProfile profile) {
        return String.join(" ",
                nullToEmpty(profile.getDesiredPosition()),
                String.join(" ", safeList(profile.getRequiredSkills())),
                String.join(" ", safeList(profile.getOptionalSkills()))
        );
    }

    private String buildProfileDescriptionText(CandidateProfile profile) {
        return String.join(" ",
                nullToEmpty(profile.getDesiredPosition()),
                nullToEmpty(profile.getLevel()),
                String.join(" ", safeList(profile.getRequiredSkills())),
                String.join(" ", safeList(profile.getOptionalSkills()))
        );
    }

    private String buildVacancySkillsText(JobSearchResult vacancy) {
        return vacancy.skills() == null ? "" : String.join(" ", vacancy.skills());
    }

    private List<String> safeList(List<String> values) {
        return values == null ? List.of() : values;
    }

    private String limit(String value, int maxLength) {
        if (value == null) {
            return "";
        }

        if (value.length() <= maxLength) {
            return value;
        }

        return value.substring(0, maxLength);
    }

    private String nullToEmpty(String value) {
        return Objects.toString(value, "");
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
