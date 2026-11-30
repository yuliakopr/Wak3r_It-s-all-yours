#pragma once
#include <Arduino.h>

namespace SystemConfig
{

    // ================================================================
    // 1. HARDWARE PIN DEFINITIONS
    // ================================================================
    namespace Pins
    {
        // GSM Module (SoftwareSerial)
        constexpr uint8_t SIM_RX = 13; // D7 (GPIO13)
        constexpr uint8_t SIM_TX = 12; // D6 (GPIO12)
        constexpr uint8_t SIM_RST = 0; // D3 (GPIO0)

        // Host Control (Power Button & Heartbeat)
        constexpr uint8_t HOST_TRIGGER = 15;    // D8 (GPIO15) - Transistor base
        constexpr uint8_t HOST_STATUS_ADC = A0; // A0 - Heartbeat

        // Host Serial (RPi Communication)
        constexpr uint8_t HOST_RX = 14; // D4 (GPIO2)
        constexpr uint8_t HOST_TX = 2;  // D5 (GPIO14)

        // Display (I2C) - ESP8266 Default Pins
        constexpr uint8_t DISP_SDA = 4; // D2 (GPIO4)
        constexpr uint8_t DISP_SCL = 5; // D1 (GPIO5)
    }

    // ================================================================
    // 2. TIMING CONFIGURATION (Milliseconds)
    // ================================================================
    namespace Timing
    {
        // --- Display & App ---
        constexpr uint32_t DISPLAY_REFRESH_RATE = 250;
        constexpr uint32_t SPLASH_SCREEN_DELAY = 2000;
        constexpr uint32_t SYSTEM_REBOOT_DELAY = 2000;

        // --- Host Control Pulses ---
        constexpr uint32_t HOST_PULSE_ON = 500;
        constexpr uint32_t HOST_PULSE_OFF_CLICK = 200;
        constexpr uint32_t HOST_PULSE_OFF_GAP = 1000;

        constexpr uint32_t HOST_SERIAL_TIMEOUT = 10000;

        // --- Heartbeat Monitoring ---
        constexpr uint32_t HOST_PROBE_DURATION = 3000;
        constexpr uint32_t HOST_HEARTBEAT_INTERVAL = 2000;

        // --- GSM General Delays & Timeouts ---
        constexpr uint32_t GSM_MESSAGE_CHECK_INTERVAL = 1000;
        constexpr uint32_t NETWORK_CHECK_INTERVAL = 300000;
        constexpr uint32_t GSM_SERIAL_START_DELAY = 100;
        constexpr uint32_t GSM_AT_TIMEOUT = 500;
        constexpr uint32_t GSM_AT_RETRY_DELAY = 500;
        constexpr uint32_t GSM_CMD_TIMEOUT = 1000;
        constexpr uint32_t GSM_CPIN_TIMEOUT = 5000;
        constexpr uint32_t GSM_NET_CHECK_DELAY = 1000;
        constexpr uint32_t GSM_CNMI_TIMEOUT = 2000;
        constexpr uint32_t GSM_DELETE_TIMEOUT = 5000;
        constexpr uint32_t GSM_FLUSH_TIMEOUT = 100;
        constexpr uint32_t GSM_CREG_DELAY = 200;
        constexpr uint32_t GSM_CREG_TIMEOUT = 1000;
        constexpr uint32_t GSM_HARD_RESET_PULL_LOW = 500;
        constexpr uint32_t GSM_HARD_RESET_RECOVERY = 3000;

        // --- GSM Fetching Timeouts ---
        constexpr uint32_t GSM_FETCH_INITIAL_TIMEOUT = 8000;
        constexpr uint32_t GSM_FETCH_STREAM_TIMEOUT = 2000;
        constexpr uint32_t GSM_FETCH_GLOBAL_TIMEOUT = 20000;

        // --- GSM SMS Operations ---
        constexpr uint32_t GSM_SMS_PROMPT_TIMEOUT = 5000;
        constexpr uint32_t GSM_SMS_SEND_TIMEOUT = 15000;
        constexpr uint32_t GSM_CTRL_Z_DELAY = 50;

