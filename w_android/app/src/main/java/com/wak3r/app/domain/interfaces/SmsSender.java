package com.wak3r.app.domain.interfaces;

import com.wak3r.app.domain.SmsSendException;

/**
 * Contract for sending SMS messages.
 * This allows multiple implementations (e.g., Android, Logging, etc.).
 */
public interface SmsSender {
    /**
     * Sends a text message to the given phone number.
     *
     * @param phoneNumber recipient number in international format (e.g., +43664...)
     * @param message     the message text (implementation may handle multipart if longer than 160 chars)
     * @throws SmsSendException if sending fails for any reason (no permission, network issue, etc.)
     */
    void sendText(String phoneNumber, String message) throws SmsSendException;
}
