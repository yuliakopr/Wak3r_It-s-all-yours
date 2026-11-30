#include "Application.h"
#include "Logger.h"

Application::Application(GsmController &gsm, SecurityManager &security, HostController &host, DisplayController &display)
    : m_gsm(gsm), m_security(security), m_host(host), m_display(display), m_replyRecipient(""), m_lastOutcome(ExecutionOutcome::NONE), m_pendingDecision(Decision::IGNORE), m_recoveryAttempts(0)
{
}

void Application::setup()
{
    m_host.init();
    m_display.init();
    m_display.showSplash();
    delay(SystemConfig::Timing::SPLASH_SCREEN_DELAY);
    m_stateMachine.transitionTo(AppState::INITIALIZING);
}

void Application::run()
{
    m_display.update();

    // Watchdog
    bool isWaiting = (m_stateMachine.getCurrentState() == AppState::COOLING ||
                      m_stateMachine.getCurrentState() == AppState::LOCKING ||
                      m_stateMachine.getCurrentState() == AppState::POLLING);

    if (!isWaiting && m_stateMachine.isTimedOut())
    {
        Logger::error("APP", "Watchdog Timeout!");
        if (m_stateMachine.getCurrentState() == AppState::FAILING)
            ESP.restart();
        else
            m_stateMachine.transitionTo(AppState::FAILING);
        return;
    }

    // State Dispatcher
    switch (m_stateMachine.getCurrentState())
    {
    case AppState::INITIALIZING:
        handleInitializingState();
        break;
    case AppState::POLLING:
        handlePollingState();
        break;
    case AppState::DECIDING:
        handleDecidingState();
        break;
    case AppState::EXECUTING:
        handleExecutingState();
        break;
    case AppState::RESPONDING:
        handleRespondingState();
        break;
    case AppState::COOLING:
        handleCoolingState();
        break;
    case AppState::CHECKING:
        handleCheckingState();
        break;
    case AppState::LOCKING:
        handleLockingState();
        break;
    case AppState::TERMINATING:
        handleTerminatingState();
        break;
    case AppState::FAILING:
        handleFaillingState();
        break;
    case AppState::RECOVERING:
        handleRecoveringState();
        break;
    case AppState::REBOOTING:
        handleRebootingState();
        break;
    }
}

// ================================================================
// HANDLERS
// ================================================================

void Application::handleInitializingState()
{
    m_display.setStatusHeader("BOOTING");
    m_display.showBigText("INIT...");

    GsmInitResult result = m_gsm.initialize();

    if (result == GsmInitResult::OK)
    {
        Logger::info("APP", "System Ready.");
        m_recoveryAttempts = 0;
        m_stateMachine.transitionTo(AppState::POLLING);
    }
    else
    {
        Logger::error("APP", "Init Failed. Code: " + String((int)result));
        m_stateMachine.transitionTo(AppState::FAILING);
    }
}

void Application::handlePollingState()
{
    m_display.setStatusHeader("SYSTEM OK");
    m_display.showBigText("POLLING");

    if (!m_gsm.performPeriodicHealthCheck())
    {
        m_stateMachine.transitionTo(AppState::FAILING);
        return;
    }

    static unsigned long lastCheck = 0;
    if (millis() - lastCheck > SystemConfig::Timing::GSM_MESSAGE_CHECK_INTERVAL)
    {
        lastCheck = millis();

        FetchResult result = m_gsm.fetchUnreadMessages(m_currentBatch);

        if (result == FetchResult::SUCCESS_DATA || result == FetchResult::NO_DATA)
        {
            m_fetchTimeoutCount = 0;
        }

        if (result == FetchResult::SUCCESS_DATA && m_currentBatch.count > 0)
        {
            Logger::info("APP", "Messages Received: " + String(m_currentBatch.count));

            m_security.trackAttempt();

            if (m_security.isLockdownActive())
            {
                Logger::info("APP", "Spam Limit Reached! Forcing Lockdown.");
                m_stateMachine.transitionTo(AppState::LOCKING);
            }
            else
            {
                m_stateMachine.transitionTo(AppState::DECIDING);
            }
        }
        else if (result == FetchResult::ERROR_TIMEOUT || result == FetchResult::ERROR_PARSING)
        {
            m_fetchTimeoutCount++;
            Logger::error("APP", "GSM Fetch Issue (" + String(m_fetchTimeoutCount) + "/" + String(SystemConfig::Logic::GSM_FETCH_MAX_TIMEOUTS) + ")");

            if (m_fetchTimeoutCount >= SystemConfig::Logic::GSM_FETCH_MAX_TIMEOUTS)
            {
                Logger::error("APP", "Max fetch issues reached! Entering ERROR state.");
                m_fetchTimeoutCount = 0;
                m_stateMachine.transitionTo(AppState::FAILING);
            }
        }
    }
}

