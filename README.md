# SeatWatch 2 · Bengaluru

[Download the latest APK](https://github.com/Bijoy112099/SeatWatch/releases/latest/download/SeatWatch.apk) · [GitHub Actions](https://github.com/Bijoy112099/SeatWatch/actions)

Independent Android 8+ app for watching public cinema seat categories in Bengaluru. Installs beside the original AMB-only version. Existing watches stay in the original app.

## Add a watch

1. Tap Cinema and search the BookMyShow directory by theatre or area. Tap a venue to return to SeatWatch. You can also paste a full Bengaluru cinema schedule link.
2. Choose the date in Indian Standard Time. Tap Choose movie to load that cinema’s schedule.
3. Select the movie and then the time, language and format. Pick a category from the price list or choose any available category.
4. Tap **Execute** and allow notifications. Each watch checks immediately. Add another for a different date, time, cinema or category.
5. Tap a saved watch to pause, resume, remove it or open the cinema schedule. Alerts stop when the show starts.

If a listing is missing, enter the exact title, time and optional language or format text. Enter the seat category as printed by the cinema. A manual watch can match only when those labels appear at the specified time. SeatWatch checks categories, not individual seat numbers or adjacent groups.

## Reliability and privacy

Public show lists and category labels are read using Android System WebView. The app does not need your account or select or buy tickets. Watches are stored on your phone. Page changes, missing hover information, restricted access or mobile layouts can prevent detection. Unknown availability is shown in the app without sending a seat alert. A confirmed sellout resets the alert. Verify seats before buying.

Checks run every five minutes while open and approximately every 15 minutes in the background, subject to Android power, network and job limits. Scans are sequential. Force-stopping the app interrupts monitoring. Multiple watches use more mobile data.

## Report a problem or contribute

If a watch stays silent, check that notifications are enabled, the watch is active and the selected time and format match the cinema schedule. An unknown status means the app could not confirm availability.

See [Contributing](CONTRIBUTING.md) for a bug report checklist, offline tests and device checks.

## Build

Run node test.js and bash build.sh with Android SDK 35, build tools 35.0.0, ANDROID_HOME set and JDK 17 or newer. GitHub Actions checks the filters, verifies the signature and publishes a release per main build. Keys are ephemeral. Switching between builds with the same package may require uninstalling, which erases local watches. This project is unaffiliated with BookMyShow.
