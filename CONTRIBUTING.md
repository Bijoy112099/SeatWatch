# Contributing to SeatWatch

SeatWatch checks cinema seat categories in Bengaluru. A useful first contribution is a reproducible example of a listing that SeatWatch misreads.

## Report a missed or incorrect alert

[Open an issue](https://github.com/Bijoy112099/SeatWatch/issues/new) with the following details.

- Give the app version, Android version and Android System WebView version.
- Include the public cinema schedule link, date, time in IST, film, language, format and seat category.
- Describe what the cinema showed and what SeatWatch reported at the same time. Mention whether the app was open or in the background.
- If a screenshot helps, crop out names, booking IDs, QR codes and contact details. Never include cookies or account credentials.

## Test a schedule change

From the repository root, run `node test.js` with Node.js 24. No Android SDK, live cinema connection or package installation is needed for these checks.

The test creates a mock cinema page and runs [the schedule reader](assets/watch.js) against it. Add a failing case in [test.js](test.js) before editing the reader. For example, try a new status in the table of BALCONY cases.

| Listing | Expected result |
| --- | --- |
| Few seats left | Open |
| House Full | Closed |
| Unrecognised status or missing price | Omit the category |
| Showtime has arrived | Skip the show |

An unknown status must stay distinct from a confirmed sellout because a sellout resets the alert. Keep the date and cinema path checks intact.

## Verify on Android

For build requirements see [Build](README.md#build). Use a test device or emulator if you need to preserve existing watches. A build signed with a different key can require an uninstall.

1. Pick a future show and compare its time, format and category with the public schedule.
2. Save two different watches. Pause one and confirm the other stays active.
3. Check notification delivery separately from the displayed availability. Record any battery restrictions when testing background checks.

In your pull request, include the case you fixed, the test output and which device checks you performed. Flag any checks you skipped. The mock page cannot validate live layouts or Android notifications.
