package com.wak3r.app.data;

import com.wak3r.app.domain.interfaces.PhoneConfig;

/** Adapter to use your existing DataManager as a PhoneConfig. */
public final class DataManagerPhoneConfig implements PhoneConfig {
    private final DataManager data;

    public DataManagerPhoneConfig(DataManager data) {
        this.data = data;
    }

    @Override
    public String getPhone() {
        return data.getPhone();
    }
}