void Application::handleDecidingState()
{
    m_display.showBigText("DECIDING");

    // 2. Voting / Decision
    Decision verdict = m_security.resolveCommand(m_currentBatch);
    m_replyRecipient = m_security.getLastAuthorizedSender();

    // 3. Act on Verdict
    switch (verdict)
    {
    case Decision::BRICK_MODE:
    {
        bool isOnline = m_host.probeCurrentStatus();

        if (isOnline)
        {
            Logger::info("APP", "BRICK received. Host is online, turning OFF first.");
            m_brickAfterShutdown = true;
            m_pendingDecision = Decision::TURN_OFF;
            m_stateMachine.transitionTo(AppState::EXECUTING);
        }
        else
        {
            Logger::info("APP", "BRICK received. Host already offline, entering TERMINATING.");
            m_brickAfterShutdown = true;
            m_stateMachine.transitionTo(AppState::TERMINATING);
        }
        break;
    }
    /*case Decision::LOCKDOWN_MODE:
        Logger::error("APP", "Triggering System Lockdown!");
        m_stateMachine.transitionTo(AppState::LOCKING);
        break;*/
    case Decision::IGNORE:
        Logger::info("APP", "Verdict: Ignore/Spam");
        m_stateMachine.transitionTo(AppState::POLLING);
        break;
    default:
        m_pendingDecision = verdict;
        m_stateMachine.transitionTo(AppState::EXECUTING);
        break;
    }
}

void Application::handleExecutingState()
{
    m_display.setStatusHeader("BUSY");
    m_display.showBigText("EXECUTING");

    Logger::info("APP", "Executing Verdict...");

    // Reset so a stale outcome from a previous, unrelated cycle can't leak
    // into this one (e.g. ALREADY_ON suppressing a genuine TURNED_ON later).
    m_lastOutcome = ExecutionOutcome::NONE;

    // Quick hardware probe (Basic ON/OFF status)
    bool isOnline = m_host.probeCurrentStatus();

    if (m_pendingDecision == Decision::STATUS_ONLY)
    {
        Logger::info("APP", "Status requested. Moving to CHECKING for network details.");
        m_stateMachine.transitionTo(AppState::CHECKING);
    }
    else if (m_pendingDecision == Decision::TURN_ON)
    {
        if (isOnline)
        {
            Logger::info("APP", "Host is already ON. Moving to CHECKING for network details.");
            m_lastOutcome = ExecutionOutcome::ALREADY_ON;
            m_stateMachine.transitionTo(AppState::CHECKING);
        }
        else
        {
            m_host.turnOn();
            Logger::info("APP", "Turn ON signal sent. Entering Cooldown.");
            m_cooldownHeartbeatGoneAt = 0;
            m_stateMachine.transitionTo(AppState::COOLING);
        }
    }
    else if (m_pendingDecision == Decision::TURN_OFF)
    {
        if (!isOnline)
        {
            Logger::info("APP", "Host is already OFF. Moving directly to RESPONDING.");
            m_lastOutcome = ExecutionOutcome::ALREADY_OFF;
            m_stateMachine.transitionTo(AppState::RESPONDING);
        }
        else
        {
            m_host.turnOff();
            Logger::info("APP", "Turn OFF signal sent. Entering Cooldown.");
            m_cooldownHeartbeatGoneAt = 0;
            m_stateMachine.transitionTo(AppState::COOLING, SystemConfig::Timing::DURATION_COOLDOWN_OFF);
        }
    }
}

