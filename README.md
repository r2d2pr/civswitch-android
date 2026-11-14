# CivSwitch Android

A dedicated Android application designed to completely replace the **Raspberry Pi Pico** microcontroller in the [Gezine/CivSwitch](https://github.com/Gezine/CivSwitch) exploit toolchain for the Nintendo Switch / Switch 2.

Built specifically for rooted Android devices (such as the **Samsung Galaxy Tab S7 (SM-T870)** running **LineageOS** with Qualcomm Snapdragon 865+ / `dwc3` UDC controller).

---

## Features

- **Pico Replacement (USB HID Emulation):**
  - Connects directly to the Switch or Switch dock via a standard USB-C cable.
  - Emulates a composite USB device:
    - **HORI Pokken Controller** (USB Gamepad `0x0F0D:0x0092`, button `A` mask `0x0004`)
    - **Standard Boot Keyboard** (HID scancode typing, Shift modifier, repeated-key gap handling)
  - Automates typing the full 87-line chat-XSS exploit payload (`core.js`) into the Civilization VII multiplayer chat.
- **Pre-flight Checklist & Safety:**
  - Automated root status detection.
  - Interactive verification checklist (English US language, 90DNS, chat lobby navigation, USB-C connection).
  - Emergency **STOP & RESTORE USB** button to immediately unbind the gadget and restore normal tablet USB functionality and SELinux state.
- **Two-Line Test Mode:**
  - Allows verifying that the Switch recognizes the emulated controller and keyboard, opens the chat box, and types text without waiting 15 minutes.
- **Live Macro Dashboard:**
  - Progress bar and batch counter (`Batch 34 of 87`).
  - Estimated time remaining (ETA countdown from ~15 minutes).
  - Live character and line preview.
  - Real-time scrolling terminal log.
  - Keeps the tablet screen awake (`FLAG_KEEP_SCREEN_ON`) throughout the run.
- **Wi-Fi Persistence Installer & Remote JS Client (TCP :9026):**
  - Once the chat payload executes, the Switch launches the Remote JS Loader on TCP port `9026`.
  - The app connects over your local Wi-Fi to upload the bundled `save_template.bin` and splice `XSTRIG.Civ7Save` into the single-player saves.
  - **Once installed, you never need the tablet, Pico, or USB cable again!** Every reboot: simply open Civilization VII and choose **Load Game**.
  - Includes a custom JavaScript payload runner to send any homebrew payload or test script to the console.
- **Hardware & Diagnostics Screen:**
  - Inspects UDC controller (`a600000.dwc3`), SELinux mode, FunctionFS support, and USB properties.
  - One-tap force USB reset.

---

## Requirements

1. **Nintendo Switch / Switch 2:**
   - Physical cartridge version (**1.0.0**) of the Switch 1 edition of *Sid Meier\'s Civilization VII*.
   - System Language set to **English (US)** and USB Keyboard Layout set to **English (US)**.
   - [90DNS](https://gitlab.com/a/90dns) configured to block Nintendo telemetry.
2. **Android Tablet / Phone:**
   - **Samsung Galaxy Tab S7 (SM-T870)** or compatible rooted Android device.
   - Root access granted via **Magisk**, **KernelSU**, or LineageOS root.
   - Python 3 runtime available on the device (e.g., install [Termux](https://github.com/termux/termux-app/releases) and run `pkg install python`, or install a Magisk Python module).
3. **Cables:**
   - A standard USB-C to USB-C cable (for handheld/tabletop mode) or USB-C to USB-A cable (for docked mode).

---

## Step-by-Step Usage

### 1. In-Game Preparation on the Switch
1. Power on the Switch and ensure:
   - System Language: **English (US)**
   - USB Keyboard: **English (US)**
   - 90DNS is active.
2. Launch *Civilization VII (1.0.0)*.
3. In the main menu, navigate to:
   - **MULTIPLAYER** → **WIRELESS** → **CREATE GAME** (*Click Right Stick*) → **HOST LOBBY** (*Press +*) → **CHAT** (*Click Right Stick*).
4. **Do NOT open the on-screen software keyboard.** Just leave the chat lobby focused.

### 2. Connect the Tablet
1. Connect the USB-C cable between the Galaxy Tab S7 and the Switch / Switch dock.
2. Open **CivSwitch Android**.
3. Grant Superuser / Root permissions when prompted by Magisk / KernelSU.

### 3. Verify with Test Mode
1. In the **Exploit Macro** tab, review the pre-flight checklist.
2. Tap **Run 2-Line Test**.
3. Watch the Switch chat box: it should open and type two test messages, then cleanly finish.

### 4. Run the Full Exploit Macro
1. Re-focus the chat box on the Switch if necessary.
2. Tap **Start Exploit (87 Lines)**.
3. The app will automate the typing sequence:
   - Preamble: Gamepad A x5
   - For each line: Escape → wait → Gamepad A → type line → Enter x2 → wait → Gamepad A
4. Track progress on the dashboard (~15 minutes total).
5. When complete, the game will evaluate the XSS payload and display on screen:
   `Awaiting payload at <console-ip>:9026`

### 5. Install Persistent Bootloader (Over Wi-Fi)
1. Switch to the **Savefile / Payloads** tab in the app.
2. Enter the console IP address shown on your Switch screen (port default `9026`).
3. Tap **Install Persistent Bootloader**.
4. The app uploads the save template in chunks, injects the trigger, and confirms `INSTALL DONE`.
5. **Done!** You can now restart Civilization VII and tap **Load Game** anytime to launch the exploit without needing any cables or devices.

---

## Project Structure

```
civswitch-android/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       └── main/
│           ├── AndroidManifest.xml
│           ├── assets/
│           │   ├── payload.txt               # Pre-compressed 87-line Civ VII exploit payload
│           │   ├── save_template.bin         # Clean savefile template for persistence
│           │   ├── stage.hex                 # Verified hex stage containing bootloader
│           │   └── scripts/                  # Bundled Python/FunctionFS gadget helpers
│           ├── java/com/civswitch/android/
│           │   ├── MainActivity.kt           # Tablet navigation & top-level layout
│           │   ├── core/
│           │   │   ├── MacroEngine.kt        # Key scancodes, gamepad reports, timings
│           │   │   ├── UsbGadgetManager.kt   # UDC gadget orchestration & progress tracker
│           │   │   ├── StateRecovery.kt      # SELinux & sys.usb.config backup/recovery
│           │   │   └── NetworkClient.kt      # TCP client for :9026 persistence installer
│           │   ├── root/
│           │   │   └── RootRunner.kt         # libsu-based root runner & process monitor
│           │   └── ui/
│           │       ├── screens/
│           │       │   ├── ExploitScreen.kt  # Checklist, 2-line test, 87-line runner, log
│           │       │   ├── PersistScreen.kt  # Wi-Fi savefile installer & payload sender
│           │       │   └── DiagnosticsScreen.kt # UDC status, SELinux, force USB reset
│           │       └── theme/                # Material 3 dark theme with Switch accents
│           └── res/                          # Vector drawables, themes, XML configs
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
│       └── gradle-wrapper.properties
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

---

## Building the APK

You can build the project using standard Android development tools:

1. Open the `civswitch-android` folder in **Android Studio** (Giraffe or newer).
2. Allow Gradle sync to complete.
3. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Install the generated APK on your rooted Galaxy Tab S7 via ADB:
   ```sh
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
