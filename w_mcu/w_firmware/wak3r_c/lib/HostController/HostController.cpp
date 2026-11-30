#include "HostController.h"
#include "Logger.h"

// ================================================================
// CONSTRUCTOR
// ================================================================
HostController::HostController()
    : m_pinTrigger(SystemConfig::Pins::HOST_TRIGGER), m_pinStatus(SystemConfig::Pins::HOST_STATUS_ADC), m_hostSerial(SystemConfig::Pins::HOST_RX, SystemConfig::Pins::HOST_TX)
{
}

// ================================================================
// INITIALIZATION
// ================================================================
void HostController::init()
{
    // Configure Control Pin
    pinMode(m_pinTrigger, OUTPUT);
    digitalWrite(m_pinTrigger, LOW); // Ensure relay/transistor is off by default

    // Configure Feedback Pin
    pinMode(m_pinStatus, INPUT_PULLUP);

    // Initialize SoftwareSerial for Host Communication with advanced parameters
    m_hostSerial.begin(SystemConfig::Comms::BAUD_HOST, SWSERIAL_8N1, SystemConfig::Pins::HOST_RX, SystemConfig::Pins::HOST_TX, false, SystemConfig::Comms::SOFTWARE_SERIAL_BUFFER_SIZE);
}

// ================================================================
// STATUS MONITORING
// ================================================================
bool HostController::probeCurrentStatus()
{
    unsigned long start = millis();

    // Monitor the signal for the defined duration (PROBE_DURATION).
    // This loop is necessary because some hosts indicate "ON" status via a
    // blinking LED (heartbeat). A single instantaneous check might miss the "ON" phase.
    while (millis() - start < SystemConfig::Timing::HOST_PROBE_DURATION)
    {
        if (readRawSignal())
        {
            return true; // Active signal detected
        }
        yield(); // Yield to system processes (if any)
    }

    // If no signal was detected within the window, the host is OFF.
    return false;
}

// ================================================================
// POWER CONTROL OPERATIONS
// ================================================================
void HostController::turnOn()
{
    // Send a single pulse to simulate a power button press.
    generatePulse(SystemConfig::Timing::HOST_PULSE_ON);
}

void HostController::turnOff()
{
    // Execute the shutdown sequence.
    // Logic: Pulse -> Wait -> Pulse (Simulates a double-click or specific shutdown command).
    generatePulse(SystemConfig::Timing::HOST_PULSE_OFF_CLICK);
    delay(SystemConfig::Timing::HOST_PULSE_OFF_GAP);
    generatePulse(SystemConfig::Timing::HOST_PULSE_OFF_CLICK);
}

// ================================================================
// LOW-LEVEL HELPERS
// ================================================================
bool HostController::readRawSignal()
{
    // Check if the analog voltage reading exceeds the threshold (~2.5V logic)
    // 500 is approx half of the 1024 range on a standard Arduino ADC.
    return (analogRead(m_pinStatus) > SystemConfig::Logic::HOST_ADC_THRESHOLD);
}

void HostController::generatePulse(unsigned long durationMs)
{
    digitalWrite(m_pinTrigger, HIGH);
    delay(durationMs);
    digitalWrite(m_pinTrigger, LOW);
}

void HostController::parseHostResponse(const char *rawResponse, HostNetworkInfo &info)
{
    info.hasTailscale = false;
    memset(info.ipAddress, 0, sizeof(info.ipAddress));

    if (rawResponse == nullptr)
    {
        return;
    }

    size_t length = strlen(rawResponse);
    if (length >= sizeof(info.ipAddress))
    {
        length = sizeof(info.ipAddress) - 1;
    }

    strncpy(info.ipAddress, rawResponse, length);
    info.ipAddress[length] = '\0';
}

/*void HostController::parseHostResponse(const char* rawResponse, HostNetworkInfo& info) {
    info.hasTailscale = false;
    memset(info.ipAddress, 0, sizeof(info.ipAddress));

    if (rawResponse == nullptr || strncmp(rawResponse, "none", 4) == 0) {
        return;
    }

    const char* startBracket = strchr(rawResponse, '[');
    const char* endBracket = strchr(rawResponse, ']');

    if (startBracket == nullptr || endBracket == nullptr || endBracket <= startBracket) {
        return;
    }

    if (strstr(rawResponse, "ts") != nullptr) {
        info.hasTailscale = true;
    }

    const char* contentStart = startBracket + 1;
    const char* contentEnd = endBracket;

    const char* comma = strchr(contentStart, ',');
    if (comma != nullptr && comma < endBracket) {
        contentEnd = comma;

        while (contentEnd > contentStart && *(contentEnd - 1) == ' ') {
            contentEnd--;
        }
    }

    size_t length = contentEnd - contentStart;

    if (length > 0 && strncmp(contentStart, "ts", 2) != 0) {

        if (length >= sizeof(info.ipAddress)) {
            length = sizeof(info.ipAddress) - 1;
        }

        strncpy(info.ipAddress, contentStart, length);
        info.ipAddress[length] = '\0';
    }
}*/

HostNetworkInfo HostController::getHostInfo()
{
    HostNetworkInfo info;

    m_hostSerial.listen();
    delay(10);
    flushInputBuffer();
    m_hostSerial.println("info");

    unsigned long startWait = millis();
    char buffer[64] = {0};
    size_t index = 0;
    bool responseComplete = false;

    while (millis() - startWait < SystemConfig::Timing::HOST_SERIAL_TIMEOUT)
    {

        while (m_hostSerial.available() > 0)
        {
            char c = m_hostSerial.read();

            if (c == '\n' || c == '\r')
            {
                if (index > 0)
                {
                    responseComplete = true;
                    break;
                }
            }
            else if (index < sizeof(buffer) - 1)
            {
                buffer[index++] = c;
            }
        }

        if (responseComplete)
        {
            break;
        }

        yield();
    }

    if (responseComplete)
    {
        parseHostResponse(buffer, info);
    }

    if (strlen(buffer) == 0)
    {
        Logger::info("HOST", "Receive Info: (EMPTY / TIMEOUT)");
    }
    else
    {
        Logger::info("HOST", "Receive Info: " + String(buffer));
    }

    return info;
}

void HostController::flushInputBuffer()
{
    while (m_hostSerial.available() > 0)
    {
        m_hostSerial.read();
        yield();
    }
}