void Application::handleRespondingState()
{
    if (m_replyRecipient.length() == 0)
    {
        Logger::info("APP", "No recipient for reply. Skipping.");
    }
    else
    {
        m_display.setStatusHeader("REPLYING");
        m_display.showBigText("RESPONDING");

        String text = "Cmd Done";

        switch (m_lastOutcome)
        {
        case ExecutionOutcome::TURNED_ON:
            text = SystemConfig::Response::TURNED_ON;
            break;
        case ExecutionOutcome::TURNED_OFF:
            text = SystemConfig::Response::TURNED_OFF;
            break;
        case ExecutionOutcome::ALREADY_ON:
            text = SystemConfig::Response::ALREADY_ON;
            break;
        case ExecutionOutcome::ALREADY_OFF:
            text = SystemConfig::Response::ALREADY_OFF;
            break;
        case ExecutionOutcome::STATUS_ALIVE:
            text = SystemConfig::Response::STATUS_ALIVE;
            break;
        case ExecutionOutcome::STATUS_DEAD:
            text = SystemConfig::Response::STATUS_DEAD;
            break;
        case ExecutionOutcome::ERROR_GENERIC:
            text = SystemConfig::Response::ERROR_GENERIC;
            break;
        case ExecutionOutcome::NONE:
            text = SystemConfig::Response::NONE;
            break;
        }

        if (m_lastOutcome == ExecutionOutcome::TURNED_ON ||
            m_lastOutcome == ExecutionOutcome::ALREADY_ON ||
            m_lastOutcome == ExecutionOutcome::STATUS_ALIVE)
        {
            if (strlen(m_lastNetworkInfo.ipAddress) > 0)
            {
                text += " " + String(m_lastNetworkInfo.ipAddress);
            }
        }

        text += " " + String(SystemConfig::Security::SYSTEM_PIN);

        m_gsm.sendSms(m_replyRecipient, text);
    }

    if (m_brickAfterShutdown)
    {
        Logger::info("APP", "Host shutdown complete. Entering TERMINATING.");
        m_stateMachine.transitionTo(AppState::TERMINATING);
    }
    else
    {
        m_stateMachine.transitionTo(AppState::POLLING);
    }
}

void Application::handleCoolingState()
{
    m_display.setStatusHeader("WAIT...");
    m_display.showBigText("COOLING");

    bool heartbeatActive = m_host.probeCurrentStatus();

    if (m_pendingDecision == Decision::TURN_ON)
    {
        if (heartbeatActive || m_stateMachine.isTimedOut())
        {
            Logger::info("APP", heartbeatActive ? "Heartbeat detected." : "Cooldown timed out.");
            m_gsm.flushInputBuffer();
            m_stateMachine.transitionTo(AppState::CHECKING);
        }
    }
    else if (m_pendingDecision == Decision::TURN_OFF)
    {
        if (!heartbeatActive)
        {
            if (m_cooldownHeartbeatGoneAt == 0)
            {
                m_cooldownHeartbeatGoneAt = millis();
                Logger::info("APP", "Heartbeat gone. Stabilizing...");
            }
            else if (millis() - m_cooldownHeartbeatGoneAt >= 2000)
            {
                Logger::info("APP", "Shutdown confirmed.");
                m_gsm.flushInputBuffer();
                m_stateMachine.transitionTo(AppState::CHECKING);
            }
        }
        else
        {
            m_cooldownHeartbeatGoneAt = 0;
            if (m_stateMachine.isTimedOut())
            {
                Logger::info("APP", "Cooldown timed out.");
                m_gsm.flushInputBuffer();
                m_stateMachine.transitionTo(AppState::CHECKING);
            }
        }
    }
    else if (m_stateMachine.isTimedOut())
    {
        Logger::info("APP", "Cooldown Over.");
        m_gsm.flushInputBuffer();
        m_stateMachine.transitionTo(AppState::CHECKING);
    }
}

void Application::handleCheckingState()
{
    m_display.setStatusHeader("VERIFYING");
    m_display.showBigText("CHECKING");
    Logger::info("APP", "Verifying host status...");

    bool isOnline = m_host.probeCurrentStatus();

    if (isOnline)
    {
        m_lastNetworkInfo = m_host.getHostInfo();
        m_gsm.listen();
    }
    else
    {
        m_lastNetworkInfo = HostNetworkInfo();
    }

    if (m_pendingDecision == Decision::STATUS_ONLY)
    {
        m_lastOutcome = isOnline ? ExecutionOutcome::STATUS_ALIVE : ExecutionOutcome::STATUS_DEAD;
    }
    else if (m_pendingDecision == Decision::TURN_ON)
    {
        if (isOnline)
        {
            if (m_lastOutcome != ExecutionOutcome::ALREADY_ON)
            {
                m_lastOutcome = ExecutionOutcome::TURNED_ON;
            }
            Logger::info("APP", "Host Online");
        }
        else
        {
            m_lastOutcome = ExecutionOutcome::ERROR_GENERIC;
            Logger::error("APP", "Host failed to turn ON after cooldown.");
        }
    }
    else if (m_pendingDecision == Decision::TURN_OFF)
    {
        if (!isOnline)
        {
            if (m_lastOutcome != ExecutionOutcome::ALREADY_OFF)
            {
                m_lastOutcome = ExecutionOutcome::TURNED_OFF;
            }
            Logger::info("APP", "Host Offline");
        }
        else
        {
            m_lastOutcome = ExecutionOutcome::ERROR_GENERIC;
            Logger::error("APP", "Host failed to turn OFF after cooldown.");
            m_brickAfterShutdown = false;
        }
    }

    m_stateMachine.transitionTo(AppState::RESPONDING);
}

