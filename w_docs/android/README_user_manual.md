# README_user_manual.md

# Wak3r Android App – User Manual

## Introduction

The Wak3r Android application enables users to remotely power on a Raspberry Pi and establish a secure connection to it.  
The system uses SMS-based triggering and provides multiple connection methods for remote access.

---

## Requirements

To use the Wak3r app, the following components are required:

- Wak3r Android APK (downloaded from the project GitHub repository)
- Tailscale (installed and configured)
- ConnectBot (installed)
- Android device with SMS capability
- Active SIM card with SMS support

---

## Installation

1. Download the APK from the Wak3r GitHub repository (Actions → latest successful run → Artifacts).
2. Transfer the APK to your Android device if needed.
3. Install the APK on your device.
4. Open the Wak3r app.

For detailed installation instructions (including ADB-based installation), refer to:
README_install_from_artifact.md

---

## Setup

Before using the app, the required settings must be configured.

Open the settings page and fill in the following fields:

- **Username**  
  SSH username for the Raspberry Pi.

- **SSH Port**  
  Port used for SSH connection.

- **Phone Number**  
  Target number in international format (e.g., +43…).

- **Hostname**  
  Target address used for SSH connection (e.g., Tailscale hostname or IPv6 address).

- **PIN**  
  Authentication value used for validating SMS commands.

After entering all values, press **Save**.

---

## Using the App

### Powering On the Raspberry Pi

1. Open the Wak3r app.
2. Press the **ON** button.
3. The app sends an SMS to the MCU.
4. The system processes the request and starts the Raspberry Pi.
5. A response SMS is received containing available connection types.
6. A selection dialog appears.

---

### Selecting Connection Type

The user can choose between available connection methods:

- **Tailscale**  
  The app opens Tailscale to establish a secure tunnel.  
  After that, ConnectBot is launched automatically.

- **IPv6**  
  The app directly opens ConnectBot using the configured hostname.

---

### Establishing SSH Connection

After selecting a connection type:

1. ConnectBot is opened automatically.
2. The saved SSH configuration is used (username, hostname, port).
3. A connection to the Raspberry Pi is established.

---

### Shutting Down the Raspberry Pi

The Raspberry Pi can be shut down in two ways:

- Using the **OFF** button in the app  
- Executing a shutdown command via SSH

---

## Troubleshooting

### SMS is not received

- Ensure that real SMS is used (not RCS or chat messages)
- Verify that the SIM card is active
- Check mobile signal availability
- When abroad: ensure roaming is enabled (SMS charges may apply)

---

### App crashes after installation or update

- Clear the app cache in Android settings
- Restart the app
- Reinstall the APK if necessary

---

### Connection does not work

- Ensure Tailscale is installed and connected
- Ensure ConnectBot is installed
- Verify that the hostname is correct
- Check SSH port configuration
- Verify username and PIN

---

### No response after pressing ON

- Verify that the phone number is correct
- Ensure correct international format
- Check PIN configuration
