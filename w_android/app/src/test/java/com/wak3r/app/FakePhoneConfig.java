package com.wak3r.app;

import com.wak3r.app.domain.interfaces.PhoneConfig;

/** Simple test fake that supplies a phone number. */
public final class FakePhoneConfig implements PhoneConfig {
    private String phone;
    public void setPhone(String p) { this.phone = p; }
    @Override public String getPhone() { return phone; }
}
