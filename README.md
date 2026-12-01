# PULSIX — Dynamic Island by VELNORX

**More than a dock. Make your phone yours.**

PULSIX is a native Android floating dock concept built around the VELNORX angular mark. It is intentionally customizable and gesture-driven rather than a pixel-for-pixel copy of another phone's island.

![PULSIX concept](branding/PULSIX-concept-poster.png)

## What is in this repository

### Implemented in this Android build

- Floating top/left/right/bottom dock using Android's overlay permission.
- Tap to expand the live panel; hold to open the Smart Dock menu.
- Custom dock width, height, roundness, separate collapsed/expanded background opacity, expanded width/height, offsets and edge anchor.
- Pill, squircle, cut-corner and dragon-edge dock shapes.
- Violet, Cyberpunk, Sakura, Ocean, Emerald, Sunset, Anime-neon and Mono palettes.
- Pulse, Rainbow, Heartbeat, Aurora, Wave, Static and Fire-style glow modes, with intensity and speed controls.
- Two-color glow palettes (preset palettes or custom hex colors) and a reduced-animation battery-saver mode.
- Active notification counter and an on-device notification list.
- Open, dismiss and swipe-up-to-dismiss-latest notification actions.
- Quick reply when the source notification exposes an Android `RemoteInput` reply action.
- Active media-session controls (previous, play/pause, next) and swipe-left/right track controls.
- A lightweight animated equalizer visual that reacts to media-session playback state.
- User-selected launcher-app shortcuts in the hold menu and expanded dock.
- Today's screen-time total using Android Usage Access.
- Optional reboot auto-start (best effort; some Android versions/OEMs block background starts).
- Lock-screen display flag (best effort; secure keyguards and some OEMs can hide app overlays).

### Platform limits to understand

PULSIX is a regular third-party Android app, not a system app. Android deliberately limits overlays and notification access:

1. **Overlay:** the user must approve “Display over other apps”. Some banking, password, protected-video and secure surfaces hide overlays.
2. **Lock screen:** Android and OEM keyguards can refuse overlays on a secure lock screen. The setting asks Android to show it when allowed; it cannot override the lock screen.
3. **Quick reply:** only notifications whose app supplies a compatible `RemoteInput` action can be replied to. PULSIX cannot create a reply path for apps that do not expose one.
4. **Music:** controls need an active Android media session and Notification Access. Some players do not publish a complete session.
5. **Visualizer:** the current equalizer is a privacy-friendly animation driven by media playback state. It does **not** record microphone audio or capture a true waveform from every app.
6. **Screen time:** the total is read from Android UsageStats after the user enables Usage Access. OEM reporting and rounding may vary.
7. **Notification count:** the badge shows the number of currently active notifications PULSIX can see, not a permanent unread-message history. It falls when a notification is dismissed by Android or by the user.
8. **Battery/autostart:** the battery-saver option reduces glow animation. For reliable persistence on heavily customized Android builds, the user may also need to allow background activity/auto-start in device settings.

## Build on GitHub (recommended from your phone)

The repository includes a GitHub Actions workflow that builds the debug APK on a hosted Linux runner. This is the simplest path from a phone. A native Termux build helper is also included for supported Termux repositories and devices.

1. Create a new GitHub repository named `PULSIX`.
2. Upload the contents of this folder to the repository root (not the containing folder), or push them with Git.
3. Push to `main` (or `master`). The **Build PULSIX Android APK** workflow starts automatically. You can also start it from **Actions → Build PULSIX Android APK → Run workflow**.
4. Open the completed run and download the **PULSIX-debug-apk** artifact.
5. Extract `app-debug.apk` on your phone and install it. Android may ask you to allow installation from the browser or file manager you used.

The workflow uses JDK 17, Android SDK Platform 36, Build Tools 36.1.0, and Gradle 8.13. The app targets Android 16 / API 36 and supports Android 8.0 / API 26 and newer.

## Use Termux on your Android phone

Termux can build this project locally on supported devices. The helper installs the Termux-native Android build tools, points Gradle at Termux's native AAPT2 (the Google Maven AAPT2 binary is not a native Bionic executable), installs the API 36 platform if needed, then builds the APK.

```bash
pkg update && pkg upgrade
pkg install git
# Clone your repository (replace OWNER with your GitHub username)
git clone https://github.com/OWNER/PULSIX.git
cd PULSIX
bash scripts/termux-build.sh
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. This setup depends on the packages available in your Termux repository and on the SDK toolchain being compatible with your device. When the local Termux toolchain is unavailable or fails, use GitHub Actions and download its artifact instead:

```bash
pkg install gh
termux-setup-storage
gh auth login
bash scripts/termux-get-apk.sh OWNER/PULSIX
```

The artifact-download helper saves the APK to `~/storage/downloads/PULSIX/app-debug.apk`. Install either APK from the Android file manager.

### Build locally on a desktop Linux/macOS/Windows shell

Install JDK 17 and Android SDK Platform 36, then run:

```bash
./gradlew assembleDebug
```

The first run downloads Gradle 8.13 if it is not already installed. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## First launch setup

1. Open **PULSIX** and tap **Display over other apps**. Allow it in Android Settings.
2. Return to PULSIX and enable **Notification access** to populate the notification dock and expose media sessions.
3. Enable **Usage Access** to show screen time.
4. Tap **Launch PULSIX Dock**.
5. Tap the dock to expand it. Hold it for the Smart Dock menu.
6. Add shortcuts and tune the camera alignment, glow and layout in PULSIX settings.

For the best overlay reliability, set PULSIX to unrestricted/background-allowed in your phone's battery settings if your OEM offers that option.

## Project structure

```text
PULSIX/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/velnorx/pulsix/
│   │   ├── MainActivity.kt
│   │   ├── OverlayService.kt
│   │   ├── DockView.kt
│   │   ├── PulsixNotificationListener.kt
│   │   ├── QuickReplyActivity.kt
│   │   ├── AppPrefs.kt
│   │   ├── UsageTime.kt
│   │   └── BootReceiver.kt
│   └── res/
├── .github/workflows/android.yml
├── branding/
└── scripts/termux-get-apk.sh
```

## Privacy

Notification titles/text and user-selected app shortcuts are stored in the app's local SharedPreferences. This project contains no analytics SDK, advertising SDK, network client, cloud sync, or code that uploads notification contents. The GitHub Actions build only compiles the source and uploads the resulting APK artifact to the repository's Actions run.

## Release notes / store preparation

This is a development/debug build, not a signed Play Store release. Before publishing, create a production signing key outside source control, configure a protected GitHub Actions secret-based signing workflow, test on the target devices, complete accessibility/privacy disclosures, and review Google Play's foreground-service and special-use requirements. The `specialUse` foreground-service declaration is intentional for the persistent user-controlled overlay and may require additional Play Console review.

## Branding

The app mark is a vector interpretation of the supplied VELNORX angular symbol; the original reference and generated PULSIX concept artwork are preserved in `branding/`.
