#include "GsmController.h"
#include "Logger.h"

GsmController::GsmController()
    : m_pinRx(SystemConfig::Pins::SIM_RX), m_pinTx(SystemConfig::Pins::SIM_TX), m_pinReset(SystemConfig::Pins::SIM_RST), m_serial(SystemConfig::Pins::SIM_RX, SystemConfig::Pins::SIM_TX), m_lastActivityTime(0)
{
}

// ================================================================
// 1. INITIALIZATION
// ================================================================
GsmInitResult GsmController::initialize()
{
    Logger::info("GSM", "Starting Initialization...");

    if (m_pinReset != 255)
    {
        pinMode(m_pinReset, OUTPUT);
        digitalWrite(m_pinReset, HIGH);
    }

    m_serial.begin(SystemConfig::Comms::BAUD_SIM, SWSERIAL_8N1, m_pinRx, m_pinTx, false, SystemConfig::Comms::SOFTWARE_SERIAL_BUFFER_SIZE);
    delay(SystemConfig::Timing::GSM_SERIAL_START_DELAY);

    // Step 1: Power Check
    bool powerOk = false;
    for (int i = 0; i < 5; i++)
    {
        if (sendAtCommand("AT", "OK", SystemConfig::Timing::GSM_AT_TIMEOUT))
        {
            powerOk = true;
            break;
        }
        delay(SystemConfig::Timing::GSM_AT_RETRY_DELAY);
    }
    if (!powerOk)
        return GsmInitResult::ERR_NO_POWER;

    // Step 2: Config
    sendAtCommand("ATE0", "OK", SystemConfig::Timing::GSM_CMD_TIMEOUT);
    sendAtCommand("AT+CMEE=2", "OK", SystemConfig::Timing::GSM_CMD_TIMEOUT);
    sendAtCommand("AT+CMGF=1", "OK", SystemConfig::Timing::GSM_CMD_TIMEOUT);
    sendAtCommand("AT+CSCS=\"GSM\"", "OK", SystemConfig::Timing::GSM_CMD_TIMEOUT);

    // Step 3: SIM Check with retries and raw logging
    bool simReady = false;

    for (int attempt = 0; attempt < 5; attempt++)
    {
        flushInputBuffer();
        m_serial.println("AT+CPIN?");

        unsigned long cpinStart = millis();
        String cpinResponse = "";

        while (millis() - cpinStart < 3000)
        {
            yield();

            while (m_serial.available())
            {
                char c = m_serial.read();
                cpinResponse += c;
            }

            if (cpinResponse.indexOf("READY") != -1)
            {
                Logger::info("GSM", "CPIN response: " + cpinResponse);
                simReady = true;
                break;
            }

            if (cpinResponse.indexOf("SIM PIN") != -1 ||
                cpinResponse.indexOf("SIM PUK") != -1 ||
                cpinResponse.indexOf("ERROR") != -1)
            {
                Logger::error("GSM", "CPIN response (attempt " + String(attempt + 1) + "): " + cpinResponse);
                break;
            }
        }

        if (simReady)
            break;

        delay(2000);
    }

    if (!simReady)
    {
        Logger::error("GSM", "SIM not ready after multiple CPIN checks.");
        return GsmInitResult::ERR_NO_SIM;
    }
    // Step 4: Network Check
    bool registered = false;
    for (int i = 0; i < SystemConfig::Logic::GSM_NETWORK_CHECK_RETRIES; i++)
    {
        if (isNetworkRegistered())
        {
            registered = true;
            break;
        }
        delay(SystemConfig::Timing::GSM_NET_CHECK_DELAY);
    }
    if (!registered)
        return GsmInitResult::ERR_NO_SIGNAL;

    Logger::info("GSM", "Waiting for SMS Storage to mount...");
    bool smsReady = false;
    for (int i = 0; i < 15; i++)
    {
        if (sendAtCommand("AT+CPMS?", "+CPMS:", 1000))
        {
            smsReady = true;
            break;
        }
        delay(1000);
    }

    if (!smsReady)
    {
        Logger::error("GSM", "SMS Storage failed to initialize!");
        return GsmInitResult::ERR_UNKNOWN;
    }

    Logger::info("GSM", "Selecting SMS storage...");
    if (!sendAtCommand("AT+CPMS=\"SM\",\"SM\",\"SM\"", "OK", 2000))
    {
        Logger::error("GSM", "Failed to select SMS storage!");
        return GsmInitResult::ERR_UNKNOWN;
    }

    // Step 5: STORAGE MODE SETUP
    Logger::info("GSM", "Configuring Storage Mode...");
    if (!sendAtCommand("AT+CNMI=2,1,0,0,0", "OK", SystemConfig::Timing::GSM_CNMI_TIMEOUT))
    {
        // Fallback
        sendAtCommand("AT+CNMI=1,1,0,0,0", "OK", SystemConfig::Timing::GSM_CMD_TIMEOUT);
    }

    deleteAllMessages();
    delay(2000);

    flushInputBuffer();
    touchActivity();
    return GsmInitResult::OK;
}

