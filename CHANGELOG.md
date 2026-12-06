# Changelog

## 1.0.5 — 7 December 2026

- Added the live announcements feed in [`fleurdeur/store-announcements`](https://github.com/fleurdeur/store-announcements). The Home banner, megaphone badge and full Markdown list now have a public source that can be updated without shipping an app build.
- Opening Announcements or pulling to refresh now bypasses the one-hour cache, so a new post appears immediately. A failed refresh keeps the last good list instead of blanking the screen.
- Announcement `link` values now render as a working “Read more” button; previously they only caused a stray date to be drawn.
- The Home banner previews announcement text without raw Markdown punctuation, so bold markers and link syntax no longer leak into the two-line banner.
- Bumped the API user agent to 1.0.5.

## 1.0.4 — 7 December 2026

- Rewrote the Markdown renderer around GitHub-flavoured Markdown: tables (with alignment, escaping and horizontal scroll), task lists, nested lists and quotes, fenced code with a language label, alerts, collapsible `<details>`, `<picture>`/`<img>` artwork, centred `<p>`/`<table>` blocks, entities, emoji shortcodes, reference links and autolinks.
- README links now carry their target, so they read correctly with a screen reader, and a README with unusual markup falls back to plain text instead of breaking the page.
- Relative README images resolve against the repository (including `../` paths), so artwork in sibling folders renders.
- Fixed text running out of place: long names, versions, taglines, languages, settings rows and tab labels now wrap or ellipsize instead of overflowing. Narrow screens hide the redundant announcements button, long chip rows scroll, and table cells keep a readable width.
- Reduced GitHub API usage: the catalogue no longer requests a file tree per repository during the first load, screenshot discovery happens only on an app page, anonymous sessions load a bounded number of release lists and leave the rest visible, and background update checks respect the remaining budget.
- Added a secondary-limit grid: a `403`/`429` burst warning no longer blocks the app for an hour, the client waits for `Retry-After`, then paces requests four times slower until the warning expires. A rejected token now falls back to anonymous reads everywhere, including the budget check.
- Pull-to-refresh floor raised to 45 seconds and request pacing widened so bursts cannot trip GitHub’s abuse detection.
- Motion is now procedural rather than decorative-only: the logo sways and floats, app icons settle in with a spring, featured banners count up their stars and downloads, the selected tab springs, and README blocks fade in as they appear. Every animation reads its value in the draw phase and switches off with the motion setting.
- Bumped the API user agent to 1.0.4.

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
