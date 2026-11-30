package com.wak3r.app.data;

import com.wak3r.app.domain.interfaces.SshPortConfig;

/**
 * SshPortConfig implementation that reads from DataManager.
 */
public final class DataManagerSshPortConfig implements SshPortConfig {
    private final DataManager dataManager;

    public DataManagerSshPortConfig(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    @Override
    public int getPort() {
        return dataManager.getPort();
    }

    @Override
    public void setPort(int port) {
        dataManager.setPort(port);
    }
}