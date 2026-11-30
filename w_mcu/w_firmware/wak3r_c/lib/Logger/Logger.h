#pragma once
#include <Arduino.h>
#include "SystemConfig.h"

class Logger
{
public:
    // Initializes the Serial connection
    static void init();

    // Logs a standard informational message
    // Format: [TIME] [TAG] INFO: Message
    static void info(const String &tag, const String &message);

    // Logs an error message
    // Format: [TIME] [TAG] ERROR: Message
    static void error(const String &tag, const String &message);

    // Logs a raw message (useful for raw GSM responses)
    static void raw(const String &message);
};