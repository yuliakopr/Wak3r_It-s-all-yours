package com.wak3r.app;

import static org.junit.Assert.*;

import com.wak3r.app.domain.protocol.ProtocolMessageParser;
import com.wak3r.app.domain.protocol.ProtocolResponse;

import org.junit.Test;

/**
 * Unit tests for ProtocolMessageParser.
 * Verifies the strict SMS format: [connection-info] PIN
 */
public class ProtocolMessageParserTest {

    private static final String PIN = "AbC123"; // case-sensitive

    @Test
    public void parses_ts_pin_case_insensitive_keyword() {
        ProtocolResponse r = ProtocolMessageParser.parse("[TS] " + PIN, PIN);
        assertNotNull(r);
        assertEquals(ProtocolResponse.Type.ON_RESPONSE, r.getType());
        assertTrue(r.hasTailscale());
        assertNull(r.getIpv6());
    }

    @Test
    public void parses_ipv6_pin() {
        String ipv6 = "2001:db8::1";
        ProtocolResponse r = ProtocolMessageParser.parse("[" + ipv6 + "] " + PIN, PIN);
        assertNotNull(r);
        assertEquals(ProtocolResponse.Type.ON_RESPONSE, r.getType());
        assertFalse(r.hasTailscale());
        assertEquals(ipv6, r.getIpv6());
    }

    @Test
    public void parses_ipv6_and_ts_and_pin_any_order_with_commas() {
        String ipv6 = "2001:db8::1";

        ProtocolResponse r1 = ProtocolMessageParser.parse("[" + ipv6 + ", ts] " + PIN, PIN);
        assertNotNull(r1);
        assertEquals(ProtocolResponse.Type.ON_RESPONSE, r1.getType());
        assertTrue(r1.hasTailscale());
        assertEquals(ipv6, r1.getIpv6());

        ProtocolResponse r2 = ProtocolMessageParser.parse("[ts, " + ipv6 + "] " + PIN, PIN);
        assertNotNull(r2);
        assertEquals(ProtocolResponse.Type.ON_RESPONSE, r2.getType());
        assertTrue(r2.hasTailscale());
        assertEquals(ipv6, r2.getIpv6());
    }

    @Test
    public void parses_off_pin_case_insensitive_keyword() {
        ProtocolResponse r = ProtocolMessageParser.parse("oFf " + PIN, PIN);
        assertNotNull(r);
        assertEquals(ProtocolResponse.Type.OFF_ACK, r.getType());
        assertFalse(r.hasTailscale());
        assertNull(r.getIpv6());
    }

    @Test
    public void rejects_wrong_pin() {
        ProtocolResponse r = ProtocolMessageParser.parse("[ts] WRONGPIN", PIN);
        assertNull(r);
    }

    @Test
    public void rejects_missing_pin() {
        ProtocolResponse r = ProtocolMessageParser.parse("[ts]", PIN);
        assertNull(r);
    }

    @Test
    public void rejects_message_with_no_ts_no_ipv6_no_off_even_if_pin_present() {
        ProtocolResponse r = ProtocolMessageParser.parse("[hello] " + PIN, PIN);
        assertNull(r);
    }

    @Test
    public void rejects_old_format_without_brackets() {
        ProtocolResponse r = ProtocolMessageParser.parse("ts " + PIN, PIN);
        assertNull(r);
    }

    @Test
    public void rejects_off_combined_with_other_connection_info() {
        String ipv6 = "2001:db8::1";

        ProtocolResponse r1 = ProtocolMessageParser.parse("[off, ts] " + PIN, PIN);
        assertNull(r1);

        ProtocolResponse r2 = ProtocolMessageParser.parse("[off, " + ipv6 + "] " + PIN, PIN);
        assertNull(r2);
    }

    @Test
    public void rejects_empty_bracket_entry_in_middle() {
        ProtocolResponse r = ProtocolMessageParser.parse("[ts, , 2001:db8::1] " + PIN, PIN);
        assertNull(r);
    }
}