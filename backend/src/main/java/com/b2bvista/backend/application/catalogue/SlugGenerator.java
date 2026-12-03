package com.b2bvista.backend.application.catalogue;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Function;

@Component
public class SlugGenerator {

    private static final String DEFAULT_SLUG = "category";

    public String generate(String name) {
        if (name == null || name.isBlank()) {
            return DEFAULT_SLUG;
        }
        String normalized = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        return normalized.isBlank() ? DEFAULT_SLUG : normalized;
    }

    public String generateUnique(String name, Function<String, Boolean> existsCheck) {
        String baseSlug = generate(name);
        String slug = baseSlug;
        int suffix = 2;
        while (existsCheck.apply(slug)) {
            slug = baseSlug + "-" + suffix++;
        }
        return slug;
    }
}
