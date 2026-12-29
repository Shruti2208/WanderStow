# Milestone 11 offline device checklist

Record the build or commit, device, Android version, and date. Mark each check as it passes and note where any failure occurred.

## Prepare one test trip

- [ ] While online, create a Grasmere trip starting tomorrow. Add an itinerary item and a journal note with a photo. From **Trip overview**, choose **Download trip** and confirm the Grasmere map, forecast, and downloaded places are available before going offline.
- [ ] Enable airplane mode and turn Wi-Fi off. Keep both settings for the two walkthroughs.

## Offline cold launch

- [ ] Force-stop WanderStow from Android app settings, then launch it from the launcher. Open the test trip from **Trips → Trip overview** and confirm the itinerary item appears.
- [ ] From the overview, open the saved map and pan within the downloaded Grasmere area. Confirm the map renders and the saved forecast and downloaded places are readable.
- [ ] Open **Trip journal** and confirm the saved note and its photo display.

## Offline backup and restore

- [ ] In the source installation, open **Settings → Local backup → Create backup**. Use the system picker to save the ZIP to Downloads and confirm **Backup saved.**
- [ ] In a separate disposable installation with access to the local ZIP, open **Settings → Local backup → Restore from backup**. Select the ZIP and confirm **Restore**. Verify **Backup restored.** Restore replaces existing local data in the destination installation.
- [ ] Force-stop and relaunch the destination offline. Confirm the test trip, itinerary item, cached forecast, downloaded places, and journal note and photo are present. Offline map tiles are outside the backup.
