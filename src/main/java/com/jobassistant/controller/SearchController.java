package com.jobassistant.controller;

import com.jobassistant.dto.request.JobSearchRequest;
import com.jobassistant.dto.result.JobSearchResult;
import com.jobassistant.dto.result.ScoredJobSearchResult;
import com.jobassistant.entity.CandidateProfile;
import com.jobassistant.entity.User;
import com.jobassistant.service.CachedJobSearchService;
import com.jobassistant.service.CandidateProfileService;
import com.jobassistant.service.VacancyRankingService;
import com.jobassistant.utils.AuthUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class SearchController {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_PER_PAGE = 20;
    private static final int MAX_PER_PAGE = 30;

    private final CachedJobSearchService cachedJobSearchService;
    private final CandidateProfileService candidateProfileService;
    private final VacancyRankingService vacancyRankingService;
    private final AuthUtils authUtils;

    @GetMapping("/search")
    public ResponseEntity<?> search(
            @RequestParam(value = "query", required = false) String query,
            @RequestParam(value = "location", required = false) String location,
            @RequestParam(value = "page", required = false, defaultValue = "0") int page,
            @RequestParam(value = "perPage", required = false, defaultValue = "20") int perPage,
            @RequestParam(value = "refresh", required = false, defaultValue = "false") boolean refresh
    ) {
        String normalizedQuery = normalize(query);

        if (normalizedQuery.isBlank()) {
            return ResponseEntity.badRequest().body("Пустой поисковый запрос");
        }

        try {
            log.info("Получение текущего пользователя");

            User currentUser = authUtils.getCurrentUser();

            log.info("Получение профиля кандидата");

            CandidateProfile profile = candidateProfileService.getOrCreateProfile(currentUser);

            if (!candidateProfileService.isProfileFilled(profile)) {
                return ResponseEntity.badRequest().body("Сначала заполните профиль кандидата");
            }

            JobSearchRequest request = JobSearchRequest.builder()
                    .query(normalizedQuery)
                    .location(normalize(location))
                    .page(normalizePage(page))
                    .perPage(normalizePerPage(perPage))
                    .build();

            log.info("Запуск поиска вакансий: query={}, location={}, refresh={}",
                    request.query(),
                    request.location(),
                    refresh
            );

            Map<String, List<JobSearchResult>> rawResults =
                    cachedJobSearchService.search(request, refresh);

            int rawCount = rawResults.values()
                    .stream()
                    .mapToInt(List::size)
                    .sum();

            log.info("До ранжирования найдено вакансий: {}", rawCount);

            if (rawCount == 0) {
                return ResponseEntity.ok(List.of());
            }

            log.info("Запуск ранжирования вакансий");

            List<ScoredJobSearchResult> rankedResults =
                    vacancyRankingService.rank(rawResults, profile);

            log.info("После ранжирования вакансий: {}", rankedResults.size());

            return ResponseEntity.ok(rankedResults);

        } catch (Exception e) {
            log.error("Ошибка поиска вакансий", e);
            return ResponseEntity.internalServerError().body(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private int normalizePage(int page) {
        return Math.max(page, DEFAULT_PAGE);
    }

    private int normalizePerPage(int perPage) {
        if (perPage <= 0) {
            return DEFAULT_PER_PAGE;
        }

        return Math.min(perPage, MAX_PER_PAGE);
    }
}