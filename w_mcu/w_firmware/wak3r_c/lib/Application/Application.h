#ifndef APPLICATION_H
#define APPLICATION_H

#include <Arduino.h>
#include "SystemTypes.h"
#include "SystemConfig.h"
#include "GsmController.h"
#include "SecurityManager.h"
#include "HostController.h"
#include "DisplayController.h"
#include "StateMachine.h"

class Application
{
private:
    // --- DEPENDENCIES ---
    GsmController &m_gsm;
    SecurityManager &m_security;
    HostController &m_host;
    DisplayController &m_display;
    StateMachine m_stateMachine;

    // --- DATA ---
    MessageBatch m_currentBatch; // Reusable batch container
    String m_replyRecipient;
    ExecutionOutcome m_lastOutcome;
    Decision m_pendingDecision;
    bool m_brickAfterShutdown = false;
    int m_recoveryAttempts = 0;
    uint8_t m_fetchTimeoutCount = 0;
    HostNetworkInfo m_lastNetworkInfo;
    unsigned long m_cooldownHeartbeatGoneAt = 0;

    // --- STATE HANDLERS ---
    void handleInitializingState();
    void handlePollingState();
    void handleDecidingState();
    void handleExecutingState();
    void handleRespondingState();
    void handleCoolingState();
    void handleCheckingState();
    void handleLockingState();
    void handleTerminatingState();
    void handleFaillingState();
    void handleRecoveringState();
    void handleRebootingState();

public:
    Application(GsmController &gsm, SecurityManager &security, HostController &host, DisplayController &display);
    void setup();
    void run();
};

#endif