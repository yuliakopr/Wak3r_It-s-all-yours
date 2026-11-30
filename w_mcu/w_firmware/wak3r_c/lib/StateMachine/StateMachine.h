#ifndef STATE_MACHINE_H
#define STATE_MACHINE_H

#include <Arduino.h>
#include "SystemTypes.h"
#include "SystemConfig.h"

class StateMachine
{
private:
    AppState m_currentState;
    unsigned long m_stateStartTime;
    unsigned long m_overrideTimeout;

    // Helper: Returns the max allowed time for the current state from Config
    unsigned long getTimeoutLimitFor(AppState state);

public:
    StateMachine();

    // Transitions to a new state and resets the timer.
    // Pass overrideTimeout > 0 to use a custom duration instead of the config default.
    void transitionTo(AppState newState, unsigned long overrideTimeout = 0);

    // Returns the current active state
    AppState getCurrentState() const;

    // Returns how many milliseconds we have been in the current state
    unsigned long getTimeInState() const;

    // Checks if the current state has exceeded its defined time limit.
    // Returns TRUE if timeout occurred (Logic Error or Stuck).
    bool isTimedOut();
};

#endif