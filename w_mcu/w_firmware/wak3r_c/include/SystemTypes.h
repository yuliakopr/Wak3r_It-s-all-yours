#pragma once
#include <Arduino.h>

// ================================================================
// CONSTANTS
// ================================================================
// Using uint8_t for small counts saves RAM.
constexpr uint8_t MAX_BATCH_SIZE = 10;

// ================================================================
// ENUMS (Optimized for Memory)
// Specifying ': uint8_t' forces the compiler to use 1 byte instead of 4.
// ================================================================

// Application States
enum class AppState : uint8_t
{
    INITIALIZING,
    POLLING,
    DECIDING,
    EXECUTING,
    RESPONDING,
    COOLING,
    CHECKING,
    LOCKING,
    TERMINATING,
    FAILING,
    RECOVERING,
    REBOOTING
};

// Result of the GSM Fetch Operation
enum class FetchResult : uint8_t
{
    NO_DATA,       // Modem responded, but inbox is empty
    SUCCESS_DATA,  // Messages retrieved and batch filled
    ERROR_TIMEOUT, // Modem did not respond
    ERROR_PARSING  // Response was garbage
};

// Result of GSM Initialization
enum class GsmInitResult : uint8_t
{
    OK,
    ERR_NO_POWER,
    ERR_NO_SIM,
    ERR_NO_SIGNAL,
    ERR_UNKNOWN
};

// The Final Verdict from SecurityManager
enum class Decision : uint8_t
{
    IGNORE,      // No valid commands found
    STATUS_ONLY, // Status requested or Tie in voting
    TURN_ON,     // Majority voted ON
    TURN_OFF,    // Majority voted OFF
    BRICK_MODE   // Kill switch triggered
    // LOCKDOWN_MODE
};

// Execution Outcome (for Reporting)
enum class ExecutionOutcome : uint8_t
{
    NONE,
    TURNED_ON,
    ALREADY_ON,
    TURNED_OFF,
    ALREADY_OFF,
    STATUS_ALIVE,
    STATUS_DEAD,
    ERROR_GENERIC
};

// Command Types (Internal Helper)
enum class CommandType : uint8_t
{
    UNKNOWN,
    ON,
    OFF,
    STATUS,
    BRICK
};

// ================================================================
// DATA STRUCTURES
// ================================================================

// A single raw message extracted from SIM storage
// Note: String objects use heap memory.
struct RawMessage
{
    String sender;
    String timestamp;
    String fullContent; // Contains "COMMAND PIN"
};

// The Batch container
struct MessageBatch
{
    RawMessage messages[MAX_BATCH_SIZE];
    uint8_t count; // Changed from int to uint8_t (0-10 fits easily)

    void clear()
    {
        count = 0;
    }
};

struct HostNetworkInfo
{
    bool hasTailscale = false;
    char ipAddress[64] = {};
};