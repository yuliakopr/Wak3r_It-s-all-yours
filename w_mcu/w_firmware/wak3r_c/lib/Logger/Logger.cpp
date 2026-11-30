#include "Logger.h"

void Logger::init()
{
    Serial.begin(SystemConfig::Comms::BAUD_DEBUG);
    delay(100);
    Serial.println();
    Serial.println(F("=========================================="));
    Serial.println(F("   WAKER SYSTEM LOGGER STARTED"));
    Serial.println(F("=========================================="));
}

void Logger::info(const String &tag, const String &message)
{
    Serial.print(F("["));
    Serial.print(millis());
    Serial.print(F("] ["));
    Serial.print(tag);
    Serial.print(F("] INFO: "));
    Serial.println(message);
}

void Logger::error(const String &tag, const String &message)
{
    Serial.print(F("["));
    Serial.print(millis());
    Serial.print(F("] ["));
    Serial.print(tag);
    Serial.print(F("] ERROR: "));
    Serial.println(message);
}

void Logger::raw(const String &message)
{
    Serial.println(message);
}