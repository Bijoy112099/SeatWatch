# SeatWatch

[Download the latest APK](https://github.com/Bijoy112099/SeatWatch/releases/latest/download/SeatWatch.apk) · [Builds](https://github.com/Bijoy112099/SeatWatch/actions)

An independent Android 8+ companion for Avengers: Doomsday at AMB Cinemas Kapali, Bengaluru on Sunday 27 December 2026. It checks for Grand availability in Infinity Vision 2D in any language from noon until just before 6 PM IST.

## Start

Install the release APK, tap **Start watching** and allow notifications. Use **Test notification** to check delivery. Tap the alert to open the venue listing in BookMyShow or your browser. Verify the time and seats before purchasing.

## Limitations

SeatWatch reads public showtime and category labels through Android System WebView. It does not sign in, select seats, buy tickets or read another app. It needs a connection and may use mobile data. Changes to the page, restricted access, mobile layouts and missing hover details can prevent detection. The app displays the last check. Unknown results do not trigger alerts. Confirmed sold-out status resets a previous alert.

Checks run every five minutes while open and approximately every 15 minutes in the background, subject to Android power and network limits. Force-stopping the app interrupts checks. The watch expires automatically. This is an experimental, date-specific build with simulated filter tests. It is unaffiliated with BookMyShow and AMB Cinemas.

## Build

Run node test.js and bash build.sh with Android SDK 35, build tools 35.0.0, ANDROID_HOME set and JDK 17 or newer. GitHub Actions verifies the signature and publishes an APK per main build. Each uses an ephemeral signing key. Uninstall the previous build to switch, then re-enable monitoring.
