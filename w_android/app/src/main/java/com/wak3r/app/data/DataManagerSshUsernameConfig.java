package com.wak3r.app.data;

import com.wak3r.app.domain.interfaces.SshUsernameConfig;

/**
 * SshUsernameConfig implementation that reads from DataManager.
 */
public final class DataManagerSshUsernameConfig implements SshUsernameConfig {
    private final DataManager dataManager;

    public DataManagerSshUsernameConfig(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    @Override
    public String getUsername() {
        return dataManager.getUsername();
    }
}