package com.wak3r.app;

import static org.junit.Assert.*;

import org.junit.Test;

import com.wak3r.app.domain.validation.PhoneNumberNormalizer;

public class PhoneNumberNormalizerTest {

    @Test
    public void normalizes_plus_with_spaces() {
        assertEquals("+436991234567", PhoneNumberNormalizer.normalize("+43 699 123 4567"));
    }

    @Test
    public void normalizes_00_prefix_to_plus() {
        assertEquals("+436991234567", PhoneNumberNormalizer.normalize("0043 699 1234567"));
    }

    @Test
    public void rejects_missing_plus() {
        assertNull(PhoneNumberNormalizer.normalize("0699 1234567"));
    }

    @Test
    public void rejects_too_short() {
        assertNull(PhoneNumberNormalizer.normalize("+43123"));
    }
}