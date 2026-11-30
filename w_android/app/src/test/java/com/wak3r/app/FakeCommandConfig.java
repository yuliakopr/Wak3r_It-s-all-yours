package com.wak3r.app;

import com.wak3r.app.domain.interfaces.CommandConfig;

/**
 * Simple test fake that supplies SMS commands for testing.
 */
public class FakeCommandConfig implements CommandConfig {

    private String onCommand;
    private String offCommand;

    public FakeCommandConfig(String onCommand, String offCommand) {
        this.onCommand = onCommand;
        this.offCommand = offCommand;
    }

    @Override
    public String getOnCommand() {
        return onCommand;
    }

    @Override
    public String getOffCommand() {
        return offCommand;
    }

    // Setters for test manipulation
    public void setOnCommand(String onCommand) {
        this.onCommand = onCommand;
    }

    public void setOffCommand(String offCommand) {
        this.offCommand = offCommand;
    }
}