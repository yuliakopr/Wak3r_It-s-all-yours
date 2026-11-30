#include "SecurityManager.h"
#include "Logger.h"

// ================================================================
// CONSTRUCTOR
// ================================================================
SecurityManager::SecurityManager()
    : m_attemptCount(0), m_windowStartTime(0), m_lastAuthorizedSender("")
{
}

// ================================================================
// RATE LIMITING & LOCKDOWN CHECK
// ================================================================
bool SecurityManager::isLockdownActive()
{
    unsigned long now = millis();
    if (now - m_windowStartTime > SystemConfig::Timing::SPAM_WINDOW)
    {
        resetAttempts();
        return false;
    }
    return m_attemptCount > SystemConfig::Security::SPAM_THRESHOLD_COUNT;
}

// ================================================================
// MAIN LOGIC: RESOLVE BATCH
// ================================================================
Decision SecurityManager::resolveCommand(const MessageBatch &batch)
{
    int votesON = 0;
    int votesOFF = 0;
    int votesSTATUS = 0;

    m_lastAuthorizedSender = "";

    // LOG START
    Logger::info("SEC", "--- BATCH ANALYSIS START ---");
    Logger::info("SEC", "Total Messages: " + String(batch.count));

    // --- PHASE 1: PRE-SCAN FOR BRICK ---
    for (int i = 0; i < batch.count; i++)
    {
        String cmd, pin;
        parseContent(batch.messages[i].fullContent, cmd, pin);

        Logger::info("SEC", "Msg[" + String(i) + "] Raw: " + batch.messages[i].fullContent);

        if (cmd == SystemConfig::Commands::CMD_BRICK)
        {
            Logger::info("SEC", "!!! BRICK COMMAND FOUND !!!");
            Logger::info("SEC", "Triggered by: " + batch.messages[i].sender);
            return Decision::BRICK_MODE;
        }
    }

    // --- PHASE 2: VALIDATION & VOTING ---
    for (int i = 0; i < batch.count; i++)
    {
        String sender = batch.messages[i].sender;
        String cmd, pin;
        parseContent(batch.messages[i].fullContent, cmd, pin);
        Logger::info("SEC", "Sender: " + sender + " Command: " + cmd + " Pin: " + pin);

        // Validation Log Details
        bool authSender = isSenderAuthorized(sender);
        bool authPin = isPinValid(pin);

        if (authSender && authPin)
        {
            m_lastAuthorizedSender = sender;

            if (cmd == SystemConfig::Commands::CMD_ON)
            {
                votesON++;
                Logger::info("SEC", "Msg[" + String(i) + "] -> VOTE: ON");
            }
            else if (cmd == SystemConfig::Commands::CMD_OFF)
            {
                votesOFF++;
                Logger::info("SEC", "Msg[" + String(i) + "] -> VOTE: OFF");
            }
            else if (cmd == SystemConfig::Commands::CMD_STATUS)
            {
                votesSTATUS++;
                Logger::info("SEC", "Msg[" + String(i) + "] -> VOTE: STATUS");
            }
            else
            {
                Logger::info("SEC", "Msg[" + String(i) + "] -> Valid Auth, but Unknown Cmd: " + cmd);
            }
        }
        else
        {
            String reason = "";
            if (!authSender)
                reason += "[Bad Sender] ";
            if (!authPin)
                reason += "[Bad PIN]";
            Logger::info("SEC", "Msg[" + String(i) + "] -> REJECTED: " + reason);
        }
    }

    // --- PHASE 3: THE VERDICT ---
    Logger::info("SEC", "--- ELECTION RESULTS ---");
    Logger::info("SEC", "ON: " + String(votesON) + " | OFF: " + String(votesOFF) + " | STATUS: " + String(votesSTATUS));

    if (votesON == 0 && votesOFF == 0 && votesSTATUS == 0)
    {
        Logger::info("SEC", "Verdict: IGNORE (No valid votes)");
        return Decision::IGNORE;
    }

    if (votesON > votesOFF && votesON > votesSTATUS)
    {
        Logger::info("SEC", "Verdict: TURN_ON");
        return Decision::TURN_ON;
    }

    if (votesOFF > votesON && votesOFF > votesSTATUS)
    {
        Logger::info("SEC", "Verdict: TURN_OFF");
        return Decision::TURN_OFF;
    }

    Logger::info("SEC", "Verdict: STATUS_ONLY (Tie or Status request)");
    return Decision::STATUS_ONLY;
}

String SecurityManager::getLastAuthorizedSender()
{
    return m_lastAuthorizedSender;
}

// ================================================================
// HELPERS
// ================================================================

void SecurityManager::parseContent(const String &fullContent, String &outCmd, String &outPin)
{
    String temp = fullContent;
    temp.trim();
    int spaceIndex = temp.indexOf(' ');
    if (spaceIndex != -1)
    {
        outCmd = temp.substring(0, spaceIndex);
        outPin = temp.substring(spaceIndex + 1);
    }
    else
    {
        outCmd = temp;
        outPin = "";
    }
    outCmd.toUpperCase();
    outPin.trim();
}

bool SecurityManager::isSenderAuthorized(const String &sender)
{
    for (size_t i = 0; i < SystemConfig::Security::AUTHORIZED_COUNT; i++)
    {
        if (sender.indexOf(SystemConfig::Security::AUTHORIZED_NUMBERS[i]) != -1)
            return true;
    }
    return false;
}

bool SecurityManager::isPinValid(const String &pin)
{
    return pin.equals(SystemConfig::Security::SYSTEM_PIN);
}

void SecurityManager::trackAttempt()
{
    unsigned long now = millis();
    if (m_attemptCount == 0 || (now - m_windowStartTime > SystemConfig::Timing::SPAM_WINDOW))
    {
        m_windowStartTime = now;
        m_attemptCount = 1;
    }
    else
    {
        m_attemptCount++;
    }
    Logger::info("SEC", "Attempt count: " + String(m_attemptCount));
}

void SecurityManager::resetAttempts()
{
    m_attemptCount = 0;
}