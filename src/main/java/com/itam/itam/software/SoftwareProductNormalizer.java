package com.itam.itam.software;

import java.util.Locale;
import java.util.Map;

/** Shared normalization rules for tenant software catalog product keys. */
final class SoftwareProductNormalizer {

    private static final String SEPARATOR = "|";
    private static final Map<String, String> NAME_ALIASES = Map.ofEntries(
            Map.entry("vs code", "visual studio code"),
            Map.entry("vscode", "visual studio code"),
            Map.entry("visual studio code", "visual studio code"),
            Map.entry("ms teams", "microsoft teams"),
            Map.entry("teams", "microsoft teams"),
            Map.entry("chrome", "google chrome")
    );

    private SoftwareProductNormalizer() {
    }

    static String normalizedKey(final String publisher, final String name, final String edition) {
        return normalizeName(name) + SEPARATOR + normalize(edition);
    }

    static String discoveredKey(final String name) {
        return normalizedKey(null, name, null);
    }

    private static String normalize(final String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.trim().replaceAll("[^\\p{Alnum}]+", " ").replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT).trim();
    }

    private static String normalizeName(final String value) {
        final String normalized = normalize(value);
        return NAME_ALIASES.getOrDefault(normalized, normalized);
    }
}
