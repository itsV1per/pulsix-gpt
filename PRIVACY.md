# PULSIX privacy notes

- Notification Access is used locally to mirror active notification metadata, open notifications, dismiss them, and send replies only through actions supplied by the originating app.
- Usage Access is used locally to read Android's daily foreground-use totals.
- App shortcuts are package names selected by the user and are stored locally.
- PULSIX does not intentionally transmit notification text, usage totals, or shortcut selections over the network.
- The build workflow downloads build dependencies and publishes an APK artifact to the GitHub repository's Actions run. Do not publish private signing keys or passwords in the repository.

Android's system permission screens control whether these features can operate. The user can revoke each permission at any time in Android Settings.