void Application::handleLockingState()
{
    m_display.setStatusHeader("LOCKED");
    m_display.showBigText("LOCKING");

    FetchResult result = m_gsm.fetchUnreadMessages(m_currentBatch);

    if (result == FetchResult::SUCCESS_DATA && m_currentBatch.count > 0)
    {
        Logger::info("APP", "Lockdown active: message(s) received.");

        Decision verdict = m_security.resolveCommand(m_currentBatch);

        if (verdict == Decision::BRICK_MODE)
        {
            Logger::info("APP", "BRICK received during lockdown.");

            bool isOnline = m_host.probeCurrentStatus();

            if (isOnline)
            {
                Logger::info("APP", "Host is online. Turning OFF first, then terminating.");
                m_brickAfterShutdown = true;
                m_pendingDecision = Decision::TURN_OFF;
                m_stateMachine.transitionTo(AppState::EXECUTING);
            }
            else
            {
                Logger::info("APP", "Host already offline. Entering TERMINATING.");
                m_brickAfterShutdown = true;
                m_stateMachine.transitionTo(AppState::TERMINATING);
            }

            return;
        }
        else
        {
            Logger::info("APP", "Lockdown active: non-BRICK message ignored.");
        }
    }
    else if (result == FetchResult::ERROR_TIMEOUT || result == FetchResult::ERROR_PARSING)
    {
        Logger::error("APP", "GSM fetch issue during lockdown.");
    }

    if (m_stateMachine.isTimedOut())
    {
        m_gsm.deleteAllMessages();
        Logger::info("APP", "Lockdown finished... Returning to Ready State.");
        m_stateMachine.transitionTo(AppState::POLLING);
    }
}

void Application::handleTerminatingState()
{
    static bool logged = false;

    m_display.setStatusHeader("BRICK");
    m_display.showBigText("TERMINATING");

    if (!logged)
    {
        Logger::error("APP", "System is now in BRICK mode. Manual reset required.");
        logged = true;
    }
}

/**
 * @brief Handles system failures and decides the next recovery step.
 */
void Application::handleFaillingState()
{
    m_display.setStatusHeader("ERROR");
    m_display.showBigText("FAILING");

    if (m_recoveryAttempts >= SystemConfig::Logic::APP_MAX_RECOVERY_ATTEMPTS)
    {
        Logger::error("APP", "Max recovery attempts reached. Moving to REBOOTING.");
        m_stateMachine.transitionTo(AppState::REBOOTING);
    }
    else
    {
        Logger::error("APP", "Attempting soft recovery...");
        m_stateMachine.transitionTo(AppState::RECOVERING);
    }
}

/**
 * @brief Attempts to recover the system by resetting peripherals.
 */
void Application::handleRecoveringState()
{
    m_display.setStatusHeader("RECOVERY");
    m_display.showBigText("RECOVERING");
    m_recoveryAttempts++;

    Logger::info("APP", "Recovery Attempt: " + String(m_recoveryAttempts));

    // Reset only the external peripherals, not the main MCU
    m_gsm.performHardReset();
    delay(SystemConfig::Timing::SYSTEM_REBOOT_DELAY);

    m_stateMachine.transitionTo(AppState::INITIALIZING);
}

/**
 * @brief Performs a hard system reboot when all recovery options fail.
 */
void Application::handleRebootingState()
{
    m_display.setStatusHeader("REBOOT");
    m_display.showBigText("REBOOTING");

    Logger::error("APP", "Executing ESP.restart() now!");

    // Allow time for the display and UART logger to flush
    delay(SystemConfig::Timing::SYSTEM_REBOOT_DELAY);

    // The ONLY place in the entire State Machine where restart occurs
    ESP.restart();
}