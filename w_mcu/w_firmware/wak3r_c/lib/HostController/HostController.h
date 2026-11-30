#ifndef HOST_CONTROLLER_H
#define HOST_CONTROLLER_H

#include <Arduino.h>
#include <SoftwareSerial.h>
#include "SystemConfig.h"
#include "SystemTypes.h"

class HostController
{
private:
    // --- Hardware Pins ---
    const uint8_t m_pinTrigger;
    const uint8_t m_pinStatus;

    // --- Serial Communication ---
    SoftwareSerial m_hostSerial;

    // --- Internal Helpers ---
    bool readRawSignal();
    void generatePulse(unsigned long durationMs);
    void parseHostResponse(const char *rawResponse, HostNetworkInfo &info);

public:
    HostController();

    void init();
    bool probeCurrentStatus();
    void turnOn();
    void turnOff();

    void flushInputBuffer();

    HostNetworkInfo getHostInfo();
};

#endif