// ================================================================
// 2. BATCH FETCHING (The Core Logic)
// ================================================================
FetchResult GsmController::fetchUnreadMessages(MessageBatch &batch)
{
    batch.clear();
    flushInputBuffer();

    // Force SMS text mode before listing messages
    if (!sendAtCommand("AT+CMGF=1", "OK", SystemConfig::Timing::GSM_CMD_TIMEOUT))
    {
        Logger::error("GSM", "Failed to set text mode before fetch.");
        return FetchResult::ERROR_PARSING;
    }

    flushInputBuffer();
    m_serial.println("AT+CMGL=\"ALL\"");

    unsigned long lastDataTime = millis();
    unsigned long functionStartTime = millis();

    bool dataStarted = false;
    bool isHeaderLine = false;

    String pendingSender = "";
    String pendingTimestamp = "";

    while (true)
    {
        yield();

        if (millis() - functionStartTime > SystemConfig::Timing::GSM_FETCH_GLOBAL_TIMEOUT)
        {
            Logger::error("GSM", "Global Timeout! (Modem Stuck)");
            return FetchResult::ERROR_TIMEOUT;
        }

        unsigned long limit = dataStarted ? SystemConfig::Timing::GSM_FETCH_STREAM_TIMEOUT
                                          : SystemConfig::Timing::GSM_FETCH_INITIAL_TIMEOUT;

        if (millis() - lastDataTime > limit)
        {
            if (!dataStarted)
                Logger::error("GSM", "No Response (Initial Timeout)");
            else
                Logger::error("GSM", "Stream Interrupted");

            return FetchResult::ERROR_TIMEOUT;
        }

        if (m_serial.available())
        {
            String line = m_serial.readStringUntil('\n');
            line.trim();

            if (line.length() > 0)
            {
                lastDataTime = millis();
                dataStarted = true;
            }
            else
            {
                continue;
            }

            if (line.indexOf("ERROR") != -1)
            {
                Logger::error("GSM", "Modem returned Error during fetch. Raw line: [" + line + "]");
                return FetchResult::ERROR_PARSING;
            }

            if (line == "OK")
            {
                if (batch.count > 0)
                {
                    deleteAllMessages();
                    return FetchResult::SUCCESS_DATA;
                }
                else
                {
                    return FetchResult::NO_DATA;
                }
            }

            if (line.startsWith("+CMGL:"))
            {
                pendingSender = extractSender(line);
                pendingTimestamp = extractTimestamp(line);
                isHeaderLine = true;
            }
            else if (line.startsWith("+CMTI:"))
            {
                // Ignore unsolicited new-message notification during fetch
                continue;
            }
            else if (isHeaderLine)
            {
                if (line.length() == 0)
                {
                    continue;
                }

                if (batch.count < MAX_BATCH_SIZE)
                {
                    batch.messages[batch.count].sender = pendingSender;
                    batch.messages[batch.count].timestamp = pendingTimestamp;
                    batch.messages[batch.count].fullContent = line;
                    batch.count++;
                }

                isHeaderLine = false;
            }
        }
    }
}
void GsmController::deleteAllMessages()
{
    Logger::info("GSM", "Deleting All Messages...");

    if (sendAtCommand("AT+CMGD=1,4", "OK", SystemConfig::Timing::GSM_DELETE_TIMEOUT))
    {
        Logger::info("GSM", "Deletion Success.");
    }
    else
    {
        Logger::error("GSM", "Deletion Failed or Timed Out!");
    }
}

// ================================================================
// 3. HELPERS & OTHERS
// ================================================================

void GsmController::flushInputBuffer()
{
    m_serial.listen();
    unsigned long lastData = millis();
    while ((millis() - lastData) < SystemConfig::Timing::GSM_FLUSH_TIMEOUT)
    {
        if (m_serial.available())
        {
            m_serial.read();
            lastData = millis();
        }
        yield();
    }
}

bool GsmController::sendAtCommand(const String &cmd, const String &expectedResponse, unsigned long timeoutMs)
{
    flushInputBuffer();
    m_serial.println(cmd);
    unsigned long start = millis();
    String response = "";
    while ((millis() - start) < timeoutMs)
    {
        while (m_serial.available())
            response += (char)m_serial.read();
        if (response.indexOf(expectedResponse) != -1)
            return true;
    }
    return false;
}

