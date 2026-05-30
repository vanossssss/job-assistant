package com.jobassistant.service.matching;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class CosineSimilarity {

    public double calculate(Map<String, Double> firstVector,
                            Map<String, Double> secondVector) {
        Set<String> terms = new HashSet<>();
        terms.addAll(firstVector.keySet());
        terms.addAll(secondVector.keySet());

        double dotProduct = 0;
        double firstNorm = 0;
        double secondNorm = 0;

        for (String term : terms) {
            double firstValue = firstVector.getOrDefault(term, 0.0);
            double secondValue = secondVector.getOrDefault(term, 0.0);

            dotProduct += firstValue * secondValue;
            firstNorm += firstValue * firstValue;
            secondNorm += secondValue * secondValue;
        }

        if (firstNorm == 0 || secondNorm == 0) {
            return 0;
        }

        return dotProduct / (Math.sqrt(firstNorm) * Math.sqrt(secondNorm));
    }
}
