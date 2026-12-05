# Fleur Store privacy policy

_Last updated: 5 December 2026_

Fleur Store is a personal Android app store for public GitHub releases. It has no accounts, no advertising, no analytics and no backend of its own.

## What the app sends

Fleur Store makes HTTPS requests to GitHub only:

- `api.github.com` for repository listings, releases, README files and starring.
- `raw.githubusercontent.com` and `github.com` for icons, feature images and release assets.

These requests are subject to [GitHub’s privacy statement](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement). GitHub can see the requesting IP address and user agent, exactly as it would for a browser visiting the same pages.

There are no Fleur Store servers, advertising SDKs, crash reporters or third-party analytics.

## What is stored on your device

- Your chosen GitHub username, theme and filter preferences.
- Favourites, wishlist, hidden apps, recently viewed history and install records.
- Cached GitHub responses, so the catalogue can be read offline.
- Downloaded APKs in the app cache until they are installed or deleted.

This data stays in the app’s private storage. It is removed when you use **Settings → Storage → Reset library**, or when you uninstall Fleur Store. Installed third-party apps are not affected.

## GitHub token

A token is optional. If you add one, it is encrypted with AES-GCM using a non-exportable key generated in the Android Keystore. The token is never written to a log, a backup or a file you can read. Removing it in Settings deletes the encrypted value; the Keystore key remains until the app is uninstalled.

Without a token, Fleur Store uses GitHub’s anonymous rate limit and cannot star repositories.

## Permissions

- **Internet / network state** — loading the catalogue and releases.
- **Install unknown apps** — handing a verified APK to Android’s PackageInstaller.
- **Notifications** — download progress, installed apps and update alerts. You can deny this and still use the app.
- **Foreground service (data sync)** — finishing a download while the app is in the background.
- **Wake lock** — keeping the device awake during that download.

No storage, location, contacts, camera, microphone or phone permissions are requested.

## Children

Fleur Store is not directed at children and collects no personal information.

## Changes

Material changes will be noted in the repository and in the app’s release notes.

## Contact

Open an issue at [github.com/fleurdeur/Fleur-Store/issues](https://github.com/fleurdeur/Fleur-Store/issues) or use the security advisory link for sensitive reports.
