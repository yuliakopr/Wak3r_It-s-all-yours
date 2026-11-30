# Hardware Configuration

This document outlines the hardware setup, component list, and wiring schematic for the ESP8266-based management system connected to a SIM800L module and a Raspberry Pi 5.

## Schematic

The full wiring schematic is maintained as a [KiCad](https://www.kicad.org/) project: [w_mcu/w_hardware/kicad-wak3r/](../../w_mcu/w_hardware/kicad-wak3r/) (open `kicad-waker.kicad_pro` in KiCad).

## Bill of Materials (BOM)

* **Microcontroller:** ESP8266 (NodeMCU/Wemos D1 Mini)
* **GSM Module:** SIM800L EVB Module
* **Target Device:** Raspberry Pi 5
* **Switching Component:** 2N2222A NPN Transistor
* **Indicators:** 
  * OLED display 128x64 (optional but recommended)
* **Resistors:**
    * 360Ω (x1) - For Transistor Base
* **Misc:** Jumper wires
* **Capacitor:** 100mF(3x)
* **Power**: 1x USB phone charger (5V, 2.5A+ recommended for SIM800L) with a USB breakout (Alternatively another power supply with exposed vcc and ground wires)
* **Wiring**:
  * Jumper wires (20-22 AWG recommended for ground connections)
  * Perfboard

## ESP Pin Usage 

**Raspberry Pi Communication:**
- **D4 (GPIO0)**: TX to Raspberry Pi (serial communication at 9600 baud)
- **D5 (GPIO2)**: RX from Raspberry Pi (also built-in LED, will blink on data)
- **D8 (GPIO15)**: Power button control via transistor
- **A0**: Heartbeat input from Raspberry Pi GPIO17

**SIM Module Communication:**
- **D3 (GPIO14)**: SIM800L reset control
- **D6 (GPIO12)**: RX on SIM800L (ESP8266 TX sends data)
- **D7 (GPIO13)**: TX to SIM800L (ESP8266 RX sends data)

**OLED Display (I2C):**
- **D1 (GPIO5)**: SCL (I2C clock)
- **D2 (GPIO4)**: SDA (I2C data)

### Raspberry Pi Serial Connections

The MCU communicates with the Raspberry Pi via serial connection at 9600 baud:

**On Raspberry Pi 5:**
- Enable UART: Edit `/boot/config.txt` and add `enable_uart=1`
- The hardware UART is available at `/dev/serial0` (links to `/dev/ttyAMA0`)
- **Connect:** RPi Pin 8 (GPIO14/TXD) → MCU D4 (RX)
- **Connect:** RPi Pin 10 (GPIO15/RXD) → MCU D3 (TX)
- **Connect:** RPi GND → MCU GND (common ground required)

## Important Notes and Findings

### Raspberry Pi Power Control Circuit Issue

**Transistor Requirement:**

While the Raspberry Pi GPIO pins operate at 3.3V (measured), the power on/off action did not function reliably when connecting the ESP8266 directly to the Raspberry Pi power button pins, even after introducing a pull-down resistor.

**Key Findings:**
- Direct connection between ESP8266 and Pi power button is unreliable
- Adding a pull-down resistor alone does not resolve the reliability issues
- A transistor is currently required for reliable operation

**Status:** The setup without a transistor requires further testing and research to determine the root cause and potential solutions. For now, the transistor-based circuit is the recommended and tested approach.

### Common Ground (CRITICAL)

**IMPORTANT**: All components (ESP8266, SIM800L, Raspberry Pi) must share a common ground using **star topology** with thick gauge wiring and in start topology (all connected directly to the psu ground)

**Recommended Ground Wiring:**
- **Wire gauge**: 20-22 AWG 
- **Topology**: Star configuration (all grounds meet at a single central point)
- **Why thick wire?**: The SIM800L draws significant current spikes (up to 2A) during transmission, which can cause voltage drops on inadequate ground connections: Poor ground connections will cause erratic behavior, especially during SIM module power spikes

**Why no voltage dividers?**
- ESP8266 operates at 3.3V logic
- SIM800L operates at 2.8V logic
- The voltage difference is small enough that they can communicate directly
- SIM800L's 2.8V output is safely read as HIGH by ESP8266
- ESP8266's 3.3V output is safely read as HIGH by SIM800L

**Why Two Rx pins on MCU**

The serial communication between MCU ESP8266 and SIM800L is separeted from communication between MCU ESP8266 and Raspberry PI: while these could share a common trace to MCU's RX, this setup would require crossing of wires which would make the PCB design more complex. Since we did not need other pins, we decided it was a better option to keep the PCB clean and cheap.

**SIM800L Power:**
- VCC: 5V from dedicated power supply (2A capable!)
- GND: Common ground (thick wire - 20-22 AWG)

### ESP8266 ↔ Raspberry Pi Power Control

The Raspberry Pi power button is triggered by connecting its JS pins (this is for Raspberry pi 5, on previous Raspberry Pi versions usually pins 5 and 6 or labeled PWR). We use a transistor to safely interface between ESP8266 and Raspberry Pi (see explanation below).

```
Raspberry Pi PWR+ -----> 2N2222 Collector
Raspberry Pi PWR- -----> 2N2222 Emitter --> Common GND
                         2N2222 Base <---- 360Ω resistor <---- ESP8266 GPIO15 (D8)
```

**Why we need the transistor:**
**Isolation**: Protects both in case of shortcurcuit, prevents false signals

### ESP8266 ↔ Raspberry Pi Serial Communication

**Important Notes:**
- See [../raspberry_pi/README_RASPBERRY.md](../raspberry_pi/README_RASPBERRY.md) for complete RPi setup

**OLED Display Connection:**
- VCC → 3.3V (NOT 5V!)
- GND → GND
- SCL → D1 (GPIO5)
- SDA → D2 (GPIO4)

**Heartbeat Connection:**
- Raspberry Pi GPIO17 → ESP8266 A0 (analog input)
- Raspberry Pi sends periodic pulses (every 2s) to indicate it's alive
- ESP8266 monitors for timeout (10 seconds)

### Power Supply

A PSU with 5V and at least 3amps is required for the circuit.

Raspberry Pi is powered by its own power supply.

**Important Power Supply Recommendations:**
- Ground wiring must use thick gauge wire (18-20 AWG minimum) in star topology

**Component Choice:**
- 2N2222 is a standard NPN transistor (alternatives: BC547, 2N3904, BC337)
- Can handle up to 40V Collector-Emitter voltage (RPi uses ~5V)
- Can switch up to 600mA (RPi power button draws < 1mA)
- Gain (hFE) typically 100-300
- **360Ω base resistor** provides ~7.2mA base current for full saturation
- Calculation: Ib = (3.3V - 0.7V) / 360Ω = 7.2mA
- With hFE=100, can switch up to 720mA collector current (far exceeds requirements)

## Power Consumption

| Component | Idle (Sleep) | Active (SMS/Calls) | Transmission Peaks |
|-----------|--------------|--------------------|--------------------|
| ESP8266 | **~1-2mA** (light sleep) | ~15-30mA | N/A |
| SIM800L | **~7-10mA** (AT+CSCLK=2 light sleep) | ~100-300mA | **Up to 2A** |
| **Total** | **~8-12mA** | **~115-330mA** | **~2A** |

**Important Power Notes:**
- **Typical idle consumption: ~8-12mA** (both ESP8266 and SIM800L in light sleep mode)
- **Active consumption during SMS: ~115-330mA** (brief, only when processing commands)
- SIM800L uses light sleep mode (`AT+CSCLK=2`) for optimal balance between power consumption and responsiveness
- Deep sleep mode (`AT+CSCLK=1`) reduces SIM800L to ~1-2mA but may cause reliability issues with periodic checks
- SIM800L requires a power supply capable of delivering **2A peak current** during GSM transmission bursts
- These transmission peaks are brief (milliseconds) but essential for proper operation
- Insufficient power supply will cause the SIM800L to reset or malfunction
- USB phone chargers rated at 2A or higher are recommended
