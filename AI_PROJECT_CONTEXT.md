# AI Project Context & Session Handoff: CivSwitch Android

> **For Antigravity AI:** Read this file to immediately restore full context about this project, its origin, hardware targets, architectural decisions, and current state.

---

## 1. Project Overview & Origin
* **Reference Upstream Project:** [Gezine/CivSwitch](https://github.com/Gezine/CivSwitch)
  * A userland code execution exploit for the Nintendo Switch (and Switch 2 compatibility layers) targeting a chat Cross-Site Scripting (XSS) vulnerability in the physical cartridge version (**1.0.0**) of *Sid Meier's Civilization VII*.
  * Upstream uses a **Raspberry Pi Pico** microcontroller running custom firmware (**PicoSwitch**) acting as a composite USB device (HORI Gamepad + Boot Keyboard) to automate typing ~87 lines of base-25 compressed JavaScript payload into the game's multiplayer chat lobby over ~15–20 minutes.
  * Once entered, the chat evaluates the payload, triggering the exploit and launching a **Remote JS Loader on TCP port 9026**.

## 2. Problem Statement & User Goal
* The user wanted to replace the Raspberry Pi Pico hardware component with an **Android application**.
* After investigating whether non-rooted Android (or Shizuku) could emulate the USB keyboard/gamepad, we confirmed that:
  * Emulating a USB peripheral device (acting as a USB device to the Switch host) strictly requires kernel **ConfigFS** (`/sys/kernel/config/usb_gadget`) and UDC binding, which requires **Root (UID 0)**.
  * Shizuku runs as ADB `shell` (UID 2000) and cannot configure kernel USB gadgets due to Linux permissions and SELinux policies.
  * Nintendo Switch does not support Bluetooth keyboards for in-game text input.
* **Target Hardware Confirmed by User:**
  * **Device:** Samsung Galaxy Tab S7 (SM-T870, Wi-Fi version).
  * **OS:** LineageOS (Android 14/15 based).
  * **Root Status:** **Rooted** (`su` available via Magisk / KernelSU / LineageOS root).
  * **SoC & Controller:** Qualcomm Snapdragon 865+ with **`a600000.dwc3`** USB Device Controller (UDC) supporting Linux ConfigFS & FunctionFS.
* **Scope Confirmed by User:** **Option A (Full Mobile Toolkit)**:
  1. USB HID Gamepad + Keyboard macro runner (replacing the Pico).
  2. Pre-flight checklist & 2-line test mode.
  3. Pre-packaged exploit assets (no PC compilation needed).
  4. Wi-Fi Persistent Savefile Installer & JS Payload Sender (TCP :9026).

---

## 3. Architecture & File Structure

```
civswitch-android/
├── app/
│   ├── build.gradle.kts                     # Gradle configuration with Compose & libsu
│   └── src/main/
│       ├── AndroidManifest.xml              # Permissions (foreground service, wake lock, network)
│       ├── assets/
│       │   ├── payload.txt                  # Pre-compressed 87-line exploit payload (254-char lines)
│       │   ├── save_template.bin            # Clean Civilization VII savedata template (1.1 MB)
│       │   ├── stage.hex                    # Pre-compiled persistent bootloader stage
│       │   └── scripts/                     # FunctionFS/ConfigFS Python gadget helpers
│       │       ├── civswitch.py             # UDC binding, gadget orchestration & recovery
│       │       ├── functionfs.py            # Linux FunctionFS v2 & Linux AIO endpoint handler
│       │       └── macro_player.py          # HID report builders & playback logic
│       ├── java/com/civswitch/android/
│       │   ├── MainActivity.kt              # Tablet-responsive layout with NavigationRail
│       │   ├── core/
│       │   │   ├── MacroEngine.kt           # HID keycodes, Switch Gamepad reports, timings
│       │   │   ├── UsbGadgetManager.kt      # UDC gadget orchestration & progress tracker
│       │   │   ├── StateRecovery.kt         # SELinux & sys.usb.config backup/recovery
│       │   │   └── NetworkClient.kt         # TCP client for :9026 persistence installer
│       │   ├── root/
│       │   │   └── RootRunner.kt            # libsu-based superuser executor & python locator
│       │   └── ui/
│       │       ├── screens/
│       │       │   ├── ExploitScreen.kt     # Checklist, 2-line test, 87-line runner, log terminal
│       │       │   ├── PersistScreen.kt     # Wi-Fi save installer & payload sender
│       │       │   └── DiagnosticsScreen.kt # UDC status, SELinux, force USB reset
│       │       └── theme/                   # Material 3 dark theme with Switch red & blue
│       └── res/                             # Themes, adaptive icons, string resources
├── gradle/
│   ├── libs.versions.toml                   # Modern version catalog
│   └── wrapper/
│       └── gradle-wrapper.properties        # Gradle 8.10.2 wrapper
├── build.gradle.kts                         # Root Gradle configuration
├── settings.gradle.kts                      # Project settings & repositories
├── AI_PROJECT_CONTEXT.md                    # This file (AI session handoff context)
└── README.md                                # User-facing setup & execution guide
```

---

## 4. Key Implementation Details & Hardware Constants

### USB Descriptors:
* `idVendor`: `0x0F0D` (HORI Co., Ltd.)
* `idProduct`: `0x0092` (POKKEN CONTROLLER)
* `manufacturer`: `PICO SWITCH PRO.`
* `product`: `J24 CONTROLLER`
* Interface 0: Gamepad HID (`buttons` uint16 LE, hat byte, lx, ly, rx, ry, vendor). Button A = `0x0004`.
* Interface 1: Boot Keyboard HID (8 bytes: modifier, reserved, 6 keycodes).

### Macro Timings:
* **Preamble:** Gamepad A press (50 ms hold, 550 ms gap) x 5.
* **Per Line (87 lines):**
  1. Esc key (32 ms hold, 750 ms wait).
  2. Gamepad A (50 ms hold, 550 ms wait) -> opens/focuses chat.
  3. Character-by-character typing with 32 ms key hold and 32 ms gap between repeated consecutive keys.
  4. Enter key twice (32 ms hold, 200 ms gap, 32 ms hold).
  5. Inter-batch wait: 750 ms, Gamepad A (50 ms hold), 550 ms wait.

### Wi-Fi Persistence Protocol (TCP :9026):
* Connects to `<console-ip>:9026`.
* Resets remote template buffer: `log('STARTING INSTALLER');window.__tpl=null;'reset'`.
* Uploads `save_template.bin` in base64 chunks (~400,000 chars per chunk).
* Slices `stage.hex` into the template and creates `save:/saves/Single/XSTRIG.Civ7Save`.
* Verifies console logs until `INSTALL DONE`.

---

## 5. Current Project Status & What's Next
* **Status:** Complete, ready to build and deploy.
* **Next Steps for User / AI:**
  1. Build the APK in Android Studio or using `./gradlew assembleDebug`.
  2. Install on the rooted Samsung Galaxy Tab S7 (`SM-T870`).
  3. Run the 2-line test mode connected to the Switch.
  4. Run the full 87-line exploit and Wi-Fi persistence installer.
