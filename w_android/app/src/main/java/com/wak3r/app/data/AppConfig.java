package com.wak3r.app.data;

import android.content.Context;
import android.util.Log;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Loads and provides access to application configuration from config.properties.
 * Uses Singleton pattern - properties are loaded once on first access.
 */
public class AppConfig {
    private static final String TAG = "AppConfig";
    private static final String CONFIG_FILE = "config.properties";

    private static AppConfig instance;
    private final Properties properties;

    /**
     * Private constructor - loads properties from assets.
     */
    private AppConfig(Context context) {
        properties = new Properties();
        try {
            InputStream stream = context.getAssets().open(CONFIG_FILE);
            properties.load(stream);
            stream.close();
            Log.i(TAG, "Configuration loaded successfully");
        } catch (IOException e) {
            Log.e(TAG, "Failed to load config.properties", e);
        }
    }

    /**
     * Get singleton instance.
     */
    public static synchronized AppConfig getInstance(Context context) {
        if (instance == null) {
            instance = new AppConfig(context.getApplicationContext());
        }
        return instance;
    }

    // --- SMS Response Configuration ---

    /**
     * Get expected SMS response message (e.g., "on").
     */
    public String getExpectedMessage() {
        return properties.getProperty("sms.response.expected_message", "on");
    }

    /**
     * Get SMS response timeout in seconds.
     */
    public int getTimeoutSeconds() {
        String value = properties.getProperty("sms.response.timeout_seconds", "60");
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            Log.w(TAG, "Invalid timeout value, using default 60");
            return 60;
        }
    }

    /**
     * Get wait time in seconds before launching Tailscale after SMS received.
     */
    public int getSuccessWaitSeconds() {
        String value = properties.getProperty("sms.response.success_wait_seconds", "3");
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            Log.w(TAG, "Invalid success wait value, using default 3");
            return 3;
        }
    }

    /**
     * Get wait time in seconds after Tailscale launch before starting SSH.
     */
    public int getTailscaleToSshWaitSeconds() {
        String value = properties.getProperty("tailscale.to_ssh_wait_seconds", "5");
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            Log.w(TAG, "Invalid Tailscale-to-SSH wait value, using default 5");
            return 5;
        }
    }


    // --- SMS Command Configuration ---
    /**
     * Get ON command to send via SMS.
     */
    public String getCommandOn() {
        return properties.getProperty("sms.command.on", "on");
    }

    /**
     * Get OFF command to send via SMS.
     */
    public String getCommandOff() {
        return properties.getProperty("sms.command.off", "off");
    }



}