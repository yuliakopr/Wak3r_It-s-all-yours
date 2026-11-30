package com.wak3r.app;

import com.wak3r.app.domain.interfaces.PinConfig;

/** Simple test fake that supplies a PIN. */
public final class FakePinConfig implements PinConfig {
    private String pin;
    public void setPin(String p) { this.pin = p; }
    @Override public String getPin() { return pin; }
}