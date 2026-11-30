package com.wak3r.app.infrastructure.sms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.util.Log;

import com.wak3r.app.data.DataManager;
import com.wak3r.app.domain.protocol.ProtocolMessageParser;
import com.wak3r.app.domain.protocol.ProtocolResponse;
import com.wak3r.app.domain.validation.PhoneNumberNormalizer;

/**
 * BroadcastReceiver that listens for incoming SMS messages
 * and validates them as MCU responses.

 * A message is considered valid if:
 * - The sender matches the configured MCU phone number (strict equality)
 * - The message matches the protocol format
 * - The PIN matches the configured PIN
 */
public class SmsResponseReceiver extends BroadcastReceiver {

    private static final String TAG = "SmsResponseReceiver";

    /**
     * Callback interface for delivering validated MCU responses.
     */
    public interface OnSmsResponseListener {

        /**
         * Called when a valid MCU response was received and parsed.
         *
         * @param response Parsed MCU response.
         */
        void onValidResponseReceived(ProtocolResponse response);
    }

    private static OnSmsResponseListener listener;

    /**
     * Registers a listener for MCU responses.
     */
    public static void setListener(OnSmsResponseListener l) {
        listener = l;
    }

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null || intent.getExtras() == null) {
            return;
        }

        Bundle bundle = intent.getExtras();
        Object[] pdus = (Object[]) bundle.get("pdus");

        if (pdus == null) {
            return;
        }

        for (Object pdu : pdus) {

            SmsMessage sms = SmsMessage.createFromPdu((byte[]) pdu);
            String sender = sms.getOriginatingAddress();
            String messageBody = sms.getMessageBody();

            ProtocolResponse parsed = parseIfValid(context, sender, messageBody);

            if (parsed != null) {

                Log.i(TAG, "Valid MCU response received");

                if (listener != null) {
                    listener.onValidResponseReceived(parsed);
                }

                break;
            }
        }
    }

    /**
     * Validates sender and PIN, then parses the message using the protocol parser.
     *
     * @param context Application context.
     * @param sender  SMS sender number.
     * @param message SMS body.
     * @return Parsed ProtocolResponse if valid; otherwise null.
     */
    private ProtocolResponse parseIfValid(Context context, String sender, String message) {

        if (sender == null || message == null) {
            return null;
        }

        DataManager dataManager = new DataManager(context);

        String expectedSender = dataManager.getPhone();
        String expectedPin = dataManager.getPin();

        if (expectedSender == null || expectedSender.isBlank()) {
            return null;
        }

        if (expectedPin == null || expectedPin.isBlank()) {
            return null;
        }

        if (!senderMatches(sender, expectedSender)) {
            return null;
        }

        return ProtocolMessageParser.parse(message, expectedPin);
    }

    /**
     * Strict comparison of sender number and configured number.
     */
    private boolean senderMatches(String sender, String expectedSender) {
        String senderNorm = PhoneNumberNormalizer.normalize(sender);
        String expectedNorm = PhoneNumberNormalizer.normalize(expectedSender);

        if (senderNorm == null || expectedNorm == null) {
            return false;
        }

        return senderNorm.equals(expectedNorm);
    }
}