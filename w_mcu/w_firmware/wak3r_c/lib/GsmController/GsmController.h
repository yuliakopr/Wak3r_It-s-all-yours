#ifndef GSM_CONTROLLER_H
#define GSM_CONTROLLER_H

#include <Arduino.h>
#include <SoftwareSerial.h>
#include "SystemTypes.h"
#include "SystemConfig.h"

class GsmController
{
private:
    const uint8_t m_pinRx;
    const uint8_t m_pinTx;
    const uint8_t m_pinReset;

    SoftwareSerial m_serial;

    // --- Health Check Variables ---
    unsigned long m_lastActivityTime;

    // --- Internal Helpers ---
    bool sendAtCommand(const String &cmd, const String &expectedResponse, unsigned long timeoutMs);
    void touchActivity();

    // --- Parsing Helpers ---
    String extractSender(const String &header);
    String extractTimestamp(const String &header);

public:
    GsmController();

    /**
     * @brief Initializes the GSM module in "Storage Mode".
     * Configures CNMI=2,1 to store SMS in SIM memory instead of streaming.
     */
    GsmInitResult initialize();

    /**
     * @brief Queries the SIM card for all unread messages.
     * Parses the AT+CMGL response and fills the provided batch.
     * Automatically deletes messages from SIM after reading to prevent overflow.
     */
    FetchResult fetchUnreadMessages(MessageBatch &batch);

    /**
     * @brief Deletes all messages from SIM storage (Read and Unread).
     */
    void deleteAllMessages();

    bool performPeriodicHealthCheck();
    void flushInputBuffer();
    void sendSms(const String &number, const String &text);
    void performHardReset();
    bool isNetworkRegistered();
    void listen();
};

#endif
