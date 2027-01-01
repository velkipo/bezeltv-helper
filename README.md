<p align="center">
  <img src="fastlane/metadata/android/en-US/images/tvBanner.png" alt="BezelTV Helper" width="460" />
</p>

# BezelTV Helper

[English](README.md) · [Español](README.es-ES.md)

Companion accessibility bridge for [**BezelTV**](https://bezeltv.app/), built **100% from scratch** in Kotlin + Jetpack Compose for TV + Material 3 Expressive UI under **GNU GPLv3** (`minSdk = 24`, `targetSdk = 35`).

- **Official Helper Page:** [bezeltv.app/helper](https://bezeltv.app/helper)
- **BezelTV Website:** [bezeltv.app](https://bezeltv.app/)
- **Artwork & Packs Gallery:** [gallery.bezeltv.app](https://gallery.bezeltv.app/)
- **Bug Reports & Suggestions:** [bezeltv.app/report](https://bezeltv.app/report)
- **Privacy Policy:** [bezeltv.app/privacy](https://bezeltv.app/privacy)
- **License:** [GNU GPLv3](LICENSE) · [bezeltv.app/license](https://bezeltv.app/license) (`GPL-3.0-or-later`)
- **Studio:** [velkipo_](https://velkipo.dev/) · [Contact](https://velkipo.dev/contact)

---

## Platform Compatibility

- **Android TV & Google TV:** Android 7.0+ (`API 24+`).
- **Amazon Fire TV (Android-based Fire OS only):** Compatible only with Fire TV devices running **Android-based Fire OS 6+**. **Not compatible with Amazon Vega OS** (newer Fire TV devices running Amazon's non-Android Linux-based OS).

---

## Why Is `BezelTV Helper` a Separate App?

**BezelTV** is intentionally designed as a **zero-permission** launcher (`0` `<uses-permission>` entries in `AndroidManifest.xml`). Keeping accessibility features in this separate, optional companion app achieves two goals:

1. **Minimal Privileges & Privacy:** If you only need a clean launcher, BezelTV runs without `AccessibilityService` or `WRITE_SECURE_SETTINGS`. Only those who want physical remote button remapping or Fire OS Home redirection install Helper.
2. **Official Store Compatibility:** App stores such as Google Play and Amazon Appstore restrict `AccessibilityService` usage and stock launcher replacement on TV. Isolating those features into **BezelTV Helper** keeps **BezelTV** fully compliant across official stores while distributing Helper cleanly through FOSS channels.

> **BezelTV Helper is optional and does not replace BezelTV.** If you turn on its accessibility service, it only watches for the remote button presses or rules you configure. It does not read passwords, screen content, or personal data, and you can turn it off anytime in system Settings.

### What It Adds to BezelTV

- Physical remote button remapping (`keyCode` / `scanCode`, short & long press, interactive key capture, and step-by-step rule wizard).
- Window redirection rules and **Android-based Fire OS** Home interception with an OLED `#0E0F12` veil overlay.
- Remote compatibility options (double-volume-step guard, gamepad passthrough, wake-to-Home, Fire TV BLE power sync, Apps button to BezelTV Vault) and optional ADB self-repair (`WRITE_SECURE_SETTINGS`).
- Cryptographically verified passive IPC (`SHA-256` signature check on both sides) so BezelTV unlocks Helper settings only when the genuine Helper is installed, and delivers offline update notices without internet access.

---

## Screenshots

<details>
<summary>View TV screenshots (1080p)</summary>

| Overview | Behavior & Compatibility |
|---|---|
| ![Overview](fastlane/metadata/android/en-US/images/tvScreenshots/1.png) | ![Behavior](fastlane/metadata/android/en-US/images/tvScreenshots/2.png) |
| **Button & Window Rules** | **Step-by-Step Wizard** |
| ![Rules](fastlane/metadata/android/en-US/images/tvScreenshots/3.png) | ![Wizard](fastlane/metadata/android/en-US/images/tvScreenshots/4.png) |
| **Physical TV Inputs** | **ADB & System** |
| ![TV Inputs](fastlane/metadata/android/en-US/images/tvScreenshots/5.png) | ![ADB and System](fastlane/metadata/android/en-US/images/tvScreenshots/6.png) |

</details>

---

## Privacy, Security & Distribution Channels

- Zero `android.permission.INTERNET` permission — 100% offline ([Privacy details](https://bezeltv.app/privacy)).
- Zero telemetry, analytics, ads, or proprietary SDKs (F-Droid & Reproducible Builds ready).
- **Distribution & Update Channels** *(outside Google Play and Amazon Appstore)*:
  - [Official Helper Page](https://bezeltv.app/helper) · [GitHub Releases](https://github.com/velkipo/bezeltv-helper/releases) · **Downloader code:** `7133578` · **F-Droid** *(review pending)*.
- **Official Release Signing Certificate (`SHA-256`):**
  ```text
  A4:63:45:20:C5:78:01:72:E1:2C:2F:7E:F4:34:2C:54:45:1D:C1:F3:9E:9B:04:DC:19:65:37:E1:D2:9E:8B:AE
  ```
- **Verify Release Downloads:** Each GitHub Release includes a matching `.apk.sha256` checksum file (`sha256sum -c bezeltv-helper-*.apk.sha256`).

---

## Step-by-Step Guide: Optional ADB Self-Repair & Fire OS Activation

On **Android TV / Google TV**, granting ADB permission is **optional** (it lets Helper automatically re-enable accessibility if your TV disables it after a reboot). On **Android-based Fire OS**, Amazon hides third-party accessibility toggles from Settings, so running these two commands once is required to turn the service on *(note: Fire TV devices running **Vega OS** do not support Android APKs or ADB Android accessibility services)*.

Inside the app (**ADB & System → ADB self-repair**), you have dedicated buttons to copy either format straight to your clipboard. You can also copy the exact commands below:

### Commands to Copy

**With `adb shell` prefix** *(for computers or Termux with `android-tools`)*:

```bash
adb shell pm grant dev.velkipo.bezeltv.helper android.permission.WRITE_SECURE_SETTINGS
adb shell settings put secure enabled_accessibility_services dev.velkipo.bezeltv.helper/.service.BezelAccessibilityService
```

**Without `adb shell` prefix** *(for apps that already open an interactive ADB shell, such as LADB or aShell)*:

```bash
pm grant dev.velkipo.bezeltv.helper android.permission.WRITE_SECURE_SETTINGS
settings put secure enabled_accessibility_services dev.velkipo.bezeltv.helper/.service.BezelAccessibilityService
```

---

### Option 1 — Directly on the TV (No Computer Needed)

A standard unprivileged terminal app cannot grant `WRITE_SECURE_SETTINGS` by itself; you need **ADB debugging** enabled together with a free, open-source local ADB client (zero ads or trackers):

- **Ethical FOSS recommendations:**
  - **[aShell](https://github.com/sunilpaulmathew/ashell)** (*GNU GPLv3*, available on F-Droid / GitHub) paired with **[Shizuku](https://github.com/RikkaApps/Shizuku)** (*Apache-2.0*), **[LADB](https://github.com/tytydraco/LADB)** (*GNU GPLv3* open-source on GitHub), or **[Termux](https://github.com/termux/termux-app)** (*GNU GPLv3* on F-Droid / GitHub) + `android-tools`.

**Steps on Android TV 11+ / Google TV (aShell + Shizuku or LADB):**
1. Open **System Settings → System → About** and click **Android TV OS build** **7 times** to unlock **Developer options**.
2. Open **Developer options** and turn on **Wireless debugging** (or **ADB debugging**).
3. Inside *Wireless debugging*, choose **Pair device with pairing code** and note the port and 6-digit code to pair Shizuku or LADB.
4. Open **aShell** (with Shizuku running) or **LADB**, and paste the commands **without `adb shell`** (or copy them from *BezelTV Helper → ADB & System → Copy without «adb shell»*).
5. Return to **BezelTV Helper**: both **Accessibility active** and **ADB self-repair ready** will show as active.

*(If you prefer **Termux** on TV / Fire TV over network ADB: run `pkg install android-tools`, connect via `adb connect <TV_IP>:5555` or `adb pair`, accept the prompt on the TV, and paste the commands **with `adb shell`**.)*

---

### Option 2 — From Another Android Phone (No Computer Needed)

1. Enable **Developer options → ADB / USB debugging** on your TV or Fire TV (on Fire TV: *Settings → My Fire TV → About → click the device name 7 times → Developer options → ADB debugging*).
2. On your phone, install **[Termux](https://github.com/termux/termux-app)** from F-Droid or GitHub and run:
   ```bash
   pkg update && pkg install android-tools
   adb connect <TV_IP>:5555
   ```
3. Accept the **"Allow USB debugging?"** prompt shown on your TV screen (check *"Always allow from this computer"*).
4. Paste the commands **with `adb shell`** shown above.

---

### Option 3 — From a Computer (Windows, macOS, or Linux)

1. Enable **ADB debugging** on your TV or Fire TV (same as Option 2 step 1) and note its local IP address under *Settings → Network*.
2. Install official **[Android SDK Platform Tools (`adb`)](https://developer.android.com/tools/releases/platform-tools)** (or use your package manager: `brew install android-platform-tools` on macOS, `sudo apt install adb` on Debian/Ubuntu).
3. Connect from a terminal (over Wi-Fi or USB):
   ```bash
   adb connect <TV_IP>:5555
   ```
4. Accept the **"Allow USB debugging?"** prompt on the TV.
5. Copy the block **with `adb shell`** from this guide (or from *Copy with «adb shell»* inside Helper) and run it.

---

## Translations & Contributions

[![Translation status](https://hosted.weblate.org/widget/bezeltv/helper-app/svg-badge.svg)](https://hosted.weblate.org/engage/bezeltv/)

- BezelTV Helper uses `res/values/strings.xml` (`en`) as its base language and ships with `es-ES` (`res/values-es-rES/strings.xml`) (`generateLocaleConfig = true`).
- **Translate on Hosted Weblate:** [hosted.weblate.org/projects/bezeltv](https://hosted.weblate.org/projects/bezeltv/) ([Helper App component](https://hosted.weblate.org/projects/bezeltv/helper-app/))
- **Translation guideline:** *When translating, please keep wording gender-neutral and inclusive without assuming the user's gender.*
- **Feedback & Bug Reports:** Share issues, suggestions, or diagnostic logs (with **hide personal data** enabled if desired) at [bezeltv.app/report](https://bezeltv.app/report) or via GitHub Issues.

---

## Building from Source

```bash
./gradlew testReleaseUnitTest lintVitalRelease assembleRelease
```

---

## Open Android & Voluntary EU Standards

- **Keep Android Open:** We support [Keep Android Open](https://keepandroidopen.org/) — users should keep the freedom to install open-source software directly on devices they own without mandatory developer gatekeeping.
- **European standards (voluntary FOSS alignment):** Even where exempt as non-commercial free and open-source software, `velkipo_` voluntarily aligns BezelTV Helper with **EU Cyber Resilience Act (CRA)** security practices, **UNE-EN 301 549 / EAA** accessibility standards, and open distribution principles (**DMA** + **F-Droid** Reproducible Builds).

---

## Links

- [BezelTV Website](https://bezeltv.app/) · [Helper Page](https://bezeltv.app/helper) · [Gallery](https://gallery.bezeltv.app/) · [Privacy](PRIVACY.md) · [Changelog](CHANGELOG.md) · [Report](https://bezeltv.app/report) · [License](https://bezeltv.app/license)
