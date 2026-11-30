package com.wak3r.app.ui;

import android.Manifest;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ToggleButton;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wak3r.app.BuildConfig;
import com.wak3r.app.R;
import com.wak3r.app.data.AppConfig;
import com.wak3r.app.data.DataManager;
import com.wak3r.app.data.DataManagerCommandConfig;
import com.wak3r.app.data.DataManagerHostnameConfig;
import com.wak3r.app.data.DataManagerPhoneConfig;
import com.wak3r.app.data.DataManagerPinConfig;
import com.wak3r.app.data.DataManagerSshPortConfig;
import com.wak3r.app.data.DataManagerSshUsernameConfig;
import com.wak3r.app.domain.SmsSendException;
import com.wak3r.app.domain.interfaces.CommandConfig;
import com.wak3r.app.domain.interfaces.PhoneConfig;
import com.wak3r.app.domain.interfaces.PinConfig;
import com.wak3r.app.domain.interfaces.SmsSender;
import com.wak3r.app.domain.protocol.ProtocolResponse;
import com.wak3r.app.domain.usecases.SendSmsUseCase;
import com.wak3r.app.domain.usecases.WakeUpPiUseCase;
import com.wak3r.app.infrastructure.service.SshService;
import com.wak3r.app.infrastructure.service.TailscaleService;
import com.wak3r.app.infrastructure.sms.SmsResponseReceiver;
import com.wak3r.app.infrastructure.sms.SmsSenderFactory;

/**
 * Main screen:
 * - Wires business logic via SendSmsUseCase (factory + adapter)
 * - Requests SEND_SMS at runtime
 * - Registers a BroadcastReceiver for MCU SMS responses
 * - Provides a debug-only hook to inject a test phone number via Intent extra
 * - Opens SettingsActivity from the settings icon
 * - Controls the main power button via explicit UI states
 */
public class MainActivity extends AppCompatActivity {

    /** Intent extra used by instrumented tests to inject a phone number (debug only). */
    public static final String EXTRA_TEST_PHONE = "TEST_PHONE";

    // --- Business wiring ---
    private SendSmsUseCase sendSmsUseCase;

    /**
     * Services used for launching external connection apps.
     */
    private TailscaleService tailscaleService;
    private SshService sshService;

    // builds together everything
    private WakeUpPiUseCase wakeUpPiUseCase;

    // --- Receiver / permission wiring ---
    private ActivityResultLauncher<String[]> smsPermLauncher;
    private ActivityResultLauncher<Intent> settingsLauncher;

    // --- SMS timeout handling ---
    private Handler smsTimeoutHandler;
    private Runnable smsTimeoutRunnable;

    // --- SMS from Pi ---
    private SmsResponseReceiver smsResponseReceiver;

    /**
     * Commands that can be sent to the MCU.
     */
    private enum Command {
        ON,
        OFF
    }

    /**
     * UI states of the main power button.
     */
    private enum UiState {
        SETTINGS_REQUIRED,
        READY_OFF,
        TURNING_ON,
        ON,
        TURNING_OFF
    }

    @Nullable
    private Command pendingCommand;

    /**
     * Current UI state of the main power button.
     */
    private UiState currentUiState;

