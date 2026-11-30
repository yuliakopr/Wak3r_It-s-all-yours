# Build APK from CLI (Linux Instructions)

---

## Initial setup

#### Install prerequisites

```bash
# Install Java (JDK 17 is recommended)
sudo apt-get update
sudo apt-get install -y openjdk-17-jdk unzip
```

#### Install Android SDK (Command-line tools)

```bash
# Create SDK folder
mkdir -p $HOME/Android/Sdk
cd $HOME/Android/Sdk

# Download the "commandlinetools-linux.zip" from
# https://developer.android.com/studio#command-tools
# and unzip it:
unzip commandlinetools-linux.zip -d cmdline-tools
mv cmdline-tools/cmdline-tools cmdline-tools/latest
```

#### Set environment variables

Add this to the end of your `~/.bashrc` (or `~/.zshrc`):

```bash
export ANDROID_SDK_ROOT=$HOME/Android/Sdk
export PATH=$PATH:$ANDROID_SDK_ROOT/cmdline-tools/latest/bin:$ANDROID_SDK_ROOT/platform-tools
```

Reload your shell:

```bash
source ~/.bashrc
```

#### Install required SDK components

```bash
sdkmanager --sdk_root=$ANDROID_SDK_ROOT   "platform-tools"   "platforms;android-34"   "build-tools;34.0.0"

# Accept licenses
yes | sdkmanager --licenses
```

*(Adjust `android-34` and `build-tools;34.0.0` to match your project’s compileSdk / buildToolsVersion if different.)*

---

## Subsequent Builds

#### Build the APK

Go to your project folder (where `gradlew` is located):

```bash
cd Wak3r/
./gradlew clean assembleDebug
```

After a successful build, the APK will be created at:

```
app/build/outputs/apk/debug/app-debug.apk
```

#### Install APK on a device

If the connection is successful, you'll see a popup on your phone:

```
Allow USB debugging?
The computer's RSA key fingerprint is:
XX:XX:XX:...

☐ Always allow from this computer

[Cancel]  [OK]
```

Tap **OK** to authorize.

If no popup appears, verify the connection:

```bash
adb devices
```

You should see your device listed with status `device`:

```
List of devices attached
ABC123XYZ    device
```

If it shows `unauthorized`, check your phone for the authorization dialog.

Then install the APK:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
