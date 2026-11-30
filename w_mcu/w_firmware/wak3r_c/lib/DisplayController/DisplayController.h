#ifndef DISPLAY_CONTROLLER_H
#define DISPLAY_CONTROLLER_H

#include <Arduino.h>
#include <Wire.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>
#include "SystemConfig.h"

class DisplayController
{
private:
    Adafruit_SSD1306 m_display;
    unsigned long m_lastUpdate;

    String m_topStatus;  // Yellow Area Text
    String m_mainText;   // Blue Area Big Text
    String m_logDetail1; // Blue Area Log Line 1 (Sender)
    String m_logDetail2; // Blue Area Log Line 2 (Command)

    bool m_showLogMode; // Toggle between Big Status and Log Details

public:
    DisplayController();
    void init();
    void showSplash();
    void update(); // Call in loop

    // Setters
    void setStatusHeader(String status);
    void showBigText(String text);           // Shows huge text (e.g., READY)
    void showLog(String sender, String cmd); // Shows details (e.g., incoming msg)
};

#endif