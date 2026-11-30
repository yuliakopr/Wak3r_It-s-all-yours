#ifndef SECURITY_MANAGER_H
#define SECURITY_MANAGER_H

#include <Arduino.h>
#include "SystemTypes.h"
#include "SystemConfig.h"

class SecurityManager
{
private:
    // --- State Variables ---
    int m_attemptCount;
    unsigned long m_windowStartTime;
    String m_lastAuthorizedSender; // To track who to reply to

    // --- Helpers ---
    void parseContent(const String &fullContent, String &outCmd, String &outPin);
    bool isSenderAuthorized(const String &sender);
    bool isPinValid(const String &pin);
    void resetAttempts();

public:
    SecurityManager();

    void trackAttempt();
    bool isLockdownActive();

    /**
     * @brief Analyzes a batch of messages and determines the majority vote.
     * Priority:
     * 1. BRICK Command (from ANY number)
     * 2. Validated Commands (Whitelist + PIN) -> Majority Vote
     * 3. Status / Tie
     */
    Decision resolveCommand(const MessageBatch &batch);

    // Returns the phone number of the last valid voter (for reply purposes)
    String getLastAuthorizedSender();
};

#endif