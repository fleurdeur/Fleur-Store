# Changelog

## 1.0.3 — 6 December 2026

- Fixed the app-detail header drawing beneath the status bar and transparent top app bar. The hero now starts below both system insets and still scrolls underneath the bar.
- Bumped the API user agent to 1.0.3.

## 1.0.2 — 6 December 2026

- Icons are discovered automatically from README images and the repository tree (`docs/`, `assets/`, launcher mipmaps and `.store/`), with SVG support and a monogram only when nothing square exists.
- Feature banners and phone screenshots are classified separately, so a wide banner is never stretched into an icon.
- Added staggered scroll reveals, animated navigation transitions, an animated detail top bar and smoother icon loading. All of it follows the motion toggle.
- Added a persisted GitHub API budget with a safety reserve, longer ETag/Room TTLs, a 20-second refresh floor and cached fallback on `403`/`429`, so the app backs off before GitHub rate-limits it.
- Artwork and tree lookups are reused across refreshes; README raw content and image downloads stay outside the REST quota.
- Clarified the 5,000-call token recommendation in Settings.

## 1.0.1 — 6 December 2026

- Kept onboarding and screenshot-viewer controls clear of the status and navigation bars.
- Gave the install sheet safe-area padding when it expands.

## 1.0.0 — 5 December 2026

First public release.

- GitHub-backed catalogue with ETag caching and an offline Room cache.
- App Store-inspired Today, app detail, search, updates and library screens.
- Split install button with version and ABI selection, recommended ABI preselected.
- Resumable downloads, pause/resume/cancel, Wi-Fi-only mode and progress notifications.
- SHA-256, package-name and signing-certificate verification before installation.
- PackageInstaller hand-off with permission and failure guidance.
- Installed detection, Open/Update/Uninstall and Update all.
- Favourites, wishlist, hidden apps, recently viewed and local notes.
- What’s New, version history, screenshots, full-screen viewer and Markdown READMEs.
- Dynamic colour, AMOLED mode, tilt and scroll-reveal motion.
- Onboarding, announcements, developer page, about and privacy text.
- Update widget, deep links and share-to-store handling.
- English interface, light and dark themes, RTL-ready layouts.
