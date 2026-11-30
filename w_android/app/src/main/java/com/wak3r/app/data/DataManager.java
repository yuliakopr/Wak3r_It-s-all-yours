package com.wak3r.app.data;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Utility class for data management.
 */
public class DataManager {
    private static final String PREFS = "secure_settings";
    private static final String K_USER = "username";
    private static final String K_PORT = "port";
    private static final String K_PHONE = "phone";
    private static final String K_HOSTNAME = "hostname";
    private static final String K_PIN = "pin";


    private final SharedPreferences prefs;

    public DataManager(Context ctx) {
        try {
            // secure master key from Android Keystore
            MasterKey masterKey = new MasterKey.Builder(ctx)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM) //encryption scheme
                    .build();

            // encrypted SharedPreferences
            this.prefs = EncryptedSharedPreferences.create(
                    ctx,
                    PREFS,  // secure_settings
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV, //siv encryption for keys
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM //gcm encryption for values
            );

        } catch (GeneralSecurityException | IOException e) {
            throw new RuntimeException("Failed to initialize encrypted preferences", e); //throws exception in case of no keystore, device too old, etc.
        }
    }

    // set, saves data to phone
    public void setUsername(String v) { prefs.edit().putString(K_USER, v).apply(); }
    public void setPort(int v)        { prefs.edit().putInt(K_PORT, v).apply(); }
    public void setPhone(String v)    { prefs.edit().putString(K_PHONE, v).apply(); }
    public void setHostname(String v) { prefs.edit().putString(K_HOSTNAME, v).apply(); }
    public void setPin(String v)      { prefs.edit().putString(K_PIN, v).apply(); }

    // get, loads data from phone
    public String getUsername() { return prefs.getString(K_USER, ""); }
    public int getPort()        { return prefs.getInt(K_PORT, 0); }
    public String getPhone()    { return prefs.getString(K_PHONE, ""); }
    public String getHostname() { return prefs.getString(K_HOSTNAME, ""); }
    public String getPin()      { return prefs.getString(K_PIN, ""); }


    // remove, clears input data from phone storage
    public void clearUsername() { prefs.edit().remove(K_USER).apply(); }
    public void clearPort()     { prefs.edit().remove(K_PORT).apply(); }
    public void clearPhone()    { prefs.edit().remove(K_PHONE).apply(); }
    public void clearHostname() { prefs.edit().remove(K_HOSTNAME).apply(); }
    public void clearPin()      { prefs.edit().remove(K_PIN).apply(); }

}
