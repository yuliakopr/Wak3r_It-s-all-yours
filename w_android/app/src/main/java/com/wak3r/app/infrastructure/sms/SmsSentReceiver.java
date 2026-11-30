package com.wak3r.app.infrastructure.sms;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.telephony.SmsManager;
import android.util.Log;

public class SmsSentReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        int code = getResultCode();
        switch (code) {
            case Activity.RESULT_OK:
                Log.i("SmsSentReceiver", "SMS send: OK");
                break;
            case SmsManager.RESULT_ERROR_GENERIC_FAILURE:
                Log.w("SmsSentReceiver", "SMS send: GENERIC FAILURE");
                break;
            case SmsManager.RESULT_ERROR_NO_SERVICE:
                Log.w("SmsSentReceiver", "SMS send: NO SERVICE");
                break;
            case SmsManager.RESULT_ERROR_NULL_PDU:
                Log.w("SmsSentReceiver", "SMS send: NULL PDU");
                break;
            case SmsManager.RESULT_ERROR_RADIO_OFF:
                Log.w("SmsSentReceiver", "SMS send: RADIO OFF");
                break;
            default:
                Log.w("SmsSentReceiver", "SMS send: UNKNOWN result code = " + code);
        }
    }
}
