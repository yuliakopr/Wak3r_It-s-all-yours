package com.wak3r.app.domain.usecases;

import com.wak3r.app.domain.SmsSendException;

/**
 * Orchestrates the "Wake Up Pi" workflow.
  * Current responsibility:
 * 1. Send SMS to MCU
  * The SMS response handling and channel selection are now handled by MainActivity.
 */
public final class WakeUpPiUseCase {

    private final SendSmsUseCase sendSmsUseCase;

    /**
     * Creates the use case for sending the wake-up SMS.
     *
     * @param sendSmsUseCase use case used to send ON SMS commands
     */
    public WakeUpPiUseCase(SendSmsUseCase sendSmsUseCase) {
        this.sendSmsUseCase = sendSmsUseCase;
    }

    /**
     * Executes the initial step: send SMS to MCU.
     */
    public void execute() throws SmsSendException {
        sendSmsUseCase.turnOnPi();
    }

}