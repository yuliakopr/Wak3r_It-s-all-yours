package com.wak3r.app.domain.protocol;

import androidx.annotation.Nullable;

/**
 * Represents a parsed MCU SMS response.
 * Contains only validated and relevant data extracted from the raw message.
 * Immutable data object.
 */
public final class ProtocolResponse {

    /** Type of protocol message. */
    public enum Type {
        ON_RESPONSE,   // e.g. "ts 1234", "2001:db8::1 1234"
        OFF_ACK        // e.g. "off1234" or "off 1234"
    }

    private final Type type;
    private final String pin;
    private final boolean hasTailscale;
    private final @Nullable String ipv6;
    private final String rawMessage;

    /**
     * Creates a parsed MCU response.
     */
    public ProtocolResponse(
            Type type,
            String pin,
            boolean hasTailscale,
            @Nullable String ipv6,
            String rawMessage
    ) {
        this.type = type;
        this.pin = pin;
        this.hasTailscale = hasTailscale;
        this.ipv6 = ipv6;
        this.rawMessage = rawMessage;
    }

    /** Returns message type (ON or OFF). */
    public Type getType() {
        return type;
    }

    /** Returns validated PIN. */
    public String getPin() {
        return pin;
    }

    /** True if "ts" was present. */
    public boolean hasTailscale() {
        return hasTailscale;
    }

    /** True if an IPv6 address was provided. */
    public boolean hasIpv6() {
        return ipv6 != null && !ipv6.isBlank();
    }

    /** Returns IPv6 address or null. */
    public @Nullable String getIpv6() {
        return ipv6;
    }

    /** Returns original SMS text. */
    public String getRawMessage() {
        return rawMessage;
    }
}