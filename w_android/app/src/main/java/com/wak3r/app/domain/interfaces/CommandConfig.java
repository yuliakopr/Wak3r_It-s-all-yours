package com.wak3r.app.domain.interfaces;

/**
 * Provides SMS commands for controlling the MCU/Pi.
 */
public interface CommandConfig {
    /**
     * Get the ON command to send via SMS.
     */
    String getOnCommand();

    /**
     * Get the OFF command to send via SMS.
     */
    String getOffCommand();
}