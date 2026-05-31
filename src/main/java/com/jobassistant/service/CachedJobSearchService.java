package com.jobassistant.service;

import com.jobassistant.dto.request.JobSearchRequest;
import com.jobassistant.dto.result.JobSearchResult;
import com.jobassistant.provider.JobSearchFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CachedJobSearchService {

    private static final String CACHE_NAME = "jobSearchResults";

    private final JobSearchFacade jobSearchFacade;
    private final CacheManager cacheManager;

    public Map<String, List<JobSearchResult>> search(JobSearchRequest request, boolean refresh) {
        Cache cache = cacheManager.getCache(CACHE_NAME);

        if (cache == null) {
            return jobSearchFacade.searchAll(request);
        }

        String key = buildKey(request);

        if (refresh) {
            cache.evict(key);
        }

        Cache.ValueWrapper wrapper = cache.get(key);

        if (wrapper != null) {
            Object cachedValue = wrapper.get();

            if (cachedValue instanceof Map<?, ?> cachedMap) {
                @SuppressWarnings("unchecked")
                Map<String, List<JobSearchResult>> result =
                        (Map<String, List<JobSearchResult>>) cachedMap;

                return result;
            }
        }

        Map<String, List<JobSearchResult>> freshResult = jobSearchFacade.searchAll(request);

        if (hasResults(freshResult)) {
            cache.put(key, freshResult);
        }

        return freshResult;
    }

    private boolean hasResults(Map<String, List<JobSearchResult>> results) {
        if (results == null || results.isEmpty()) {
            return false;
        }

        return results.values()
                .stream()
                .mapToInt(List::size)
                .sum() > 0;
    }

    private String buildKey(JobSearchRequest request) {
        return normalize(request.query())
                + "|"
                + normalize(request.location())
                + "|"
                + request.page()
                + "|"
                + request.perPage();
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }
}