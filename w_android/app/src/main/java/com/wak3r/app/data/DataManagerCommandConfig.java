package com.wak3r.app.data;

import android.content.Context;

import com.wak3r.app.domain.interfaces.CommandConfig;

/**
 * Provides SMS commands from AppConfig.
 */
public class DataManagerCommandConfig implements CommandConfig {

    private final Context context;

    public DataManagerCommandConfig(Context context) {
        this.context = context;
    }

    @Override
    public String getOnCommand() {
        AppConfig config = AppConfig.getInstance(context);
        return config.getCommandOn();
    }

    @Override
    public String getOffCommand() {
        AppConfig config = AppConfig.getInstance(context);
        return config.getCommandOff();
    }
}