package com.wak3r.app.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.wak3r.app.data.DataManager;
import com.wak3r.app.R;
import com.wak3r.app.domain.validation.PhoneNumberNormalizer;

import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends AppCompatActivity {


    public static final String EXTRA_RESET_MAIN_STATE = "RESET_MAIN_STATE";
    private TextView tvStatusMessage;
    private EditText etUsername;
    private EditText etPort;
    private EditText etPhone;
    private EditText etHostname;
    private EditText etPin;
    private int defaultColor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        defaultColor = ContextCompat.getColor(this, R.color.alt_white);

        DataManager dm = new DataManager(this); //magic


        //imports views --> "parts" of screen
        etPort = findViewById(R.id.etPort);
        etUsername = findViewById(R.id.etUsername);
        etPhone = findViewById(R.id.etPhone);
        etHostname = findViewById(R.id.etHostname);
        etPin = findViewById(R.id.etPin);

        Button btnSave = findViewById(R.id.btnSave);
        Button btnResetMainState = findViewById(R.id.btnResetMainState);
        Button btnResetUsername = findViewById(R.id.btnResetUsername);
        Button btnResetPort = findViewById(R.id.btnResetPort);
        Button btnResetPhone = findViewById(R.id.btnResetPhone);
        Button btnResetHostname = findViewById(R.id.btnResetHostname);
        Button btnResetPin = findViewById(R.id.btnResetPin);

        //status message
        tvStatusMessage = findViewById(R.id.tvStatusMessage);

        //Logo-Handler
        ImageView logo = findViewById(R.id.logo);
        logo.setOnClickListener(v -> finish());

        // load saved data from phone
        etUsername.setText(dm.getUsername());

        String storedPhone = dm.getPhone();
        String normalizedStoredPhone = PhoneNumberNormalizer.normalize(storedPhone);
        etPhone.setText(normalizedStoredPhone != null ? normalizedStoredPhone : storedPhone);

        etHostname.setText(dm.getHostname());
        etPin.setText(dm.getPin());
        int savedPort = dm.getPort();
        if (savedPort > 0) {
            etPort.setText(String.valueOf(savedPort));
        }

        //button handler
        // save all current values at once
        btnSave.setOnClickListener(v -> {

            if (etUsername.getText().toString().trim().isEmpty()) {
                showMessage("Username missing", R.color.error);
                return;
            }

            String portText = etPort.getText().toString().trim();

            if (portText.isEmpty()) {
                showMessage("SSH Port missing", R.color.error);
                return;
            }

            try {
                int port = Integer.parseInt(portText);

                if (port <= 0 || port > 65535) {
                    etPort.setTextColor(ContextCompat.getColor(this, R.color.error));
                    showMessage("Invalid SSH Port number", R.color.error);
                    return;
                }

            } catch (NumberFormatException e) {
                etPort.setTextColor(ContextCompat.getColor(this, R.color.error));
                showMessage("Invalid SSH Port number", R.color.error);
                return;
            }

            String rawPhone = etPhone.getText().toString().trim();
            String normalizedPhone = PhoneNumberNormalizer.normalize(rawPhone);

            if (rawPhone.isEmpty()) {
                showMessage("Phone number missing", R.color.error);
                return;
            }

            if (normalizedPhone == null) {
                etPhone.setTextColor(ContextCompat.getColor(this, R.color.error));
                showMessage("Invalid phone format (+43699123...)", R.color.error);
                return;
            }

            if (etHostname.getText().toString().trim().isEmpty()) {
                showMessage("Hostname missing", R.color.error);
                return;
            }

            if (etPin.getText().toString().trim().isEmpty()) {
                showMessage("PIN missing", R.color.error);
                return;
            }

            // Always save (even if there are validation errors)

            // Save text fields (store trimmed; clear if empty, except phoneNo)
            String username = etUsername.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String hostname = etHostname.getText().toString().trim();
            String pin = etPin.getText().toString().trim();

            if (username.isEmpty()) dm.clearUsername();
            else dm.setUsername(username);

            // Phone: only save if valid; if invalid -> keep stored value unchanged; do not clear
            String rawPhoneToStore = etPhone.getText().toString().trim();
            String normalizedPhoneToStore = PhoneNumberNormalizer.normalize(rawPhoneToStore);

            if (rawPhoneToStore.isEmpty()) {
                dm.clearPhone();
            } else if (normalizedPhoneToStore != null) {
                dm.setPhone(normalizedPhoneToStore);
                etPhone.setText(normalizedPhoneToStore); // show canonical form
            } else {
                // invalid: do not store, do not clear (keep previous stored value)
            }

            if (hostname.isEmpty()) dm.clearHostname();
            else dm.setHostname(hostname);
            if (pin.isEmpty()) dm.clearPin();
            else dm.setPin(pin);

            // Save port only if valid; otherwise clear.
            // We reuse the same validation logic result by re-checking here.
            boolean portValid = true;
            int portValue = -1;

            if (portText.isEmpty()) {
                portValid = false;
            } else {
                try {
                    portValue = Integer.parseInt(portText);
                    if (portValue <= 0 || portValue > 65535) {
                        portValid = false;
                    }
                } catch (NumberFormatException e) {
                    portValid = false;
                }
            }

            if (portValid) {
                dm.setPort(portValue);
            } else {
                dm.clearPort();
            }

            // No errors -> confirm + leave screen
            resetFieldColors(); //reset colors to default
            showMessage("Settings saved", R.color.wak3r_green);

            // redirect to main after 1 sec
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                finish();
            }, 1000);

        });

        btnResetMainState.setOnClickListener(v -> {
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                getIntent().putExtra(EXTRA_RESET_MAIN_STATE, true);
                setResult(RESULT_OK, getIntent());
                finish();
            }, 1000);
        });

        // per-field reset / delete individually / reset color
        btnResetUsername.setOnClickListener(v -> {
            etUsername.setText("");
            etUsername.setTextColor(defaultColor);
            dm.clearUsername();
        });

        btnResetPort.setOnClickListener(v -> {
            etPort.setText("");
            etPort.setTextColor(defaultColor);
            dm.clearPort();
        });

        btnResetPhone.setOnClickListener(v -> {
            etPhone.setText("");
            etPhone.setTextColor(defaultColor);
            dm.clearPhone();
        });

        btnResetHostname.setOnClickListener(v -> {
            etHostname.setText("");
            etHostname.setTextColor(defaultColor);
            dm.clearHostname();
        });

        btnResetPin.setOnClickListener(v -> {
            etPin.setText("");
            etPin.setTextColor(defaultColor);
            dm.clearPin();
        });
    }


    /**
     * Display status message below save button
     *
     * @param message    Text to display
     * @param colorResId Color resource (R.color.error or R.color.wak3r_green)
     */
    private void showMessage(String message, int colorResId) {
        tvStatusMessage.setText(message);
        tvStatusMessage.setTextColor(ContextCompat.getColor(this, colorResId));
        tvStatusMessage.setVisibility(View.VISIBLE);
    }

    /**
     * Reset all input field colors to default
     */
    private void resetFieldColors() {
        etUsername.setTextColor(defaultColor);
        etPort.setTextColor(defaultColor);
        etPhone.setTextColor(defaultColor);
        etHostname.setTextColor(defaultColor);
        etPin.setTextColor(defaultColor);
    }

}