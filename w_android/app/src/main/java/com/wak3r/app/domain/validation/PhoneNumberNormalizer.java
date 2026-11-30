package com.wak3r.app.domain.validation;

import androidx.annotation.Nullable;

/**
 * Normalizes phone numbers to a strict international format.
 * Output: +<digits> (digits only), E.164-like.
 * Examples:
 * - "+43 699 1234567" -> "+436991234567"
 * - "0043 699 1234567" -> "+436991234567"
 * Invalid:
 * - "0699 1234567" (missing '+')
 */
public final class PhoneNumberNormalizer {

    private PhoneNumberNormalizer() { }

    /**
     * @param raw user/system input
     * @return normalized "+<digits>" or null if invalid/empty
     */
    public static @Nullable String normalize(@Nullable String raw) {
        if (raw == null) return null;

        String s = raw.trim();
        if (s.isEmpty()) return null;

        // "00" prefix -> "+"
        if (s.startsWith("00")) {
            s = "+" + s.substring(2);
        }

        // Require explicit international format
        if (!s.startsWith("+")) {
            return null;
        }

        // Keep digits only after '+'
        String digits = s.substring(1).replaceAll("[^0-9]", "");
        String normalized = "+" + digits;

        // Basic E.164-like validation: +[1-9] then 7..14 more digits (total 8..15 digits)
        if (!normalized.matches("^\\+[1-9]\\d{7,14}$")) {
            return null;
        }

        return normalized;
    }
}