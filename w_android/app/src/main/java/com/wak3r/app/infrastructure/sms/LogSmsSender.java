package com.wak3r.app.infrastructure.sms;

import android.util.Log;

import com.wak3r.app.domain.SmsSendException;
import com.wak3r.app.domain.interfaces.SmsSender;

/**
 * Fake sender used in DEBUG builds.
 * It never sends a real SMS, only logs the attempt.
 */
public final class LogSmsSender implements SmsSender {

    private static final String TAG = "LogSmsSender";

    @Override
    public void sendText(String phoneNumber, String message) throws SmsSendException {
        // Validate parameters the same way as the real sender
        if (phoneNumber == null || phoneNumber.isBlank())
            throw new IllegalArgumentException("Missing phone number");
        if (message == null || message.isBlank())
            throw new IllegalArgumentException("Empty message");
        //if it would be longer, it would split the text in 2 sms
        if (message.length() > 160)
            throw new IllegalArgumentException("Message must fit into a single SMS segment");

        // Log instead of actually sending
        Log.d(TAG, "SMS send simulated");
    }
}
