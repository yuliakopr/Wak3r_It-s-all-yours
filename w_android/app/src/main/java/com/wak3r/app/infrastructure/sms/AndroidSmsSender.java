package com.wak3r.app.infrastructure.sms;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.telephony.SmsManager;

import com.wak3r.app.domain.SmsSendException;
import com.wak3r.app.domain.interfaces.SmsSender;


public class AndroidSmsSender implements SmsSender {
    private final Context appContext; //Context = Android infrastructure
    private final SmsManager sms; //android system component

    public AndroidSmsSender(Context context) {
        // Store the global application context instead of the Activity
        // to prevent memory leaks when the Activity is destroyed.
        this.appContext = context.getApplicationContext();

        // Use modern API (since Android 6 / API 23): obtain SmsManager via system service.
        // Fallback to getDefault() for older devices that don't support the new method.

        SmsManager mgr = appContext.getSystemService(SmsManager.class);
        this.sms = (mgr != null) ? mgr : SmsManager.getDefault();
    }

    @Override
    public void sendText(String phoneNumber, String message) throws SmsSendException {
        try {
            // Ensure single-part SMS (avoid automatic multi-part splitting)
            if (sms.divideMessage(message).size() != 1) {
                throw new IllegalArgumentException("Message must fit into a single SMS segment");
            }

            // Create PendingIntent for send-status callback. For modern Android, the
            // intent must be explicit, targeting the component directly.
            PendingIntent piSent = PendingIntent.getBroadcast(
                    appContext,
                    0,
                    new Intent(appContext, SmsSentReceiver.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            // Send the actual SMS to sim-module
            // When sending completes, Android broadcasts the PendingIntent
            sms.sendTextMessage(phoneNumber, null, message, piSent, null);

        } catch (Exception e) {
            throw new SmsSendException("Failed to send SMS", e);
        }
    }

}
