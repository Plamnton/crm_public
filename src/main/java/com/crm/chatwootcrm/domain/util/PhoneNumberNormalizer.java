package com.crm.chatwootcrm.domain.util;

public final class PhoneNumberNormalizer {

    private PhoneNumberNormalizer() {
    }

    public static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.regionMatches(true, 0, "whatsapp:", 0, "whatsapp:".length())) {
            normalized = normalized.substring("whatsapp:".length());
        }
        normalized = normalized.replaceAll("[^\\d+]", "");
        if (normalized.isBlank()) {
            return null;
        }
        if (!normalized.startsWith("+")) {
            normalized = "+" + normalized;
        }
        return normalized;
    }
}