bool GsmController::isNetworkRegistered()
{
    flushInputBuffer();
    m_serial.println("AT+CREG?");
    delay(SystemConfig::Timing::GSM_CREG_DELAY);
    String response = "";
    unsigned long start = millis();
    while (millis() - start < SystemConfig::Timing::GSM_CREG_TIMEOUT)
    {
        while (m_serial.available())
            response += (char)m_serial.read();
        if (response.indexOf("OK") != -1)
            break;
    }
    if (response.indexOf(",1") != -1 || response.indexOf(",5") != -1)
        return true;
    return false;
}

String GsmController::extractSender(const String &header)
{
    int firstQuote = header.indexOf('"');
    int secondQuote = header.indexOf('"', firstQuote + 1);

    int thirdQuote = header.indexOf('"', secondQuote + 1);
    int fourthQuote = header.indexOf('"', thirdQuote + 1);

    if (thirdQuote != -1 && fourthQuote != -1)
    {
        return header.substring(thirdQuote + 1, fourthQuote);
    }

    return "";
}

String GsmController::extractTimestamp(const String &header)
{
    int lastQuote = header.lastIndexOf('"');
    int prevQuote = header.lastIndexOf('"', lastQuote - 1);
    if (prevQuote != -1 && lastQuote != -1)
        return header.substring(prevQuote + 1, lastQuote);
    return "";
}

// ... (sendSms, performHardReset, periodicCheck remain identical to previous versions) ...
// Included for completeness in compilation but hidden for brevity if not changed.
bool GsmController::performPeriodicHealthCheck()
{
    if (millis() - m_lastActivityTime > SystemConfig::Timing::NETWORK_CHECK_INTERVAL)
    {
        Logger::info("GSM", "Health Check...");
        if (isNetworkRegistered())
        {
            touchActivity();
            return true;
        }
        return false;
    }
    return true;
}

void GsmController::touchActivity()
{
    m_lastActivityTime = millis();
}

void GsmController::sendSms(const String &number, const String &text)
{
    Logger::info("GSM", "Sending SMS to: " + number + " | Msg: " + text);

    bool hasNetwork = false;
    for (int i = 0; i < SystemConfig::Logic::GSM_SMS_NETWORK_RETRIES; i++)
    {
        if (isNetworkRegistered())
        {
            hasNetwork = true;
            break;
        }
        delay(SystemConfig::Timing::GSM_CREG_DELAY);
    }

    if (!hasNetwork)
    {
        Logger::error("GSM", "Failed to send SMS. No network!");
        return;
    }

    m_serial.write(SystemConfig::Comms::ASCII_ESC);
    delay(SystemConfig::Timing::GSM_CTRL_Z_DELAY);
    flushInputBuffer();

    m_serial.print("AT+CMGS=\"");
    m_serial.print(number);
    m_serial.println("\"");
    unsigned long start = millis();
    bool prompt = false;
    while (millis() - start < SystemConfig::Timing::GSM_SMS_PROMPT_TIMEOUT)
    {
        if (m_serial.available() && m_serial.read() == '>')
        {
            prompt = true;
            break;
        }
    }

    if (prompt)
    {
        m_serial.print(text);
        delay(SystemConfig::Timing::GSM_CTRL_Z_DELAY);
        m_serial.write(SystemConfig::Comms::ASCII_CTRL_Z);
        touchActivity();

        unsigned long waitStart = millis();
        String response = "";
        bool smsDone = false;

        while (millis() - waitStart < SystemConfig::Timing::GSM_SMS_SEND_TIMEOUT)
        {
            while (m_serial.available())
            {
                response += (char)m_serial.read();
            }

            if (response.indexOf("OK") != -1 || response.indexOf("ERROR") != -1)
            {
                smsDone = true;

                response.replace("\r", " ");
                response.replace("\n", " ");

                break;
            }
        }

        if (!smsDone)
        {
            response.replace("\r", " ");
            response.replace("\n", " ");
            Logger::error("GSM", "SMS Send Timeout! Partial response: " + response);
        }
    }
    else
    {
        m_serial.write(SystemConfig::Comms::ASCII_ESC);
        Logger::error("GSM", "SMS Prompt '>' not received.");
    }

    flushInputBuffer();
}

void GsmController::performHardReset()
{
    if (m_pinReset != 255)
    {
        digitalWrite(m_pinReset, LOW);
        delay(SystemConfig::Timing::GSM_HARD_RESET_PULL_LOW);
        digitalWrite(m_pinReset, HIGH);
        delay(SystemConfig::Timing::GSM_HARD_RESET_RECOVERY);
    }
}

void GsmController::listen()
{
    m_serial.listen();
}