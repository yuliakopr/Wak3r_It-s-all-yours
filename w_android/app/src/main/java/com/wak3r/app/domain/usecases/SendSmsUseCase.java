package com.wak3r.app.domain.usecases;

import com.wak3r.app.domain.SmsSendException;
import com.wak3r.app.domain.interfaces.CommandConfig;
import com.wak3r.app.domain.interfaces.PhoneConfig;
import com.wak3r.app.domain.interfaces.PinConfig;
import com.wak3r.app.domain.interfaces.SmsSender;
import com.wak3r.app.R;

/**
 * Orchestrates sending a single-part command SMS.
 * - pulls phone number from PhoneConfig
 * - validates inputs
 * - delegates to SmsSender
 */
public final class SendSmsUseCase {
    private final SmsSender sender;
    private final PhoneConfig phoneConfig;
    private final PinConfig pinConfig;
    private final CommandConfig commandConfig;

    public SendSmsUseCase(SmsSender sender, PhoneConfig phoneConfig, PinConfig pinConfig, CommandConfig commandConfig) {
        this.sender = sender;
        this.phoneConfig = phoneConfig;
        this.pinConfig = pinConfig;
        this.commandConfig = commandConfig;
    }

    /** Sends the ON command (short text on purpose to stay single-part). */
    public void turnOnPi() throws SmsSendException {
        sendCommand(commandConfig.getOnCommand());
    }

    /** Sends the OFF command. */
    public void turnOffPi() throws SmsSendException {
        sendCommand(commandConfig.getOffCommand());
    }

    /** Core flow with basic guards. */
    public void sendCommand(String message) throws SmsSendException {
        String phone = phoneConfig.getPhone();
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("Missing phone number");
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Empty message");
        }

        String pin = pinConfig.getPin();
        if (pin == null || pin.isBlank()) {
            throw new IllegalArgumentException("Missing PIN");
        }

        String fullMessage = message + " " + pin;  // "zB on abc123"
        sender.sendText(phone, fullMessage);
    }
}
