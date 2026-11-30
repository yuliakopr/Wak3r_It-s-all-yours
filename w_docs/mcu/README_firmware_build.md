# Wak3r Arduino Framework Build Instructions (PlatformIO)

This guide shows how to build and upload the Wak3r arduino framework firmware using **PlatformIO**, either from the command line or using VS Code.

## Firmware State Machine

The firmware's control flow is implemented as a state machine (see `lib/StateMachine`):

![Wak3r firmware state machine](wak3r_state_machine_diagram.jpg)

## Prerequisites

### Python 3

PlatformIO requires Python 3.6 or newer.

**Check if Python is installed:**

```bash
python3 --version
```

**Install Python if needed:**

```bash
# Ubuntu/Debian
sudo apt update
sudo apt install python3 python3-pip

# Check installation
python3 --version
pip3 --version
```

## Method 1: Command Line (CLI)

### 1. Install PlatformIO CLI

```bash
# Install via pip (recommended)
pip3 install --user platformio

# Add to PATH if needed
echo 'export PATH=$PATH:~/.local/bin' >> ~/.bashrc
source ~/.bashrc

# Verify installation
pio --version
```

### 2. Navigate to Project Directory

```bash
cd /path/to/w_mcu/w_firmware/wak3r_c
```

### 3. Configure the Firmware

Open `include/SystemConfig.h` in your preferred text editor and adjust the configuration:

```bash
# Using nano
nano include/SystemConfig.h

# Using vim
vim include/SystemConfig.h

# Using VS Code (without PlatformIO extension)
code include/SystemConfig.h
```

**Key configuration options to change:**

```cpp
// Security (namespace SystemConfig::Security)
constexpr const char *SYSTEM_PIN = "waker"; // CHANGE THIS to your own PIN

// Authorized phone numbers - add your authorized numbers here
const char *const AUTHORIZED_NUMBERS[] = {
    "+43........",
    // Add more numbers as needed
};

// SMS commands (namespace SystemConfig::Commands)
constexpr const char *CMD_ON = "ON";
constexpr const char *CMD_OFF = "OFF";
constexpr const char *CMD_STATUS = "ST";

// Response messages (namespace SystemConfig::Response)
constexpr const char *ALREADY_ON = "Already ON";
constexpr const char *ALREADY_OFF = "Already OFF";
```

Each SMS must be sent as `<COMMAND> <PIN>` (e.g. `ON waker`) — messages that don't come from an authorized number or don't carry the correct PIN are ignored.

**Save and close the file** (Ctrl+X in nano, :wq in vim).

### 4. Build the Firmware

```bash
pio run
```

This will:
- Download the ESP8266 platform and toolchain (first time only)
- Install required libraries (Adafruit SSD1306, Adafruit GFX, Adafruit BusIO)
- Compile the firmware

### 5. Find Your ESP8266 Board

```bash
# List connected devices
pio device list

# You should see something like:
# /dev/ttyUSB0
# Description: USB2.0-Serial
```

**Common serial ports:**
- `/dev/ttyUSB0` (most NodeMCU boards on Linux)
- `/dev/ttyACM0` (some boards)
- `COM3`, `COM4`, etc. (Windows)

**Fix permission issues (Linux):**

```bash
# Add your user to the dialout group
sudo usermod -a -G dialout $USER

# Log out and back in for changes to take effect
# Or temporarily:
sudo chmod 666 /dev/ttyUSB0
```

### 6. Upload to Board

```bash
# Auto-detect port and upload
pio run --target upload

# Or specify port explicitly
pio run --target upload --upload-port /dev/ttyUSB0
```

### 7. Monitor Serial Output

```bash
# Open serial monitor (115200 baud)
pio device monitor

# Exit monitor: Ctrl+C
```

## Method 2: Visual Studio Code (Recommended)

### 1. Install VS Code

