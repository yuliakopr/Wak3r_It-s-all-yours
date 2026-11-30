package com.wak3r.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.wak3r.app.BuildConfig;
import com.wak3r.app.R;

import java.util.concurrent.Executor;

/**
 * Splash screen with biometric authentication.
 * - Shows logo on black background
 * - Triggers fingerprint prompt on screen tap
 * - Navigates to MainActivity on successful authentication
 */
public class SplashActivity extends AppCompatActivity {

    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;
    private TextView tvBiometricMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);


        // import Views
        tvBiometricMessage = findViewById(R.id.tvBiometricMessage);
        View splashContainer = findViewById(R.id.splashContainer);

        // Check if biometric authentication is available
        BiometricManager biometricManager = BiometricManager.from(this);
        int canAuthenticate = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);

        if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) {
            // No biometric available
            showMessage(getString(R.string.register_fingerprint));

            // Debug bypass: Long-press logo to skip authentication
            if (BuildConfig.DEBUG) {
                View splashLogo = findViewById(R.id.splashLogo);
                splashLogo.setOnLongClickListener(v -> {
                    navigateToMain();
                    return true;
                });
            }

            return;
        }

        // Setup biometric prompt
        setupBiometricPrompt();

        // Trigger authentication on screen tap
        splashContainer.setOnClickListener(v -> showBiometricPrompt());
    }

    /**
     * Setup biometric prompt with callbacks
     */
    private void setupBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);

        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);

                // User cancelled
                if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                    finish(); // Close app
                } else {
                    // Other errors (e.g. too many attempts)
                    showMessage(errString.toString());
                }
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                // Authentication successful - navigate to MainActivity
                navigateToMain();
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                // Fingerprint not recognized - prompt stays open for retry
                showMessage("Authentication failed");
            }
        });

        // Configure prompt dialog
        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Authenticate")
                .setSubtitle("Use your fingerprint to unlock Wak3r")
                .setNegativeButtonText("Cancel")
                .build();
    }

    /**
     * Show biometric authentication prompt
     */
    private void showBiometricPrompt() {
        if (biometricPrompt != null && promptInfo != null) {
            biometricPrompt.authenticate(promptInfo);
        }
    }

    /**
     * Navigate to MainActivity after successful authentication
     */
    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish(); // Close splash screen
    }

    /**
     * Show message on screen (for "no biometric" case)
     */
    private void showMessage(String message) {
        tvBiometricMessage.setText(message);
        tvBiometricMessage.setVisibility(View.VISIBLE);
    }
}