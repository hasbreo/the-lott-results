# The Lott Results 2.0

Independent Android results checker for Set for Life and Weekday Windfall in Queensland. No login or ticket purchases. The app compares ordinary saved lines to The Lott’s Golden Casket feed. A matched division does not establish a purchase or payment.

## Using the app

- Tap **Check draw** to see your lines. Swipe right for an older draw or left for a newer one. **Options** includes an optional first-open reveal.
- **My lines** supports a number grid and pasting rows. The first set can be compared with the latest available draw. Edits are dated for future draws. Previously saved numbers from build 106 carry over. Older dates with unknown entries stay outside the winnings total.
- **History → My winnings** counts published cash dividends on checked draws only. Instalments, unavailable amounts and unverified comparisons are excluded. Check your official entry.
- **Export lines** saves both current lists in plain JSON. Keep this file private. Restoring it replaces both lists after confirmation. Historical versions and past draws stay on the original phone.
- Alerts and the widget hide results. Android schedules checks at a requested interval of 15 minutes and may defer them. The first fetch establishes a baseline. To test alerts, open **Options → Send test notification**.
- **Options → Check for updates** downloads a release after confirmation and verifies its digest, package, version and signature before opening Android’s installer.

## Development

Use Java 17, Gradle 8.9 and Android SDK 35. Run `bash ci/rules.sh` and `gradle assembleDebug`. The phone review workflow runs the UI checks in a clean API 36 emulator. The signed upgrade workflow seeds test lines on build 106 before installing the candidate in place. Only promote a candidate to main after the signed upgrade passes. The existing release workflow verifies the signing fingerprint and publishes the APK plus its digest.

Division references are in the [Queensland Lotteries Rule](https://www.publications.qld.gov.au/ckan-publications-attachments-prod/resources/74b51729-5b04-48ad-9968-a74d42bddecb/lotteries-rule-effective-3feb2026.pdf), schedules for Weekday Windfall and Set for Life.
