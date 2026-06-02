package com.itam.itam.software;

import java.util.Locale;

/** Shared normalization rules for tenant software catalog product keys. */
final class SoftwareProductNormalizer {

    private static final String SEPARATOR = "|";

    private SoftwareProductNormalizer() {
    }

    static String normalizedKey(final String publisher, final String name, final String edition) {
        return normalize(name) + SEPARATOR + normalize(edition);
    }

    static String discoveredKey(final String name) {
        return normalizedKey(null, name, null);
    }

    private static String normalize(final String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
