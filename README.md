# SBS Bluetooth Home Automation

Native Android application written in **Kotlin** with **Jetpack Compose** and **Material 3** to control a **4-channel relay module** wired to an Arduino board via an **HC-05 Bluetooth Classic (SPP)** module.

- **Package Name:** `in.sribstech.bluetoothhomeautomation`
- **Minimum SDK:** Android 6.0 (API 23)
- **Bluetooth Profile:** Bluetooth Classic Serial Port Profile (SPP)
- **SPP UUID:** `00001101-0000-1000-8000-00805F9B34FB`

---

## Features

- Dark IoT control dashboard with live animated Bluetooth socket status (`Disconnected`, `Connecting`, `Connected`, `Connection Failed`).
- Classic Bluetooth RFCOMM connection to already-paired HC-05 / HC-06 modules (no BLE, no scanning, no location permissions required).
- Automatic fallback from secure RFCOMM to insecure RFCOMM for broad HC-05 compatibility.
- Connection timeout handling, IOException recovery, Bluetooth-off detection, and unexpected ACL disconnection alerts.
- Four-channel relay control cards (`LED Bulb`, `Fan`, `Tube Light`, `Machine`) locked until Bluetooth is connected.
- Honest relay state display: starts at `UNKNOWN` after every connection/reconnection, shows `ON/OFF (Command Sent)` on successful socket write, and supports future Arduino `ACK:` / `OK:` hardware confirmation lines.
- Serialized command queue (`Mutex`) with newline framing and double-tap protection in `BluetoothCommandManager.kt`.
- Built-in **Serial Activity Log** sheet for inspecting live TX commands, RX Arduino responses, and socket events.
- Persists the last selected paired Bluetooth device MAC address via **Jetpack DataStore** (never auto-connects without user action).
- Safety safeguards: electrical safety notice, confirmation dialog before disconnecting, and safety confirmation dialog before activating the **Machine** channel (`CH 04`).

---

## Bluetooth Command Protocol

Every command is sent as **UTF-8 text terminated with a single newline (`\n`)**:

| Channel | Device | ON Command | OFF Command | Wire Format |
|---|---|---|---|---|
| 1 | LED Bulb | `LED_ON` | `LED_OFF` | `LED_ON\n` / `LED_OFF\n` |
| 2 | Fan | `FAN_ON` | `FAN_OFF` | `FAN_ON\n` / `FAN_OFF\n` |
| 3 | Tube Light | `TUBE_ON` | `TUBE_OFF` | `TUBE_ON\n` / `TUBE_OFF\n` |
| 4 | Machine | `MACHINE_ON` | `MACHINE_OFF` | `MACHINE_ON\n` / `MACHINE_OFF\n` |

All command strings are centralized in `RelayCommands` inside:
`app/src/main/java/in/sribstech/bluetoothhomeautomation/model/RelayState.kt`.

### Optional Future Hardware Acknowledgement

The app's background reader listens continuously for newline-terminated responses from the Arduino. If your Arduino sketch sends back:

```text
ACK:LED_ON
ACK:LED_OFF
OK:FAN_ON
OK:MACHINE_OFF
```

the corresponding relay card automatically upgrades its badge from **SENT** to **ACK (Hardware Confirmed)**.

---

## How to Pair an HC-05 Module

1. Power on your Arduino + HC-05 Bluetooth module (the HC-05 LED should blink rapidly).
2. Open **Android Settings → Bluetooth**.
3. Tap **Pair new device** and select **HC-05** (or **HC-06**).
4. Enter the default pairing PIN: **`1234`** (or **`0000`** on some modules).
5. Return to **SBS Bluetooth Home Automation**.

---

## How to Connect in the App

1. Open **SBS Bluetooth Home Automation**.
2. Tap **Connect Bluetooth**.
3. Grant the **Nearby devices** (`BLUETOOTH_CONNECT`) permission on Android 12+.
4. If Bluetooth is disabled, accept the system prompt to turn it on.
5. Select your paired **HC-05** module from the list (use **Refresh** if you just paired it).
6. Wait for the status indicator to turn green (**CONNECTED**).
7. All four relay cards unlock with initial state **UNKNOWN**. Press **ON** or **OFF** deliberately to transmit commands.
   - Pressing **ON** on **Machine (CH 04)** displays a safety confirmation dialog before sending `MACHINE_ON\n`.

---

## How to Open in Android Studio

1. Install the latest stable **Android Studio**.
2. Select **File → Open** and choose the root directory of this repository.
3. Let Gradle sync automatically (uses **JDK 17** and the included Gradle wrapper).
4. Connect an Android device with USB debugging enabled and click **Run ▶**.

---

## How to Build the APK Locally

From the project root:

```bash
chmod +x gradlew
./gradlew assembleDebug
```

The debug APK will be created at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## How to Upload to GitHub & Build APK with GitHub Actions

1. Create a new repository on GitHub.
2. Push this project to the `main` (or `master`) branch:

   ```bash
   git init
   git add .
   git commit -m "Initial commit: SBS Bluetooth Home Automation"
   git branch -M main
   git remote add origin https://github.com/<your-username>/<your-repo>.git
   git push -u origin main
   ```

3. Open your repository on GitHub and go to the **Actions** tab.
4. The **Build SBS Bluetooth Home Automation APK** workflow runs automatically on every push to `main`/`master`.
   - You can also trigger it manually anytime: click the workflow → **Run workflow**.
5. Once the workflow completes with a green checkmark, click the workflow run.
6. Under **Artifacts**, download **`SBS-Bluetooth-Home-Automation-APK`**.
7. Extract the ZIP to obtain `app-debug.apk` and install it on your Android phone.

> **Note:** The workflow automatically creates a standard debug keystore if `debug.keystore` is not committed to your repository, so no GitHub Secrets are required for debug APK builds.

---

## Safety Warning

Mains AC electrical wiring for relay modules can cause severe injury, fire, or death. Installation and enclosure of relay hardware must be performed by a **qualified electrician**. The app never auto-connects, never auto-starts appliances on launch, and always resets relay status to **UNKNOWN** after disconnection.
