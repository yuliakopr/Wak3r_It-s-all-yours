package com.wak3r.app.data;

import com.wak3r.app.domain.interfaces.PinConfig;

/**
 * PinConfig implementation that reads from DataManager.
 */
public final class DataManagerPinConfig implements PinConfig {
    private final DataManager dataManager;

    public DataManagerPinConfig(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    @Override
    public String getPin() {
        return dataManager.getPin();
    }
}