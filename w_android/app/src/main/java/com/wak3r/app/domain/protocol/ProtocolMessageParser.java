package com.wak3r.app.domain.protocol;

import androidx.annotation.Nullable;
import java.util.Locale;

public final class ProtocolMessageParser {

    private ProtocolMessageParser() {
        // Utility class
    }

    /**
     * Parses and validates a raw MCU SMS message.
     * * Supported formats:
     * - "[ts] <PIN>"
     * - "[<IPv6>] <PIN>"
     * - "[<IPv6>, ts] <PIN>"
     * - "[ts, <IPv6>] <PIN>"
     * - "off <PIN>"
     *
     * @param rawMessage  The received SMS text.
     * @param expectedPin The configured PIN that must match.
     * @return Parsed ProtocolResponse if valid; otherwise null.
     */
    public static @Nullable ProtocolResponse parse(
            @Nullable String rawMessage,
            @Nullable String expectedPin
    ) {
        if (rawMessage == null || expectedPin == null) {
            return null;
        }

        String message = rawMessage.trim();
        String expectedPinTrimmed = expectedPin.trim();

        if (message.isEmpty() || expectedPinTrimmed.isEmpty()) {
            return null;
        }

        // OFF acknowledgement: off <PIN>
        String[] offParts = message.split("\\s+", 2);
        if (offParts.length == 2
                && offParts[0].equalsIgnoreCase("off")
                && offParts[1].equals(expectedPinTrimmed)) {
            return new ProtocolResponse(
                    ProtocolResponse.Type.OFF_ACK,
                    expectedPinTrimmed,
                    false,
                    null,
                    rawMessage
            );
        }

        int openBracket = message.indexOf('[');
        int closeBracket = message.indexOf(']');

        // Required structure for ON responses: [connection-info] PIN
        if (openBracket != 0 || closeBracket <= openBracket) {
            return null;
        }

        String bracketContent = message.substring(openBracket + 1, closeBracket).trim();
        String pinPart = message.substring(closeBracket + 1).trim();

        // PIN must be outside the bracket and must match exactly
        if (bracketContent.isEmpty() || !pinPart.equals(expectedPinTrimmed)) {
            return null;
        }

        String[] entries = bracketContent.split(",");
        boolean hasTs = false;
        String ipv6 = null;

        for (String entry : entries) {
            String token = entry.trim();

            if (token.isEmpty()) {
                return null;
            }

            String lower = token.toLowerCase(Locale.ROOT);

            if (lower.equals("ts")) {
                hasTs = true;
                continue;
            }

            // Everything else must be the IPv6 entry
            if (token.contains(":") && ipv6 == null) {
                ipv6 = token;
                continue;
            }

            // Unknown token, duplicate IPv6, or invalid content
            return null;
        }

        // ON response requires ts and/or IPv6
        if (!hasTs && ipv6 == null) {
            return null;
        }

        return new ProtocolResponse(
                ProtocolResponse.Type.ON_RESPONSE,
                expectedPinTrimmed,
                hasTs,
                ipv6,
                rawMessage
        );
    }
}