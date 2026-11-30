package com.wak3r.app;

import com.wak3r.app.domain.interfaces.SshUsernameConfig;

/** Simple test fake that supplies an SSH username. */
public final class FakeSshUsernameConfig implements SshUsernameConfig {
    private String username;
    public void setUsername(String u) { this.username = u; }
    @Override public String getUsername() { return username; }
}