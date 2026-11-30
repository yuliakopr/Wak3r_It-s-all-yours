#include <Arduino.h>
#include "SystemConfig.h"
#include "SystemTypes.h"
#include "Application.h"
#include "GsmController.h"
#include "SecurityManager.h"
#include "HostController.h"
#include "DisplayController.h" // [NEW] Include Display Header
#include "Logger.h"

// ================================================================
// GLOBAL OBJECTS (Dependency Injection)
// ================================================================

GsmController gsm;
SecurityManager security;
HostController host;
DisplayController display;

// Inject dependencies including the new DisplayController
Application app(gsm, security, host, display);

// ================================================================
// ARDUINO SETUP
// ================================================================
void setup()
{
    Logger::init();
    Logger::info("MAIN", "WAKER SYSTEM BOOTING");

    // This will now initialize the Display as well (show splash screen)
    app.setup();

    Logger::info("MAIN", "SYSTEM READY");
}

// ================================================================
// ARDUINO LOOP
// ================================================================
void loop()
{
    app.run();
}