package com.jobassistant.provider;

import com.jobassistant.dto.request.JobSearchRequest;
import com.jobassistant.dto.result.JobSearchResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.AbstractMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobSearchFacade {

    private final List<JobSearchProvider> providers;

    @Qualifier("jobSearchExecutor")
    private final Executor jobSearchExecutor;

    public Map<String, List<JobSearchResult>> searchAll(JobSearchRequest request) {
        log.info(
                "Запуск поиска вакансий: query={}, location={}, page={}, perPage={}, providers={}",
                request.query(),
                request.location(),
                request.page(),
                request.perPage(),
                providers.size()
        );

        List<CompletableFuture<Map.Entry<String, List<JobSearchResult>>>> futures = providers.stream()
                .map(provider -> CompletableFuture.supplyAsync(
                        () -> searchSafely(provider, request),
                        jobSearchExecutor
                ))
                .toList();

        Map<String, List<JobSearchResult>> results = futures.stream()
                .map(CompletableFuture::join)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (first, second) -> first,
                        LinkedHashMap::new
                ));

        int total = results.values()
                .stream()
                .mapToInt(List::size)
                .sum();

        log.info("Поиск завершён. Всего найдено вакансий: {}", total);

        return results;
    }

    public List<JobSearchResult> searchByProvider(String providerName, JobSearchRequest request) {
        return providers.stream()
                .filter(provider -> provider.getProviderName().equalsIgnoreCase(providerName))
                .findFirst()
                .map(provider -> searchSafely(provider, request).getValue())
                .orElseThrow(() -> new RuntimeException("Провайдер не найден: " + providerName));
    }

    public List<String> getAvailableProviders() {
        return providers.stream()
                .map(JobSearchProvider::getProviderName)
                .toList();
    }

    private Map.Entry<String, List<JobSearchResult>> searchSafely(JobSearchProvider provider,
                                                                  JobSearchRequest request) {
        String providerName = provider.getProviderName();
        long startedAt = System.currentTimeMillis();

        try {
            log.info("Поиск через {} начат", providerName);

            List<JobSearchResult> results = provider.search(request);

            long duration = System.currentTimeMillis() - startedAt;

            log.info(
                    "{}: найдено {} вакансий за {} мс",
                    providerName,
                    results.size(),
                    duration
            );

            return new AbstractMap.SimpleEntry<>(providerName, results);

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startedAt;

            log.error(
                    "Ошибка поиска через {} за {} мс: {}",
                    providerName,
                    duration,
                    e.getMessage(),
                    e
            );

            return new AbstractMap.SimpleEntry<>(providerName, List.of());
        }
    }
}