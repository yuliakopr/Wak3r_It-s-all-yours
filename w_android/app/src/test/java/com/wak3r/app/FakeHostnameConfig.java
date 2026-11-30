package com.wak3r.app;

import com.wak3r.app.domain.interfaces.HostnameConfig;

/** Simple test fake that supplies a hostname. */
public final class FakeHostnameConfig implements HostnameConfig {
    private String hostname;
    public void setHostname(String h) { this.hostname = h; }
    @Override public String getHostname() { return hostname; }
}