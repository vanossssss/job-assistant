package com.jobassistant.service.matching;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

public class TextPreprocessor {

    private static final Set<String> STOP_WORDS = Set.of(
            "и", "в", "во", "на", "с", "со", "для", "по", "от", "до",
            "как", "что", "это", "мы", "вы", "наш", "ваш", "или", "а",
            "the", "and", "or", "to", "of", "in", "for", "with"
    );

    public List<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        String normalized = text.toLowerCase()
                .replace("c#", "csharp")
                .replace("c++", "cplusplus")
                .replace(".net", "dotnet")
                .replace("spring boot", "springboot")
                .replace("rest api", "restapi")
                .replaceAll("[^a-zа-я0-9+#.\\s-]", " ");

        return Arrays.stream(normalized.split("\\s+"))
                .map(String::trim)
                .filter(token -> token.length() > 1)
                .filter(token -> !STOP_WORDS.contains(token))
                .toList();
    }
}
