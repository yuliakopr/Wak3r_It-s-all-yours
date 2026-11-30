#include "StateMachine.h"

// ================================================================
// CONSTRUCTOR
// ================================================================
StateMachine::StateMachine()
    : m_currentState(AppState::INITIALIZING), m_stateStartTime(0), m_overrideTimeout(0)
{
}

// ================================================================
// CORE FUNCTIONS
// ================================================================
void StateMachine::transitionTo(AppState newState, unsigned long overrideTimeout)
{
    m_currentState = newState;
    m_stateStartTime = millis();
    m_overrideTimeout = overrideTimeout;
}

AppState StateMachine::getCurrentState() const
{
    return m_currentState;
}

unsigned long StateMachine::getTimeInState() const
{
    return millis() - m_stateStartTime;
}

bool StateMachine::isTimedOut()
{
    unsigned long limit = (m_overrideTimeout > 0) ? m_overrideTimeout : getTimeoutLimitFor(m_currentState);

    // If limit is 0, it means this state has NO timeout (e.g., READY, BRICK)
    if (limit == 0)
    {
        return false;
    }

    // Check if elapsed time exceeds the limit
    if (getTimeInState() > limit)
    {
        return true;
    }

    return false;
}

// ================================================================
// CONFIG MAPPING
// ================================================================
unsigned long StateMachine::getTimeoutLimitFor(AppState state)
{
    using namespace SystemConfig::Timing;

    switch (state)
    {
    case AppState::INITIALIZING:
        return MAX_TIME_INIT;
    case AppState::DECIDING:
        return MAX_TIME_DECISION;
    case AppState::EXECUTING:
        return MAX_TIME_EXECUTING;
    case AppState::RESPONDING:
        return MAX_TIME_RESPOND;
    case AppState::CHECKING:
        return MAX_TIME_VERIFY;

    // Error handling states also have limits to trigger Hard Reset
    case AppState::FAILING:
        return MAX_TIME_ERROR;
    case AppState::RECOVERING:
        return MAX_TIME_RECOVERY;

    // Waiting States (Duration acts as a "timeout" for logic flow)
    // If we stay longer than this, logic should have moved us.
    // If it didn't, it's a bug -> Timeout.
    case AppState::COOLING:
        return DURATION_COOLDOWN + TIMEOUT_BUFFER_COOLDOWN;
    case AppState::LOCKING:
        return DURATION_LOCKDOWN + TIMEOUT_BUFFER_LOCKDOWN;

    // Infinite States
    case AppState::POLLING:
        return MAX_TIME_READY; // 0
    case AppState::TERMINATING:
        return MAX_TIME_BRICK; // 0
    case AppState::REBOOTING:
        return MAX_TIME_REBOOT;

    default:
        return TIMEOUT_FALLBACK; // Default safety net (1 min)
    }
}