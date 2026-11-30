package com.wak3r.app.data;

import com.wak3r.app.domain.interfaces.HostnameConfig;

/**
 * HostnameConfig implementation that reads from DataManager.
 */
public final class DataManagerHostnameConfig implements HostnameConfig {
    private final DataManager dataManager;

    public DataManagerHostnameConfig(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    @Override
    public String getHostname() {
        return dataManager.getHostname();
    }
}