# Infrastructure Setup and Security Configuration

## 1.Introduction

The Wak3r platform relies on a hardened Raspberry Pi infrastructure to provide secure on-demand remote access.

This document describes the infrastructure setup and security configuration of the Wak3r platform deployed on a Raspberry Pi system.

It provides instructions on how to do the following:

#### 1. Installing and preparing the Raspberry Pi OS
   * [SD Card Preparation](#31-sd-card-preparation)
   * [Initial Boot and LAN Verification](#32-initial-boot-and-lan-verification)

#### 2. Establishing secure SSH access
   * [SSH Access Configuration](#41-ssh-access-configuration)
     * [Laptop SSH Key (Optional)](#411-laptop-ssh-key-optional)
     * [Android (ConnectBot) SSH Key](#412-android-connectbot-ssh-key)
   * [Disable Password Authentication](#42-disable-password-authentication)
   * [Disable Root Login](#43-disable-root-login)

#### 3. Hardening the system against unauthorized access
   * [Firewall Configuration (Optional)](#44-firewall-configuration-optional)
   * [Fail2Ban Configuration (Optional)](#45-fail2ban-configuration-optional)
   * [Automatic Security Updates (Optional)](#46-automatic-security-updates-optional)
   * [Additional Hardening (Optional)](#47-additional-hardening-optional)


#### 4. Deploying Wak3r-related services
   * [Tailscale Installation](#51-tailscale-installation)
   * [ConnectBot SSH Client Configuration](#52-connectbot-ssh-client-configuration)
   * [Heartbeat Service Configuration](#53-heartbeat-service-configuration)
   * [Serial Listener Service Configuration](#54-serial-listener-service-configuration)
   * [Auto Shutdown Mechanism (Optional)](#55-auto-shutdown-mechanism-optional)

The objective is not only to make the Raspberry Pi operational, but to ensure that it follows secure-by-design principles and minimal exposure architecture.


## 2. Prerequisites

This section defines the hardware and software environment required for the setup described in this document.

* Raspberry Pi 5 (primary tested platform)

* SD card (minimum 8GB)

* SD card reader (internal or external)

* Linux (Ubuntu or Fedora recommended)

The procedures described in this document were tested on a Raspberry Pi 5 running Raspberry Pi OS (64-bit). Other Raspberry Pi models (e.g., Raspberry Pi 4) are expected to function similarly; however, compatibility was not explicitly validated within the scope of this project.

Other Linux distributions may also be used on the workstation side, but additional dependencies may need to be installed manually.


## 3. Raspberry Pi OS Setup

This section describes the preparation of the Raspberry Pi operating system and the establishment of initial network connectivity.

The goal is to produce a functional and reachable system within the local network, which will then be hardened in the following chapter.

File transfer commands (scp) are executed from the local workstation, while configuration steps are executed directly on the Raspberry Pi unless otherwise stated.

### 3.1 SD Card Preparation
To prepare SD card install the Pi OS as follows:


1. Insert the SD card into the SD card reader.

2. Install Raspberry Pi Imager (if not already installed):
    
      ```
      sudo snap install rpi-imager
      ```

3. Launch Raspberry Pi Imager:
      ```
      rpi-imager
      ```
      
4. Select Device:
   * Raspberry Pi 5
   
5. Select Operating System:
   * Raspberry Pi OS (64-bit)
   
6. Select Storage:
   * Select the inserted SD card
   
7. Open **Edit settings** (OS Customisation):
   
   Under **General**:

   * **Set hostname** --> any
   * **Set username and password** --> this will be your password and username for entering OS on Pi directly (sudo user)
   * **Configure wireless LAN** --> your WIFI name (SSID) and password (if your WiFI is hidden check 'hidden SSID')

   Under **Services**:
          
   * **Enable SSH** (Use password authentication):
   
8. Click **Save** and **Confirm** when prompted.
       
9. Click **Write** and wait until the flashing process completes.
   
10. Eject the SD card after flashing is complete.
   

### 3.2 Initial Boot and LAN Verification

After preparing the SD card and installing the operating system, the next step is to verify that the Raspberry Pi boots successfully, connects to the local network, and can be accessed via SSH from another device in the same LAN.

1. Insert the prepared SD card into the Raspberry Pi.
2. Power on the Raspberry Pi.
3. Wait until the system finishes booting.
4. Log in to your router’s web interface (via its local IP address in your browser) and open the list of connected devices.
5. Identify the Raspberry Pi in the device list and note its assigned IP address.
6. Use this IP address to connect to the Raspberry Pi from another device within the same LAN.

**Connect to your Pi via SSH and update the system**:

1. From a device within the same LAN, connect to the Raspberry Pi:
   ```
   ssh <username>@<raspberry_pi_ip>
   ```
2. When prompted, enter the password configured during OS installation.
3. Update the system packages:
   ```
   sudo apt update
   sudo apt upgrade -y
   ```
4. Verify basic system information:
   ```
   whoami
   hostname
   cat /etc/os-release
   date
   ```

***Note:***
At this stage, the Raspberry Pi is operational and accessible via SSH using password authentication.



## 4. System Hardening

In this section you will establish SSH to the Pi via *Laptop SSH* and *Android SSH Key* acceses. 

* *Android SSH Key* will be directly used by Wak3r to establish the connection to the Pi from your Android device.

* *Laptop SSH Key* access serves for administration purposes and can be used when
 the mobile device with Wak3r is lost.  The public key associated with the lost device can then be removed from the Raspberry Pi and replaced.

⚠️ Follow the steps in the given order. Do not skip verification steps. Improper ordering may result in permanent loss of SSH access.

⚠️ Important  

All files located in `/home/<username>` must be edited **without `sudo`**.  

Using `sudo` inside the home directory may change file ownership and break SSH login. 

If `chmod` requires `sudo`, the file ownership is already wrong.


### 4.1 SSH Access Configuration

Each device that will be used to access the Raspberry Pi via SSH must have its own SSH key pair.

Password authentication is still enabled during this phase.
At least one working administrative key must be verified before disabling password login.

#### 4.1.1 Laptop SSH Key (Optional)
This key is used for system setup, maintenance, and recovery.

#### 1.  Generate SSH key on the laptop 

1. Create a new key:
   ```
   ssh-keygen -t ed25519
   ```

2. Press Enter to accept the default file location

#### 2. Copy the public key to the Raspberry Pi

1. Display the public SSH key on your laptop:
   ```
   cat ~/.ssh/id_ed25519.pub
   ```
   The output is a single long line beginning with:```ssh-ed25519 ...```

2. Copy the entire line.
3. Log in to the Raspberry Pi using password authentication:
   ```
   ssh <username>@<raspberry_pi_ip>
   ```
4. Ensure the SSH directory exists:
   ```
   mkdir -p ~/.ssh
   chmod 700 ~/.ssh
   ```

5. Open the authorized keys file:

   ```
   nano ~/.ssh/authorized_keys
   ```
   If the file does not exist, it will be created automatically. 

6. Paste the copied public key on a new line.

   ⚠️ The key must remain on a single line and must not be modified.

7. Save and exit.
8. Set correct permissions on the authorized keys:
   ```
   chmod 600 ~/.ssh/authorized_keys
   ```
   This ensures that only your user can read or modify the file.

9. Verify the key is installed:
   ```
   cat ~/.ssh/authorized_keys
   ```
   You should see the public key you pasted.

#### 3. Verify key-based login from the laptop 

1. On your laptop, open a new terminal window (Do not close any existing SSH sessions.)

2. Connect to the Raspberry Pi normally. Login must succeed without requesting a password.: 
``` ssh <username>@<pi_ip>```


### 4.1.2 Android (ConnectBot) SSH Key

This key is used for operational SSH access from the Android device via ConnectBot.

#### 1.Generate SSH key in ConnectBot

On the Android device:

1. Install ConnectBot from the Google Play Store (if not already installed).

1. Open ConnectBot.

1. Open the menu and select Manage Pubkeys.

1. Press + to add a new key.

1. Select key type: Ed25519 (recommended).

1. Assign a nickname (e.g. wak3r-android).

1. Enable **Load key on start**.
1. Press **Generate** and follow the on-screen instructions.


After creation, the key appears in **Manage Pubkeys**.

The public key begins with: ```ssh-ed25519```

#### 2. Copy the public key to the Raspberry Pi

1. In ConnectBot, open **Manage Pubkeys**.

2. Select the generated key.

3. Choose **Copy public key**.

   (The copied text is a single long line.)

4. Connect to the Raspberry Pi using password authentication.

4. Inside the ConnectBot SSH session on the Raspberry Pi open the authorized keys file:
   ```
   nano ~/.ssh/authorized_keys
   ```
   If the file does not exist, it will be created automatically.

5. Paste the copied public key on a new line.

   ⚠️ The key must remain on a single line and must not be modified.

5. Save and exit.
6. Ensure correct permissions:
   ```
   chmod 600 ~/.ssh/authorized_keys
   ```
7. Verify installation:
   ```
   cat ~/.ssh/authorized_keys
   ```
The newly pasted public key must be visible.

#### 3. Verify key-based login

1. Disconnect from the current SSH session.

1. Reconnect using the existing ConnectBot host entry.

1. Ensure the generated key is selected for authentication.

Login must succeed without requesting a password.


It is sufficient if at least one client device can authenticate using SSH keys.

⚠️ If key-based login fails on all devices, do not continue.


### 4.2 Disable Password Authentication

This step removes password-based SSH access after key-based login has been verified.

### Update the SSH server configuration

1. On the Raspberry Pi, open the SSH configuration file:
   ```
   sudo nano /etc/ssh/sshd_config
   ```
2. Scroll down and look for these lines:
   ```
   PasswordAuthentication
   PubkeyAuthentication
   ```
3. Ensure the following lines exist and are set exactly as follows:
   ```
   PasswordAuthentication no
   PubkeyAuthentication yes
   ```
4. Save and exit.
5. Restart the SSH service:
   ```
   sudo systemctl restart ssh
   ```
6. Open a new terminal and test:

   ``` 
   ssh <username>@<pi_ip>
   ```
### 4.3 Disable Root Login

This step prevents direct SSH access as the root user.
Administrative tasks must be performed using a normal user account with sudo.

**Update the SSH server configuration:**

1. On the Raspberry Pi, open the SSH configuration file:
   ```
   sudo nano /etc/ssh/sshd_config
   ```
2. Find the following line: ```PermitRootLogin...```

3. Replace with:
   ```
   PermitRootLogin no
   ```
   If the line is not present create it.

4. Save and exit.
5. Restart the SSH service:
   ```
   sudo systemctl restart ssh
   ```
6. Verify root login is disabled:
   ```
   ssh root@<pi_ip>
   ```

### 4.4 Firewall Configuration (Optional)

This section describes how to install and configure a basic firewall on the Raspberry Pi using UFW (Uncomplicated Firewall) and how to move SSH to a non-default port.

The user is assumed to be already logged into the Raspberry Pi via SSH.

1. Install firewall:

   ```
   sudo apt install ufw
   ```

2. Check its status:

   ```
   sudo ufw status
   ```
   It is normal when it says : 'Status: inactive' It means no firewall rules are active yet.

3. Open the SSH configuration file to change the port:

   ```
   sudo nano /etc/ssh/sshd_config
   ```
4. Find the following line
   ``` #Port 22 ```
5. Uncomment it and replace 22 with your chosen SSH port (example: 49152)

   The default SSH port (22) is commonly targeted by automated scans; using a non-standard port reduces exposure to opportunistic attacks.

6. Save and exit

7. Restart SSH service:

   ```
   sudo systemctl restart ssh
   ```
Since the SSH port has been changed, you must explicitly specify the port each time you connect to the Raspberry Pi via SSH.

8. Verify SSH access on the new port.Open a new terminal window and test the connection:

   ```
   ssh -p <ssh_port> <your_username>@<pi_ip>
   ```

9. Allow the new SSH port in the firewall:

   ```
   sudo ufw allow <ssh_port>/tcp
   ```

10. Enable the firewall:

    ```
    sudo ufw enable
    ```
    When prompted:

    ```'Command may disrupt existing ssh connections. Proceed with operation (y|n)?'``` Type y and press Enter.
 
    Example output:``` 'Firewall is active and enabled on system startup```


11. Check firewall status:
    ```
    sudo ufw status
    ```
    Ensure the SSH port is listed as ALLOWED.

12. Restart SSH (recommended):

    ```
    sudo systemctl restart ssh
    ```
13. Confirm SSH is not listening on port 22:
    ```
    sudo ss -tulpn | grep ssh
    ```
   You should see your configured SSH port.

14. To mitigate brute-force attacks, apply a rate-limit rule on the SSH port:

    ```
    sudo ufw limit <ssh_port>/tcp
    ```
    This allows normal SSH access while automatically throttling repeated connection attempts.


### 4.5 Fail2Ban Configuration (Optional)

This section describes how to install and configure Fail2Ban to protect the SSH service against brute-force login attempts.
The user is assumed to be already logged into the Raspberry Pi via SSH.

1. Install Fail2ban. On the Pi run:

   ```
   sudo apt install fail2ban -y
   ```
2. Check the Fail2Ban service status:
   ```
   sudo systemctl status fail2ban
   ```


3. Enable Fail2ban on system startup:
   ``` 
   sudo systemctl enable fail2ban
   ```
4. Create  a local override configuration file (⚠️ Do not edit jail.conf directly):
   ```
   sudo cp /etc/fail2ban/jail.conf /etc/fail2ban/jail.local
   ```
5. Open the local configuration file:
   ```
   sudo nano /etc/fail2ban/jail.local
   ```
6. Configure SSH protection

   Locate the [sshd] section and adjust it as follows:

   ```
   [sshd]
   enabled = true
   port = ssh
   logpath = %(sshd_log)s
   maxretry = 2
   findtime = 5m
   bantime = 20h
   ignoreip = 127.0.0.1/8 ::1

   ```
7. Save the file and exit.

8. Restart the Fail2ban service:
   ```
   sudo systemctl restart fail2ban
   ```
9. Verify that Fail2Ban started successfully:
   ```
   sudo journalctl -u fail2ban --no-pager | tail -50
   ```
   Ensure there are no error messages.

### Optional: Monitoring and maintenance 

This section is not required for basic setup.

#### View SSH jail status:

```
watch -n 1 sudo fail2ban-client status sshd
```
#### Unban an IP address:

```
sudo fail2ban-client set sshd unbanip <ipadd>

```

### 4.6 Automatic Security Updates (Optional)

This section configures the Raspberry Pi to automatically install security-related updates.
Automatic updates reduce exposure to known vulnerabilities and ensure the system remains secure over time without manual intervention.

The user is assumed to be already logged into the Raspberry Pi via SSH.

1. Install unattended-upgrades:
   ```
   sudo apt install unattended-upgrades -y
   ```
2. Enable unattended security updates:

   ```
   sudo dpkg-reconfigure unattended-upgrades
   ```
3. When prompted: ```Automatically download and install stable    updates? ``` click ```yes```.

   This enables automatic installation of security updates.

4. Verify unattended-upgrades configuration:
   ```
   sudo nano /etc/apt/apt.conf.d/50unattended-upgrades

   ```
5.  Ensure the following line is present and uncommented:
    ```
    "${distro_id}:${distro_codename}-security";
    ```
    or
    ```
    "origin=Debian,codename=${distro_codename},label=Debian-Security";
    ```

6. Save and exit.

### Verify automatic execution 

This ensures that unattended upgrades actually run automatically.

1. Open the auto-upgrades configuration file:

   ```
   sudo nano /etc/apt/apt.conf.d/20auto-upgrades
   ```

2. Ensure the following lines exist.They must be present and set to "1":

   ```
   APT::Periodic::Update-Package-Lists "1";
   APT::Periodic::Unattended-Upgrade "1";
   ```
3. Save and exit.

4. Check service status:

   ```
   systemctl status unattended-upgrades
   ```

### 4.7 Additional Hardening (Optional)

This section describes optional steps to further reduce the network attack surface of the Raspberry Pi.
These steps are recommended for security-sensitive deployments but are not required for basic Wak3r operation.

1. Disable **Avahi (mDNS)** if not required.

   Avahi enables local network service discovery (mDNS). It is not required for Wak3r.

   ```
   sudo systemctl stop avahi-daemon
   sudo systemctl disable avahi-daemon
   ```
2. Disable CUPS (printing service) if not required.
CUPS is a printing service and is not required for headless operation.

   ```
   sudo systemctl stop cups
   sudo systemctl disable cups
   ```
3. Disable RPCBind (port 111) if not required.
RPCBind is a legacy service and is not required for Wak3r.
   ```
   sudo systemctl stop rpcbind
   sudo systemctl disable rpcbind
   ```
4. Verify listening ports:
   ```
   ss -tulpn
   ```

## 5. Wak3r Tools Setup

This chapter describes the installation and configuration of Wak3r-specific runtime services.

For all the following sections the user is assumed to be already logged into the Raspberry Pi via SSH.

All commands below (unless explicitly stated) are executed on the Raspberry Pi. 


### 5.1 Tailscale Installation 

To install and setuo the Tailscale on the Pi do the following:


1. Create a Tailscale account using a web browser.

2. Install Tailscale on the Raspberry Pi:

   ``` 
   curl -fsSL https://tailscale.com/install.sh | sh
   ```
3. Authenticate and connect:
   ```
   sudo tailscale up
   ```
4. Open the authentication link displayed in the terminal and follow the instructions to approve the device.

5. Install the Tailscale app on the Android device (Google Play Store).
6. Log in using the created account and tap **Connect**.

7. Verify that both the Raspberry Pi and the Android device appear as connected in the Tailscale dashboard.

After completing these steps, the Tailscale app should display both devices (the Raspberry Pi and the mobile device) as connected.


### 5.2 ConnectBot SSH Client Configuration

To setup and configure the ConnectBot do the following:


1. Open ConnectBot and tap “+” to create a new connection.
2. Define the connection properties:

   * Protocol: ssh
   * Username: enter your Pi username 
   * Host: enter the Raspberry Pi IP address provided by Tailscale (Magic DNS)
   * Port: set the SSH port configured on your Raspberry Pi

2. Save the configuration.
3. Tap the created host entry to open the SSH session.


### 5.3 Heartbeat Service Configuration

The heartbeat periodically signals the MCU that the Raspberry Pi is running.


1. Copy the heartbeat script (scripts/heartbeat.sh) to Raspberry Pi. From your local machine run:

   ```
   scp <wak3r_repo_root>/w_infra/scripts/heartbeat.sh <username>@<pi_ip>:/home/<username>
   ```
   for example: 
   ```
   scp ./w_infra/scripts/heartbeat.sh yulia@192.168.0.10:/home/yulia
   ```
2. Make script executable. On the Raspberry Pi:

   ```
   chmod +x <path_to_heartbeat.sh>
   ```
3. Create systemd service:

   ```
   sudo nano /etc/systemd/system/heartbeat.service
   ```

4. Insert the following configuration:

   ```
   [Unit]
   Description=Heartbeat Signal for Wak3r MCU
   After=multi-user.target

   [Service]
   Type=simple
   ExecStart=<path_to_heartbeat.sh>
   Restart=always
   RestartSec=5
   User=<your_username>
   StandardOutput=journal
   StandardError=journal

   [Install]
   WantedBy=multi-user.target
   ```

5. Save the file and exit

6. Reload systemd services:
   ```
   sudo systemctl daemon-reload
   ```
7. Start the service:
   ```
   sudo systemctl start heartbeat.service
   ```
8. Enable on boot:
   ```
   sudo systemctl enable heartbeat.service
   ```

9. Verify status:

   ```
   sudo systemctl status heartbeat.service
   ```

### 5.4 Serial Listener Service Configuration

This service enables communication between the Raspberry Pi and the MCU via the serial interface.
It runs continuously in the background and automatically restarts if it crashes.



1. Copy the serial listener script to the Raspberry Pi. From your local machine, run:

   ```
   scp <wak3r_repo_root>/w_infra/scripts/serial_listener.sh <your_pi_username>@<pi_ip>:/home/<your_pi_username>
   ```
   Example:

   ```
   scp ./w_infra/scripts/serial_listener.sh yulia@192.168.0.1:/home/yulia
   ```
2. Make the script executable. On the Raspberry Pi:
   ```
   chmod +x /home/<your_username>/serial_listener.sh
   ```
3. Create the systemd service file:

   ```
   sudo nano /etc/systemd/system/serial-listener.service
   ```
4. Insert the following configuration:
   ```
   [Unit]
   Description=Serial Listener for MCU Communication
   After=network-online.target
   Wants=network-online.target

   [Service]
   Type=simple
   ExecStart=/home/<user_name>/serial_listener.sh
   Restart=always
   RestartSec=5
   User=<user_name>
   StandardOutput=journal
   StandardError=journal

   [Install]
   WantedBy=multi-user.target
   ```
5. Save and exit.

6. Reload systemd services:
   ```
   sudo systemctl daemon-reload
   ```
7. Start the service:
   ```
   sudo systemctl start serial-listener.service
   ```
8. Enable the service on system startup:
   ```
   sudo systemctl enable serial-listener.service
   ```
9. Verify Service Status:
   ```
   sudo systemctl status serial-listener.service
   ```
10. Check the sending and receiving of `info` data:

    1. Open one terminal, connect to the raspberry pi via ssh, and run 
   
       ```
       journalctl -u serial-listener.service -f
       ```

    2. Open another terminal, connect to the Raspberry Pi via SSH, and run 

       ```
       printf "info\n" > /dev/serial0
       ```
       Example output:
       ```
       Mar 02 16:35:29 raspberrypi serial-listener.sh[8703]: [2026-03-02 16:35:29] Received: 'info'
       Mar 02 16:35:29 raspberrypi serial-listener.sh[8718]: [2026-03-02 16:35:29] Sent: [2a02:8388:240:2180:fae4:d781:c688:a6fe , ts]
       Mar 02 16:35:30 raspberrypi serial-listener.sh[8730]: [2026-03-02 16:35:30] Received: '[2a02:8388:240:2180:fae4:d781:c688:a6fe , ts]'
       Mar 02 16:35:30 raspberrypi serial-listener.sh[8733]: [2026-03-02 16:35:30] Ignored: '[2a02:8388:240:2180:fae4:d781:c688:a6fe , ts]' (only 'info' is handled)

       ```

### 5.5 Auto Shutdown Mechanism (Optional)
This section configures the Raspberry Pi to automatically shut down of SSH inactivity.

1. Configure SSH inactivity timeout:

   ```
   sudo nano /etc/ssh/sshd_config
   ```
2. Add or modify this part:
   ```
   ClientAliveInterval 120
   ClientAliveCountMax 10
   ```
3. Restart SSH:
   ```
   sudo systemctl restart ssh
   ```

4. Copy the auto-shutdown script from repository. On your local maschine run:
   ```
   scp  -P <ssh_port> <wak3r_repo_root>/w_infra/scripts/auto_shutdown.sh <username>@<pi_ip>:/home/<username>
   ```
   Example:
   ```
   scp -P 46281 ./w_infra/scripts/auto_shutdown.sh yulia@192.0.0.10:/home/yulia
   ```
5. Ssh into the Raspberry Pi.

6. Move script to system location:
   ```
   sudo mv /home/<username>/auto_shutdown.sh /usr/local/bin/
   sudo chmod +x /usr/local/bin/auto_shutdown.sh
   ```
7. Create the service file:
   ```
   sudo nano /etc/systemd/system/auto-shutdown.service
   ```
8. In the file, enter the following:
   ```
   [Unit]
   Description=Auto Shutdown Service
   After=multi-user.target

   [Service]
   Type=oneshot
   ExecStart=/usr/local/bin/auto_shutdown.sh
   User=root
   ```
9.  Save and exit.
10. Create and enable systemd timer:
      ```
      sudo nano /etc/systemd/system/auto-shutdown.timer
      ```
11. Insert:
    ```
    [Unit]
    Description=Run Auto Shutdown every 5 minutes

    [Timer]
    OnBootSec=5min
    OnUnitActiveSec=5min
    Unit=auto-shutdown.service

    [Install]
    WantedBy=timers.target
    ```
11. Save and exit.
12. Reload systemd services and activate the timer:
    ```
    sudo systemctl daemon-reload
    sudo systemctl enable auto-shutdown.timer
    sudo systemctl start auto-shutdown.timer
    ```
13. Verify the timer is active:
    ```
    systemctl list-timers | grep auto
    ```

## 6. Troubleshooting

This section describes common operational issues and diagnostic steps for Wak3r infrastructure components.

All commands are executed on the Raspberry Pi unless stated otherwise.

### 6.1 Heartbeat Service

1. Check Service Status:
   ```
   sudo systemctl status heartbeat.service
   ```
2. Check Logs:
   ```
   journalctl -u heartbeat.service --no-pager
   ```

#### Verify the Following

* The script path in **ExecStart** is correct

* The script is executable:
   ```
   chmod +x /path/to/heartbeat.sh
   ```
* The correct user is defined in the service file

* The script does not exit immediately due to logic errors

### 6.2 Serial Listener Service

1. Check Service Status:
   ```
   sudo systemctl status serial-listener.service
   ```
2. Check Logs:
   ```
   journalctl -u serial-listener.service --no-pager
   ```
#### Verify the Following

* The script path in ExecStart matches the actual location

* The script is executable:
   ```
   chmod +x /home/<username>/serial_listener.sh
   ```
* The correct user is defined in the service file

* The serial device exists:

   ```
   ls /dev/serial*
   ```
* The user has permission to access the serial device

* The MCU is powered and connected

   
### 6.3 Auto Shutdown Mechanism

1. Check Service Status:
   ```
   sudo systemctl status auto-shutdown.service
   sudo systemctl status auto-shutdown.timer
   ```
2. Check Logs:
   ```
   journalctl -u auto-shutdown.service --no-pager
   ```
#### Verify the Following

   * The timer is enabled

   * The script path is correct

   * The script is executable:

   ```
   sudo chmod +x /usr/local/bin/auto_shutdown.sh
   ```
   * The shutdown logic does not falsely detect active sessions

### 6.4 SSH Issues

**Cannot Connect via SSH**:

1. Check if SSH service is running:

   ```
   sudo systemctl status ssh
   ```
2. Check listening ports:
   ```
   sudo ss -tulpn | grep ssh
   ```

**Port Issues**:

1. Ensure SSH is running on the configured port:

   ```
   sudo nano /etc/ssh/sshd_config
   ```
2. Verify:
   ```
   Port <your_port>
   ```
3. Restart:
   ```
   sudo systemctl restart ssh
   ```

**Key-Based Login Fails**:

1. Check permissions:
   ```
   ls -la ~/.ssh
   ```
   Correct permissions must be:

   `~/.ssh` → 700

   `authorized_keys` → 600

2. Fix permissions if needed:

   ```
   chmod 700 ~/.ssh
   chmod 600 ~/.ssh/authorized_keys
   ```

### 6.5 Tailscale Issues

1. Check Tailscale Status:
   ```
   sudo tailscale status
   ```
2. Restart Tailscale:
   ```
   sudo systemctl restart tailscaled
   ```
3. Reauthenticate:
   ```
   sudo tailscale logout
   sudo tailscale up
   ```
4. Check assigned Tailscale ip address:
   ```
   tailscale ip
   ```



