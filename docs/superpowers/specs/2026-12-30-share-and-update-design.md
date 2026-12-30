# Share and self-update (phase 0)

## Intent
Later improvements must reach the owner's phone and friends' phones without cables or extra apps.

## Approaches
| Option | Trade-off | Verdict |
|---|---|---|
| GitHub Releases + in-app updater | Free; the updater is our code | **Chosen** |
| Google Play | Native updates; fee and uncertain review | Rejected |
| F-Droid style store | Free; needs a second app | Rejected |

## Design
- A `vX.Y.Z` tag builds a signed `FocusLock.apk` plus `version.json` (versionCode, sha256, apkUrl) in GitHub Actions.
- The app reads `releases/latest/download/version.json` on open and daily (JobScheduler).
- A newer APK is downloaded over HTTPS, checked against the SHA-256 and installed with `PackageInstaller`.
- `targetSdk 35` so Android 17 allows unattended self-updates. Android may still ask; the app then shows an "Install update" button.
- "Share" screen: QR and link to `releases/latest/download/FocusLock.apk`.

## Constraints
- The signing key is created by the owner (`scripts/setup-signing.ps1`); it is never in the repository.
- Moving from the debug key to the release key needs one reinstall.

## Non-goals
Economy, casino UI, new games, online play.
