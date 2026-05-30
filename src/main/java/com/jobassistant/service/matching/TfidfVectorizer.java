package com.jobassistant.service.matching;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class TfidfVectorizer {

    private final TextPreprocessor preprocessor;
    private final Map<String, Double> idf = new HashMap<>();

    public TfidfVectorizer(TextPreprocessor preprocessor) {
        this.preprocessor = preprocessor;
    }

    public void fit(List<String> documents) {
        Map<String, Integer> documentFrequency = new HashMap<>();

        for (String document : documents) {
            Set<String> uniqueTerms = new HashSet<>(preprocessor.tokenize(document));

            for (String term : uniqueTerms) {
                documentFrequency.put(term, documentFrequency.getOrDefault(term, 0) + 1);
            }
        }

        int documentCount = documents.size();

        for (Map.Entry<String, Integer> entry : documentFrequency.entrySet()) {
            double value = Math.log((documentCount + 1.0) / (entry.getValue() + 1.0)) + 1.0;
            idf.put(entry.getKey(), value);
        }
    }

    public Map<String, Double> transform(String document) {
        List<String> tokens = preprocessor.tokenize(document);

        if (tokens.isEmpty()) {
            return Map.of();
        }

        Map<String, Integer> termCounts = new HashMap<>();

        for (String token : tokens) {
            termCounts.put(token, termCounts.getOrDefault(token, 0) + 1);
        }

        Map<String, Double> vector = new HashMap<>();

        for (Map.Entry<String, Integer> entry : termCounts.entrySet()) {
            String term = entry.getKey();
            double tf = entry.getValue() / (double) tokens.size();
            double idfValue = idf.getOrDefault(term, 0.0);

            vector.put(term, tf * idfValue);
        }

        return vector;
    }
}