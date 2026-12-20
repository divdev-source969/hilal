# Hilal

Prayer times for every wilaya of Algeria, with a liquid-glass look, no ads, and an adhan alert at each prayer.

- Prayer times for the current year and the next, from the Aladhan API (method 19, Algeria). Each year is saved on the phone, so it works offline after the first download.
- Tabs: Today (next prayer countdown), Calendar (month by month), Qibla (compass), Settings.
- Adhan: a notification at each prayer. Paste a link to an .mp3 in Settings to play an adhan instead of the notification sound. The link is streamed, so the phone needs internet at prayer time.
- Times follow Algeria's timezone (Africa/Algiers).

## Build

The GitHub Actions workflow builds `Hilal.apk` on every push. Download it from the run's **Hilal-apk** artifact. Tagging `v1.0` also attaches it to a Release.

Locally: `./gradlew assembleDebug`.

## Notes

- Times come from a general calculation method, so they can differ by a few minutes from the official calendar of the Ministry of Religious Affairs.
- The app asks to allow notifications and exact alarms on first run.

## Licence

MIT. See `LICENSE`.
