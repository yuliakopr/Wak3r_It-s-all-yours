package com.wak3r.app;

import com.wak3r.app.domain.interfaces.SmsSender;

import java.util.ArrayList;
import java.util.List;

/** Test double: records all send attempts. */
public final class CapturingSmsSender implements SmsSender {
    public static final class Entry {
        public final String phone, text;
        Entry(String p, String t) { phone = p; text = t; }
    }
    private final List<Entry> sent = new ArrayList<>();
    @Override public void sendText(String phoneNumber, String message) { sent.add(new Entry(phoneNumber, message)); }
    public List<Entry> getSent() { return sent; }
}
