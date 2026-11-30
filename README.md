# Wak3r

### Secure GSM-Triggered Remote Wake and Access Platform for Raspberry Pi

Wak3r is an open-source  remote power-on/off system for a Raspberry Pi controlled over SMS:

An Android app sends an SMS command to a SIM800L GSM module wired to an ESP8266 microcontroller. The MCU verifies the sender and PIN, then pulses the Pi's power button to turn it on or off. Once the Pi is up, the app helps you connect to it remotely over Tailscale or IPv6, then hands off to an SSH client.

This is useful for reaching a Raspberry Pi that is not always-on, typically a home server. 

## Authors & Contributions

Wak3r was developed as a diploma project (Diplomarbeit) at HTL Spengergasse (Vienna, Austria) in the academic year 2025/2026, under the supervision of Prof. Angela Stach and in cooperation with APA Tech.

### Yulia Kopr — Project Lead & System Architecture
- Project management and technical coordination
- System architecture and component integration
- Raspberry Pi infrastructure and Linux system administration
- Networking (Tailscale, IPv6, SSH)
- System hardening and security
- systemd services and automation
- CI/CD with GitHub Actions
- Android application UI/UX design
- Circuit design and hardware implementation (in collaboration with Eva Kopalova)
- Technical documentation

### Ramona Hattinger — Android Development
- Android application development
- User interface and application logic

### Didem Peker — Embedded Systems
- Microcontroller firmware development
- GSM module integration

### Additional Contributions

- Eva Kopalova — Circuit design and hardware implementation
  in collaboration with Yulia Kopr.

Copyright © 2025–2026 Yulia Kopr, Ramona Hattinger, Didem Peker.

## How it fits together

| Component | Path | What it does |
|---|---|---|
| MCU firmware & hardware | [w_mcu/](w_mcu/) | ESP8266 + SIM800L firmware and wiring source that receives SMS commands and toggles the Pi's power |
| Raspberry Pi infrastructure | [w_infra/](w_infra/) | Systemd services (heartbeat, serial listener, auto-shutdown) the Pi runs |
| Android app | [w_android/](w_android/) | Sends the SMS commands and connects you to the Pi (Tailscale/ConnectBot handoff) |

![System architecture](w_docs/infra/w_system_architecture_diagram.png)

---

## Setup

To set up the solution, go sequentially over the documentation as referenced below.

### Hardware and MCU Setup

First, set up the MCU with the SIM module which will be connected to the Raspberry Pi and flash the configured firmware to the MCU:

* To set up the hardware, follow instructions in [w_docs/mcu/README_hardware_setup.md](w_docs/mcu/README_hardware_setup.md).
* To configure and flash the firmware, follow instructions in [w_docs/mcu/README_firmware_build.md](w_docs/mcu/README_firmware_build.md).

### Raspberry Pi 

Once the hardware with firmware is ready and connected to the Raspberry Pi, prepare the Raspberry Pi: set up OS, harden SSH access, install Tailscale, and set up the services the MCU talks to:

See [w_docs/infra/README_infra_setup.md](w_docs/infra/README_infra_setup.md) for the full walkthrough — it covers OS installation, SSH key hardening, optional firewall/Fail2Ban setup, and installing the Wak3r-specific systemd services under `w_infra/scripts/`.

### Android App

Once you have flashed the firmware and prepared your Raspberry Pi, set up the Android application on your phone. Follow the instructions in [w_docs/android/README_install_from_artifact.md](w_docs/android/README_install_from_artifact.md).

### Test Setup

Use the Android app to power your Raspberry Pi on and off.

1. Tap **ON** in the app — it sends an SMS to the MCU, which powers on the Pi and replies with the available connection types.
2. Pick a connection method (Tailscale or IPv6) — the app opens Tailscale if needed, then hands off to ConnectBot for the SSH session.
3. When you're done, either use SSH to shut the Pi down, or tap **OFF** in the app to send the shutdown SMS.

For further details, refer to the documentation in the `w_docs/` directory.

## License
Wak3r is an open-source project licensed under the GNU General Public License v3.0 (GPL-3.0).

The license covers the original software components developed for Wak3r:

* Android application 

* MCU firmware

* Raspberry Pi infrastructure scripts and configuration files

When distributing modified versions, the corresponding source code must be made available under the applicable GPL-3.0 terms.

See the [LICENSE](LICENSE)  file for the complete license text.

## Branding and Visual Assets

The Wak3r name, logo, and slogan are reserved as project branding and are not licensed under GPL-3.0 for independent commercial branding or promotional use.

The original rights holders retain their applicable rights in these elements.

## Contact & Collaboration

For inquiries, feedback, or collaboration opportunities,
contact us at [wak3r_project@proton.me](mailto:wak3r_project@proton.me).