        // --- State Machine Timeouts (Watchdog Limits) ---
        constexpr uint32_t MAX_TIME_INIT = 180000;
        constexpr uint32_t MAX_TIME_DECISION = 10000;
        constexpr uint32_t MAX_TIME_EXECUTING = 120000;
        constexpr uint32_t MAX_TIME_RESPOND = 120000;
        constexpr uint32_t MAX_TIME_VERIFY = 10000;
        constexpr uint32_t MAX_TIME_ERROR = 300000;
        constexpr uint32_t MAX_TIME_RECOVERY = 300000;

        // --- Wait Durations ---
        constexpr uint32_t DURATION_COOLDOWN = 30000;
        constexpr uint32_t DURATION_COOLDOWN_OFF = 10000;
        constexpr uint32_t DURATION_LOCKDOWN = 600000;
        constexpr uint32_t SPAM_WINDOW = 60000;

        // --- Infinite States ---
        constexpr uint32_t MAX_TIME_READY = 0;
        constexpr uint32_t MAX_TIME_BRICK = 0;
        constexpr uint32_t MAX_TIME_REBOOT = 0;

        constexpr uint32_t TIMEOUT_BUFFER_COOLDOWN = 2000;
        constexpr uint32_t TIMEOUT_BUFFER_LOCKDOWN = 5000;
        constexpr uint32_t TIMEOUT_FALLBACK = 60000;
    }

    // ================================================================
    // 3. RETRIES & THRESHOLDS (NEW)
    // ================================================================
    namespace Logic
    {
        constexpr uint8_t APP_MAX_RECOVERY_ATTEMPTS = 3;
        constexpr uint8_t GSM_POWER_CHECK_RETRIES = 5;
        constexpr uint8_t GSM_NETWORK_CHECK_RETRIES = 20;
        constexpr uint8_t GSM_SMS_NETWORK_RETRIES = 3;
        constexpr uint8_t GSM_FETCH_MAX_TIMEOUTS = 5;
        constexpr uint16_t HOST_ADC_THRESHOLD = 500; // Analog threshold for ON state (0-1024)
    }

    // ================================================================
    // 4. SECURITY CONFIGURATION
    // ================================================================
    namespace Security
    {
        constexpr uint8_t SPAM_THRESHOLD_COUNT = 3;
        constexpr const char *SYSTEM_PIN = "waker";

        const char *const AUTHORIZED_NUMBERS[] = {
            ""};
        constexpr size_t AUTHORIZED_COUNT = sizeof(AUTHORIZED_NUMBERS) / sizeof(AUTHORIZED_NUMBERS[0]);
    }

    // ================================================================
    // 5. COMMAND DEFINITIONS
    // ================================================================
    namespace Commands
    {
        constexpr const char *CMD_ON = "ON";
        constexpr const char *CMD_OFF = "OFF";
        constexpr const char *CMD_STATUS = "ST";
        constexpr const char *CMD_BRICK = "BRICK";
    }

    // ================================================================
    // 6. COMMUNICATION SETTINGS
    // ================================================================
    namespace Comms
    {
        constexpr uint32_t BAUD_DEBUG = 115200;
        constexpr uint32_t BAUD_SIM = 9600;
        constexpr uint32_t BAUD_HOST = 9600;
        constexpr uint16_t SOFTWARE_SERIAL_BUFFER_SIZE = 256;
        constexpr uint8_t ASCII_CTRL_Z = 26;
        constexpr uint8_t ASCII_ESC = 27;
    }

    // ================================================================
    // 7. DISPLAY SETTINGS
    // ================================================================
    namespace Display
    {
        constexpr uint8_t SCREEN_WIDTH = 128;
        constexpr uint8_t SCREEN_HEIGHT = 64;
        constexpr int8_t OLED_RESET = -1;
        constexpr uint8_t SCREEN_ADDRESS = 0x3C;
        constexpr uint8_t CHAR_WIDTH_SIZE_2 = 12;
    }

    namespace Response
    {
        constexpr const char *TURNED_ON = "ON";
        constexpr const char *TURNED_OFF = "OFF";
        constexpr const char *ALREADY_ON = "Already ON";
        constexpr const char *ALREADY_OFF = "Already OFF";
        constexpr const char *STATUS_ALIVE = "Alive";
        constexpr const char *STATUS_DEAD = "Dead";
        constexpr const char *ERROR_GENERIC = "Operation Failed!";
        constexpr const char *NONE = "None!";
    }
}