    /**
     * Prevents duplicate SMS sends while a request is in progress.
     */
    private boolean smsRequestInProgress = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);


        // ---- Build business layer: SmsSender via factory, phone via adapter or injected test value
        SmsSender sender = SmsSenderFactory.create(this);

        // Create DataManager once for reuse
        DataManager dm = new DataManager(this);

        // Read optional test phone (only honored in debug)
        final String testPhone;
        if (BuildConfig.DEBUG) {
            Intent i = getIntent();
            if (i != null) {
                testPhone = i.getStringExtra(EXTRA_TEST_PHONE);
            } else {
                testPhone = null;
            }
        } else {
            testPhone = null;
        }

        // Build SMS use case with configs
        PhoneConfig phoneConfig = (testPhone != null && !testPhone.isBlank())
                ? () -> testPhone
                : new DataManagerPhoneConfig(dm);

        PinConfig pinConfig = new DataManagerPinConfig(dm);
        CommandConfig commandConfig = new DataManagerCommandConfig(this);

        sendSmsUseCase = new SendSmsUseCase(sender, phoneConfig, pinConfig, commandConfig);

        // Build wake-up orchestration: SMS + Tailscale + SSH
        tailscaleService = new TailscaleService(this);
        sshService = new SshService(
                this,
                new DataManagerSshUsernameConfig(dm),
                new DataManagerHostnameConfig(dm),
                new DataManagerSshPortConfig(dm)
        );

        wakeUpPiUseCase = new WakeUpPiUseCase(sendSmsUseCase);

        // ---- Runtime permission launcher for all SMS permissions (send + receive + read)
        smsPermLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    boolean sendGranted = Boolean.TRUE.equals(result.get(Manifest.permission.SEND_SMS));

                    if (sendGranted && pendingCommand != null) {
                        Log.i("MainActivity", "SMS permissions granted");
                        Command cmd = pendingCommand;
                        pendingCommand = null;
                        sendCommandNow(cmd);
                    } else if (!sendGranted) {
                        Log.w("MainActivity", "SMS permission denied");

                        smsRequestInProgress = false;

                        // Restore a stable UI state if sending could not continue.
                        if (currentUiState == UiState.TURNING_ON) {
                            applyUiState(UiState.READY_OFF);
                        } else if (currentUiState == UiState.TURNING_OFF) {
                            applyUiState(UiState.ON);
                        }

                        Toast.makeText(this, "SMS permission denied", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        settingsLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                        return;
                    }

                    boolean resetRequested = result.getData().getBooleanExtra(
                            SettingsActivity.EXTRA_RESET_MAIN_STATE,
                            false
                    );

                    if (resetRequested) {
                        if (areSettingsComplete()) {
                            applyUiState(UiState.READY_OFF);
                        } else {
                            applyUiState(UiState.SETTINGS_REQUIRED);
                        }
                    }
                }
        );

        // Initialize SMS timeout handler
        smsTimeoutHandler = new Handler(Looper.getMainLooper());

        // ---- SMS response receiver from Pi
        smsResponseReceiver = new SmsResponseReceiver();
        IntentFilter filter = new IntentFilter("android.provider.Telephony.SMS_RECEIVED");
        ContextCompat.registerReceiver(this, smsResponseReceiver, filter, ContextCompat.RECEIVER_EXPORTED);

        // Set callback for SMS response
        SmsResponseReceiver.setListener((ProtocolResponse response) -> {
            Log.i("MainActivity", "Valid SMS response received - callback triggered");
            onSmsResponseReceived(response);
        });

        // ---- UI wiring
        ToggleButton togglePower = findViewById(R.id.togglePower);
        ImageView btnSettings = findViewById(R.id.btnSettings);

        Log.i("MainActivity", "ToggleButton found: " + (togglePower != null));
        if (togglePower != null) {
            togglePower.setOnClickListener(v -> {
                if (currentUiState == null) {
                    return;
                }

                // Re-check settings before every action.
                if (!areSettingsComplete()) {
                    applyUiState(UiState.SETTINGS_REQUIRED);
                    Toast.makeText(this, "Please complete settings first", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Only allow actions in the two interactive stable states.
                if (currentUiState == UiState.READY_OFF) {
                    applyUiState(UiState.TURNING_ON);
                    requestAndSend(Command.ON);
                } else if (currentUiState == UiState.ON) {
                    applyUiState(UiState.TURNING_OFF);
                    requestAndSend(Command.OFF);
                }
            });
        }

        // Apply the correct initial UI state.
        if (areSettingsComplete()) {
            applyUiState(UiState.READY_OFF);
        } else {
            applyUiState(UiState.SETTINGS_REQUIRED);
        }

        // Settings-Button handler
        btnSettings.setOnClickListener(v ->
                settingsLauncher.launch(new Intent(MainActivity.this, SettingsActivity.class))
        );

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

    }

    @Override
    protected void onResume() {
        super.onResume();

        // Re-check settings when returning from SettingsActivity.
        boolean settingsComplete = areSettingsComplete();

        if (!settingsComplete) {
            applyUiState(UiState.SETTINGS_REQUIRED);
            return;
        }

        // If settings are complete, restore the previous stable/in-progress state.
        if (currentUiState == null || currentUiState == UiState.SETTINGS_REQUIRED) {
            applyUiState(UiState.READY_OFF);
        } else {
            applyUiState(currentUiState);
        }
    }

    // --- Permission / sending helpers ---

    /** Ask for all SMS permissions if needed, otherwise send immediately. */
    private void requestAndSend(Command command) {

        // Additional safety guard against duplicate send attempts.
        if (smsRequestInProgress) {
            Log.w("MainActivity", "Duplicate SMS send prevented");
            return;
        }

        smsRequestInProgress = true;

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED) {
            sendCommandNow(command);
        } else {
            pendingCommand = command;
            smsPermLauncher.launch(new String[]{
                    Manifest.permission.SEND_SMS,
                    Manifest.permission.RECEIVE_SMS,
                    Manifest.permission.READ_SMS
            });
        }
    }


    /** Delegate to the use case and show a short toast. */
    private void sendCommandNow(Command command) {
        try {
            if (command == Command.ON) {
                wakeUpPiUseCase.execute(); // turnOnPi() --> wakeUpPiUseCase.execute();
                startSmsTimeout();
            } else if (command == Command.OFF) {
                sendSmsUseCase.turnOffPi();
                startSmsTimeout();
            } else {
                throw new IllegalStateException("Unknown command: " + command);
            }
        } catch (SmsSendException e) {
            Log.e("MainActivity", "Failed to send SMS", e);

            smsRequestInProgress = false;

            // Restore the correct stable state if sending failed.
            if (command == Command.ON) {
                applyUiState(UiState.READY_OFF);
            } else if (command == Command.OFF) {
                applyUiState(UiState.ON);
            }

            Toast.makeText(this, "Failed to send SMS", Toast.LENGTH_SHORT).show();
        } catch (IllegalArgumentException e) {
            Log.w("MainActivity", "Invalid SMS input: " + e.getMessage());

            smsRequestInProgress = false;

            // Restore the correct stable state if input was invalid.
            if (command == Command.ON) {
                applyUiState(UiState.READY_OFF);
            } else if (command == Command.OFF) {
                applyUiState(UiState.ON);
            }

            Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /** Check if all required settings are filled. */
    private boolean areSettingsComplete() {
        DataManager dm = new DataManager(this);
        String username = dm.getUsername();
        String hostname = dm.getHostname();
        int port = dm.getPort();
        String phone = dm.getPhone();
        String pin = dm.getPin();

        return username != null && !username.trim().isEmpty()
                && hostname != null && !hostname.trim().isEmpty()
                && port > 0 && port <= 65535
                && phone != null && !phone.trim().isEmpty()
                && pin != null && !pin.trim().isEmpty();
    }

    /**
     * Apply one of the defined UI states to the main power button.
     * Central place for button text, subtitle, color and enabled state.
     *
     * @param state target state to show on screen
     */
    private void applyUiState(UiState state) {
        currentUiState = state;

        ToggleButton togglePower = findViewById(R.id.togglePower);
        TextView subtitle = findViewById(R.id.subtitle);

        if (togglePower == null || subtitle == null) {
            return;
        }

        int backgroundColor;
        boolean enabled;
        String buttonText;
        int subtitleResId;

        switch (state) {
            case SETTINGS_REQUIRED:
                backgroundColor = ContextCompat.getColor(this, R.color.disabled_gray);
                enabled = false;
                buttonText = getString(R.string.power_off);
                subtitleResId = R.string.enter_settings_to_connect;
                break;

            case READY_OFF:
                backgroundColor = ContextCompat.getColor(this, R.color.power_off);
                enabled = true;
                buttonText = getString(R.string.power_off);
                subtitleResId = R.string.click_to_connect;
                break;

            case TURNING_ON:
                backgroundColor = ContextCompat.getColor(this, R.color.disabled_gray);
                enabled = false;
                buttonText = getString(R.string.turning_on);
                subtitleResId = R.string.waiting_for_response;
                break;

            case ON:
                backgroundColor = ContextCompat.getColor(this, R.color.power_on);
                enabled = true;
                buttonText = getString(R.string.power_on);
                subtitleResId = R.string.click_to_disconnect;
                break;

            case TURNING_OFF:
                backgroundColor = ContextCompat.getColor(this, R.color.disabled_gray);
                enabled = false;
                buttonText = getString(R.string.turning_off);
                subtitleResId = R.string.waiting_for_response;
                break;

            default:
                throw new IllegalStateException("Unknown UI state: " + state);
        }

        // Keep ToggleButton visual state in sync without re-triggering callbacks.
        togglePower.setChecked(state == UiState.ON);

        togglePower.setEnabled(enabled);
        togglePower.setBackgroundTintList(ColorStateList.valueOf(backgroundColor));

        // Force the same centered text for all internal ToggleButton states.
        togglePower.setText(buttonText);
        togglePower.setTextOn(buttonText);
        togglePower.setTextOff(buttonText);

        subtitle.setText(subtitleResId);
    }

    /**
     * Start SMS response timeout.
     * Call this immediately after sending SMS.
     */
    private void startSmsTimeout() {
        // Cancel any existing timeout first
        cancelSmsTimeout();

        // Get timeout from config
        AppConfig config = AppConfig.getInstance(this);
        int timeoutSeconds = config.getTimeoutSeconds();

        // Create runnable
        smsTimeoutRunnable = this::onSmsTimeout;

        // Schedule timeout
        smsTimeoutHandler.postDelayed(smsTimeoutRunnable, timeoutSeconds * 1000L);
        Log.i("MainActivity", "SMS timeout started: " + timeoutSeconds + " seconds");
    }

    /**
     * Cancel SMS response timeout.
     * Call this when valid SMS response is received.
     */
    private void cancelSmsTimeout() {
        if (smsTimeoutRunnable != null) {
            smsTimeoutHandler.removeCallbacks(smsTimeoutRunnable);
            Log.i("MainActivity", "SMS timeout cancelled");
        }
    }

    /**
     * Called when SMS response timeout occurs (no response within time limit).
     */
    private void onSmsTimeout() {
        Log.w("MainActivity", "SMS timeout - no response received");

        smsRequestInProgress = false;

        Toast.makeText(this, R.string.timeout_no_response, Toast.LENGTH_SHORT).show();

        // Restore the last stable state depending on which command timed out.
        if (currentUiState == UiState.TURNING_ON) {
            applyUiState(UiState.READY_OFF);
        } else if (currentUiState == UiState.TURNING_OFF) {
            applyUiState(UiState.ON);
        }
    }

    /**
     * Handles a validated MCU response received via SMS.
     *
     * @param response Parsed protocol response.
     */
    private void onSmsResponseReceived(ProtocolResponse response) {
        cancelSmsTimeout();

        smsRequestInProgress = false;

        if (response == null) {
            Log.w("MainActivity", "Received null protocol response");
            return;
        }

        if (response.getType() == ProtocolResponse.Type.OFF_ACK) {
            Log.i("MainActivity", "OFF acknowledgement received");
            applyUiState(areSettingsComplete() ? UiState.READY_OFF : UiState.SETTINGS_REQUIRED);
            return;
        }

        if (response.getType() == ProtocolResponse.Type.ON_RESPONSE) {
            Log.i("MainActivity", "ON response received");

            applyUiState(UiState.ON);

            showChannelSelectionDialog(response);

            return;
        }

        Log.w("MainActivity", "Unhandled protocol response type: " + response.getType());
    }

    /**
     * Shows the channel selection popup after a successful ON response.
     *
     * @param response Parsed MCU response containing available channels.
     */
    private void showChannelSelectionDialog(ProtocolResponse response) {

        ChannelSelectionDialogFragment dialog =
                new ChannelSelectionDialogFragment(
                        response.hasTailscale(),
                        response.hasIpv6(),
                        new ChannelSelectionDialogFragment.Listener() {
                            @Override
                            public void onTailscaleSelected() {
                                launchViaTailscale();
                            }

                            @Override
                            public void onIpv6Selected() {
                                launchViaIpv6(response.getIpv6());
                            }
                        }
                );

        dialog.show(getSupportFragmentManager(), "channel_selection");
    }

    /**
     * Launches Tailscale first, then ConnectBot after configured delay.
     */
    private void launchViaTailscale() {

        boolean tailscaleStarted = tailscaleService.launch();

        if (!tailscaleStarted) {
            return;
        }

        AppConfig config = AppConfig.getInstance(this);
        int waitSeconds = config.getTailscaleToSshWaitSeconds();

        new Handler(Looper.getMainLooper()).postDelayed(
                () -> sshService.launch(),
                waitSeconds * 1000L
        );
    }

    /**
     * Launches ConnectBot directly using the received IPv6 address.
     *
     * @param ipv6 IPv6 address from MCU response.
     */
    private void launchViaIpv6(String ipv6) {

        if (ipv6 == null || ipv6.isBlank()) {
            Log.w("MainActivity", "Cannot launch IPv6 SSH: missing IPv6");
            return;
        }

        sshService.launchWithHost(ipv6);
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();

        // Unregister SMS response receiver
        if (smsResponseReceiver != null) {
            unregisterReceiver(smsResponseReceiver);
            SmsResponseReceiver.setListener(null); // Prevent memory leak
            Log.i("MainActivity", "SMS response receiver unregistered");
        }

        // Cancel any pending timeout
        cancelSmsTimeout();
    }
}