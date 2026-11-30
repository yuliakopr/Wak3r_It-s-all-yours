#include "DisplayController.h"

DisplayController::DisplayController()
    : m_display(SystemConfig::Display::SCREEN_WIDTH, SystemConfig::Display::SCREEN_HEIGHT, &Wire, SystemConfig::Display::OLED_RESET), m_lastUpdate(0), m_topStatus("BOOT"), m_mainText("INIT..."), m_logDetail1(""), m_logDetail2(""), m_showLogMode(false)
{
}

void DisplayController::init()
{
    Wire.begin(SystemConfig::Pins::DISP_SDA, SystemConfig::Pins::DISP_SCL);
    if (!m_display.begin(SSD1306_SWITCHCAPVCC, SystemConfig::Display::SCREEN_ADDRESS))
    {
        return;
    }
    m_display.clearDisplay();
    m_display.display();
}

void DisplayController::showSplash()
{
    m_display.clearDisplay();
    m_display.setTextColor(SSD1306_WHITE);
    m_display.setTextSize(2);
    m_display.setCursor(10, 20);
    m_display.println(F("WAKER"));
    m_display.setTextSize(1);
    m_display.setCursor(35, 40);
    m_display.println(F("SYSTEM"));
    m_display.display();
}

void DisplayController::update()
{
    if (millis() - m_lastUpdate < SystemConfig::Timing::DISPLAY_REFRESH_RATE)
        return;
    m_lastUpdate = millis();

    m_display.clearDisplay();

    // --- YELLOW HEADER (Top 16px) ---
    m_display.setTextSize(1);
    m_display.setCursor(0, 4);
    m_display.print(F("STATUS: "));
    m_display.print(m_topStatus);

    m_display.drawLine(0, 15, 128, 15, SSD1306_WHITE);

    // --- BLUE BODY ---
    if (m_showLogMode)
    {
        // Show Message Details
        m_display.setCursor(0, 20);
        m_display.println(F("New Message:"));
        m_display.setCursor(0, 35);
        m_display.print(F("From: "));
        m_display.println(m_logDetail1); // Sender
        m_display.setCursor(0, 45);
        m_display.print(F("Cmd:  "));
        m_display.println(m_logDetail2); // Command
    }
    else
    {
        // Show Big Status
        m_display.setTextSize(2);
        // Center text roughly
        int x = (SystemConfig::Display::SCREEN_WIDTH - (m_mainText.length() * SystemConfig::Display::CHAR_WIDTH_SIZE_2)) / 2;
        if (x < 0)
            x = 0;
        m_display.setCursor(x, 35);
        m_display.println(m_mainText);
    }

    m_display.display();
}

void DisplayController::setStatusHeader(String status)
{
    m_topStatus = status;
}

void DisplayController::showBigText(String text)
{
    m_mainText = text;
    m_showLogMode = false; // Switch to Big Text Mode
}

void DisplayController::showLog(String sender, String cmd)
{
    m_logDetail1 = sender;
    m_logDetail2 = cmd;
    m_showLogMode = true; // Switch to Log Mode
}