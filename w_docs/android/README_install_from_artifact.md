# Installing Android App from APK Distribution

The Wak3r Android application is distributed as an APK file via the project's GitHub repository.

This guide explains how to download the APK artifact and install it on your Android phone using the command line.

---

#### Download the APK from Wak3r GitHub Repository

1. In the browser, go to the Wak3r GitHub repository.

2. Click on **Actions** tab

3. Select the most recent successful workflow run (green checkmark ✓)

4. Scroll down to the **Artifacts** section at the bottom of the page

5. Download the APK artifact 

6. If the artifact is a ZIP file, extract it:
   
   ```sh
   unzip app-release.zip
   ```

7. You should now have the `app-release.apk` file

---

## Enable Developer Options and USB Debugging on Your Phone

1. On your Android phone, go to **Settings > About phone**.
2. Tap **Build number** 7 times to enable Developer Options.
3. Go to **Settings > System > Developer options** and enable **USB debugging**.

---

## Connect Your Phone to the Computer

**Dependencies:**

- Make sure you have `adb` (Android Debug Bridge) installed. On Ubuntu, install it with:
  
  ```sh
  sudo apt install android-tools-adb
  ```

- If you plan to download the APK from the command line, you may also need `wget` or `curl`:
  
  ```sh
  sudo apt install wget curl
  ```

- If your APK is provided as a zip file, install `unzip`:
  
  ```sh
  sudo apt install unzip
  ```
1. Use a USB cable to connect your phone.

2. Allow USB debugging when prompted on your phone.

3. Verify the connection by running:
   
   ```sh
   adb devices
   ```
   
   - Your device should appear in the list.

---

## Install the APK on Your Phone

1. In the terminal, navigate to the directory where you downloaded the APK.

2. Run the following command (replace `app-release.apk` with your APK filename if different):
   
   ```sh
   adb install -r app-release.apk
   ```
   
   - The `-r` flag allows re-installation if the app is already installed.

3. Wait for the installation to complete. You should see `Success` in the terminal.

---

## Open the App

- Find the app icon on your phone and launch it.

---

**Troubleshooting:**

- If `adb` is not found, install Android Platform Tools: `sudo apt install android-tools-adb` (Ubuntu) or download from the [Android developer site](https://developer.android.com/tools/releases/platform-tools).
- If the device does not appear, check the USB cable, try another port, or ensure drivers are installed (on Windows).