Download and install from [https://code.visualstudio.com/](https://code.visualstudio.com/)

```bash
# Ubuntu/Debian - download .deb package and install:
sudo dpkg -i code_*.deb
sudo apt-get install -f
```

### 2. Install PlatformIO Extension

1. Open VS Code
2. Click on the **Extensions** icon in the left sidebar (or press `Ctrl+Shift+X`)
3. Search for **"PlatformIO IDE"**
4. Click **Install** on the extension by PlatformIO
5. Wait for installation to complete (may take a few minutes)
6. **Reload** VS Code when prompted

**Alternative: Install from command line**

```bash
code --install-extension platformio.platformio-ide
```

### 3. Open the Project

1. In VS Code, go to **File → Open Folder** (or press `Ctrl+K Ctrl+O`)
2. Navigate to and select the `wak3r` folder:
   ```
   /path/to/w_mcu/w_firmware/wak3r_c
   ```
3. Click **Open**

PlatformIO will automatically detect the `platformio.ini` file and initialize the project.

**Wait for PlatformIO to initialize** - you'll see a progress indicator in the bottom status bar. This may take a few minutes on first open as it downloads the ESP8266 platform and libraries.

### 4. Configure the Firmware

1. In VS Code's file explorer (left sidebar), navigate to:
   ```
   include/SystemConfig.h
   ```
2. Click to open the file
3. Edit the configuration values (see the [Configure the Firmware](#3-configure-the-firmware) section above for the fields to change)
4. **Save the file** (`Ctrl+S`)

### 5. Connect Your ESP8266 Board

1. Connect the ESP8266 board via USB
2. Wait for the system to recognize it

### 6. Build and Upload

You have several options:

#### Option A: Using PlatformIO Toolbar (Easiest)

Look for the **PlatformIO toolbar** at the bottom of VS Code:

1. Click the **✓ (checkmark)** icon to **Build**
2. Click the **→ (arrow)** icon to **Upload**
3. Click the **🔌 (plug)** icon to **Serial Monitor**

#### Option B: Using Command Palette

1. Press `Ctrl+Shift+P` to open Command Palette
2. Type and select:
   - `PlatformIO: Build` to compile
   - `PlatformIO: Upload` to upload
   - `PlatformIO: Serial Monitor` to monitor
  
  ---

The serial monitor will open in a new terminal tab showing real-time output from the ESP8266 (115200 baud).

---

## Troubleshooting

### CLI: Permission Denied on Serial Port

```bash
# Add user to dialout group
sudo usermod -a -G dialout $USER
# Log out and back in

# Or temporarily:
sudo chmod 666 /dev/ttyUSB0
```

### CLI: Command 'pio' Not Found

```bash
# Add to PATH
echo 'export PATH=$PATH:~/.local/bin' >> ~/.bashrc
source ~/.bashrc

# Or use full path
~/.local/bin/pio --version
```

### VS Code: PlatformIO Extension Not Loading

1. Check Python is installed: `python3 --version`
2. Restart VS Code
3. Check OUTPUT panel → PlatformIO for error messages
4. Try reinstalling the extension

### VS Code: Upload Port Not Found

1. Check device is connected: `pio device list`
2. Manually select port:
   - Open `platformio.ini`
   - Add: `upload_port = /dev/ttyUSB0`
3. Check USB cable (must support data, not just power)

### Build Errors: Libraries Not Found

```bash
# Clean and rebuild
pio run --target clean
pio run

# In VS Code: use Clean button in PlatformIO toolbar
```

### Upload Fails: "espcomm_sync failed"

1. Hold **FLASH/BOOT** button while uploading (some boards)
2. Press **RESET** button after starting upload
3. Try slower upload speed in `platformio.ini`:
   ```ini
   upload_speed = 115200
   ```
4. Close serial monitor before uploading

### Board Not Detected (Linux)

```bash
# Check if CH340 driver is loaded
lsusb | grep -i ch340
dmesg | grep tty

# If not found, install driver:
sudo apt install linux-headers-$(uname -r)
sudo modprobe ch341
```
