package com.jobassistant.service;

import com.jobassistant.dto.result.JobSearchResult;
import com.jobassistant.dto.result.ScoredJobSearchResult;
import com.jobassistant.entity.CandidateProfile;
import com.jobassistant.service.matching.FieldWeightedTfidfMatcher;
import com.jobassistant.service.matching.HybridVacancyMatcher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class VacancyRankingService {

    private static final int MAX_VACANCIES_FOR_RANKING = 50;

    private final HybridVacancyMatcher hybridVacancyMatcher;

    public List<ScoredJobSearchResult> rank(
            Map<String, List<JobSearchResult>> groupedVacancies,
            CandidateProfile profile
    ) {
        List<JobSearchResult> vacancies = groupedVacancies.values()
                .stream()
                .flatMap(List::stream)
                .limit(MAX_VACANCIES_FOR_RANKING)
                .toList();

        if (vacancies.isEmpty()) {
            return List.of();
        }

        FieldWeightedTfidfMatcher tfidfMatcher =
                new FieldWeightedTfidfMatcher(vacancies, profile);

        return vacancies.stream()
                .map(vacancy -> new ScoredJobSearchResult(
                        vacancy,
                        hybridVacancyMatcher.match(vacancy, profile, tfidfMatcher)
                ))
                .sorted(Comparator.comparing(
                        item -> item.match().score(),
                        Comparator.reverseOrder()
                ))
                .toList();
    }
}
