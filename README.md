<div align="center">

  <img src=".store/icon.png" width="160" height="160" alt="Fleur Store" style="border-radius: 22%">

  <h1>Fleur Store</h1>

  <p align="center">
    <a href="README.md">
      <img src="https://img.shields.io/badge/🇺🇸%20English-7A5E8E?style=for-the-badge&labelColor=1e1e2e" />
    </a>
  </p>

  <p align="center">
    <strong>Your apps, in bloom.</strong>
    <br />
    <em>A calm, personal Android app store for the things @fleurdeur builds in the open.</em>
  </p>

  <p align="center">
    <a href="#features"><b>Features</b></a> •
    <a href="#privacy"><b>Privacy</b></a> •
    <a href="#download"><b>Download</b></a> •
    <a href="#build"><b>Build</b></a> •
    <a href="#security"><b>Security</b></a> •
    <a href="https://github.com/fleurdeur/Fleur-Store/issues/new"><b>Support</b></a>
  </p>

  <div align="center">
    <img src="https://img.shields.io/github/v/release/fleurdeur/Fleur-Store?style=for-the-badge&color=7A5E8E&labelColor=1e1e2e&logo=github" alt="Latest version" />
    <img src="https://img.shields.io/github/downloads/fleurdeur/Fleur-Store/total?style=for-the-badge&color=7A5E8E&labelColor=1e1e2e&logo=github" alt="Downloads" />
    <img src="https://img.shields.io/github/stars/fleurdeur/Fleur-Store?style=for-the-badge&color=7A5E8E&labelColor=1e1e2e&logo=github" alt="Stars" />
    <img src="https://img.shields.io/github/license/fleurdeur/Fleur-Store?style=for-the-badge&color=7A5E8E&labelColor=1e1e2e" alt="License" />
    <img src="https://img.shields.io/badge/Android-8.0%2B-7A5E8E?style=for-the-badge&labelColor=1e1e2e&logo=android" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.1-7A5E8E?style=for-the-badge&labelColor=1e1e2e&logo=kotlin" alt="Kotlin" />
  </div>

</div>

<hr />

> [!IMPORTANT]
> **Fleur Store is a personal storefront, not a marketplace.** It reads public repositories and releases from one GitHub account — `@fleurdeur` by default — and turns every repository with an installable APK into an app page. There is no catalogue server, no editorial team, and no recommendation engine.

> [!NOTE]
> Fleur Store is not affiliated with GitHub, Google or Apple. The Apple App Store inspires the layout; no Apple assets or trademarks are used. The name, icon and branding belong to the project and are not licensed for unofficial redistributions.

---

## ✨ Features

<div align="center" id="features">

<table>
  <tr>
    <td width="50%" valign="top">
      <div align="left">
        <h3>Catalogue</h3>
        <ul>
          <li>Public GitHub repositories become app entries automatically</li>
          <li>Forks, archived repositories and apps without releases are hidden by default</li>
          <li>Conditional requests with ETags, backed by a Room cache for offline reading</li>
          <li>Search across names, taglines, languages and topics with relevance, star and recency sorting</li>
          <li>Filter by programming language, with a changeable GitHub username</li>
          <li>Announcements from the store’s public feed</li>
        </ul>
      </div>
    </td>
    <td width="50%" valign="top">
      <div align="left">
        <h3>App pages</h3>
        <ul>
          <li>Large icon, tagline, latest version and release date</li>
          <li>Screenshot carousel with a full-screen viewer</li>
          <li>What’s New and expandable version history</li>
          <li>Full README rendered as GitHub-flavoured Markdown: tables, task lists, alerts, fenced code, collapsible sections, emoji and relative images</li>
          <li>Size, language, licence, ABIs, downloads, stars and source rows</li>
          <li>Related apps, share sheet and one-tap issue reporting</li>
          <li>Star the repository from the app when a token is connected</li>
        </ul>
      </div>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <div align="left">
        <h3>Install and update</h3>
        <ul>
          <li>Split install button with a version menu and an ABI menu</li>
          <li>Recommended ABI preselected: arm64-v8a, armeabi-v7a, x86, x86_64 or universal</li>
          <li>Resumable downloads with pause, resume, cancel and a foreground notification</li>
          <li>Wi-Fi-only downloads</li>
          <li>SHA-256, package name and signing-certificate verification before install</li>
          <li>PackageInstaller hand-off with clear permission and failure states</li>
          <li>Installed detection with Open, Update and Uninstall</li>
          <li>Updates screen with Update all and per-version skipping</li>
        </ul>
      </div>
    </td>
    <td width="50%" valign="top">
      <div align="left">
        <h3>Library and life</h3>
        <ul>
          <li>Installed apps, favourites, wishlist and hidden apps</li>
          <li>Recently viewed history and local notes</li>
          <li>Silent update checks with an optional notification</li>
          <li>Home-screen widget for pending updates</li>
          <li>Deep links: <code>store://app/{repo}</code> and GitHub repository links</li>
          <li>Share links from GitHub straight into Fleur Store</li>
        </ul>
      </div>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <div align="left">
        <h3>Design</h3>
        <ul>
          <li>Apple App Store-inspired layout built with Jetpack Compose and Material 3</li>
          <li>Collapsing, tinted app header with accelerometer tilt</li>
          <li>Procedural motion: a floating logo, spring-settled icons, counting statistics, a springing tab bar and README blocks that fade in, all driven in the draw phase and switchable in Settings</li>
          <li>Automatic artwork discovery from README images and the repository source tree</li>
          <li>Dynamic colour on Android 12+, plus a pure-black AMOLED mode</li>
          <li>Light, dark and system themes</li>
          <li>RTL-aware layouts, scalable text and large touch targets</li>
          <li>Onboarding, content descriptions, large touch targets and scalable text</li>
        </ul>
      </div>
    </td>
    <td width="50%" valign="top">
      <div align="left">
        <h3>Privacy</h3>
        <ul>
          <li>No ads, analytics, trackers or accounts</li>
          <li>No backend: GitHub is the only data source</li>
          <li>Optional GitHub token encrypted by the Android Keystore</li>
          <li>Settings and library data stay on the device</li>
          <li>Every APK is checked on-device before Android sees it</li>
          <li>Open source under Apache 2.0</li>
        </ul>
      </div>
    </td>
  </tr>
</table>

</div>

---

## 📸 Showcase

<div align="center" id="screenshots">

<img src=".store/feature.png" alt="Fleur Store — your apps, in bloom" width="100%" />

</div>

Fleur Store opens on a quiet “Today” page: one featured app, then rows for new releases, trending repositories, downloads, languages and recent pushes. App pages keep the App Store rhythm — a tinted header, a big icon, a split install button, screenshots, release notes and a README — without copying Apple’s assets.

---

## 📥 Download

<div align="center" id="download">

<a href="https://github.com/fleurdeur/Fleur-Store/releases/latest">
  <img src="https://img.shields.io/badge/Download%20the%20latest%20APK-7A5E8E?style=for-the-badge&logo=github&labelColor=1e1e2e" alt="Download the latest APK" />
</a>

</div>

1. Download `Fleur-Store-1.0.5-universal.apk` from the [latest release](https://github.com/fleurdeur/Fleur-Store/releases/latest).
2. Allow your browser to install unknown apps when Android asks.
3. Open the APK, confirm the installer, and launch Fleur Store.

The APK is signed with the Fleur release key. Its SHA-256 digest and signing-certificate fingerprint are published with every release so you can verify the file before installing. Android does not allow downgrades in place; uninstall the newer build first if you need to move back to an older version.

**Requirements:** Android 8.0 (API 26) or newer, arm64-v8a, armeabi-v7a, x86 or x86_64.

---

## 🔐 Security

<div id="security"></div>

Fleur Store does not trust a download just because it came from GitHub.

- **Digest.** When a release asset exposes a GitHub `sha256:` digest, the downloaded file must match it before installation.
- **Package identity.** The APK’s package name must equal the package name recorded by the release, or the app you opened.
- **Signer continuity.** If the app is already installed, the new APK must be signed with the same certificate; otherwise the update is refused.
- **Minimum SDK.** Builds that require a newer Android version than the device are rejected with an explanation.
- **Android’s gate.** The verified file is streamed into a `PackageInstaller` session. Android still shows its own confirmation, and Fleur Store never installs silently.

**Permissions used:** internet and network state; install packages (only for the installer hand-off); notifications (progress and update alerts); foreground service (data-sync downloads); wake lock (finishing a download). Fleur Store does not request storage, location, contacts or camera access.

The optional GitHub token is encrypted with AES-GCM using a non-exportable key in the Android Keystore. Without a token, public catalogue browsing still works from cache, but starring is disabled and GitHub’s anonymous limit applies.

### GitHub API budget

GitHub allows **60 REST requests per hour per IP** without a token, and **5,000 per hour** with one. Fleur Store treats that as a budget rather than a challenge:

- Before a burst the app reads `GET /rate_limit` (GitHub does not count this endpoint), then every REST request passes through a persisted governor. It keeps a reserve of five anonymous calls (forty with a token), so the store stops **before** GitHub has a chance to answer `403`.
- Responses live in Room with ETags and TTLs: catalogue 15 minutes, releases 30 minutes, repository trees 24 hours, READMEs 12 hours and contributors 6 hours. A fresh cache entry never touches the network.
- Artwork discovery is reused for the session and the tree is cached for a day, so pull-to-refresh does not re-fetch every icon.
- README text and every image or APK download use `raw.githubusercontent.com` or the release asset host. Those transfers do not consume REST quota.
- Identical requests are coalesced atomically, so Home, an app page and the update worker cannot ask for the same release twice.
- A rejected token is detected once and retried anonymously everywhere, including the budget check, instead of burning calls in a retry loop.
- If GitHub still answers `403` or `429`, the app reads `X-RateLimit-Reset` / `Retry-After`. A primary-limit cooldown lasts until the window resets; a secondary burst warning only pauses for the advertised seconds and then paces requests four times slower for five more minutes, so the app never goes dark for an hour after a short abuse pause.
- Release lists are requested only while budget allows; apps whose release list was skipped stay visible and load their version when opened.
- Pull-to-refresh has a 45-second floor, and request starts are spaced (350 ms with a token, 1.2 s anonymously), so a shaky finger or a cold start cannot empty an hourly budget.

A [fine-grained token](https://github.com/settings/personal-access-tokens/new) with public read access is the honest way to get the 5,000-call bucket; it takes a minute to create and is stored only on the device. Anonymous quota is shared by every client on the same IP, so no app can promise zero rate limits when another app on that network spends the same bucket. Fleur Store guarantees that **it** will not spend past its own reserve, and falls back to cache when the bucket is resting.

### Announcements

News lives in the public [`fleurdeur/store-announcements`](https://github.com/fleurdeur/store-announcements) repository, in `announcements.json` on `main`. The app reads it directly; text and JSON transfers stay outside the GitHub REST quota.

Edit that file and push. The Home banner uses the first pinned/highest-`sequence` post; the megaphone opens the full list. Opening the screen or pulling to refresh bypasses the one-hour cache, so a new post appears immediately.

```json
[
  {
    "id": "unique-id",
    "title": "Release news",
    "body": "Markdown body. Start with plain text so the Home banner reads cleanly.",
    "severity": "info",
    "type": "release",
    "publishedAt": "2026-12-06T01:41:06Z",
    "expiresAt": "2027-01-06T01:41:06Z",
    "pinned": true,
    "repo": "fleurdeur/Fleur-Store",
    "link": "https://github.com/fleurdeur/Fleur-Store/releases/latest",
    "sequence": 2
  }
]
```

`severity` is `info`, `success`, `warning` or `critical`. `repo` adds an in-app chip; `link` adds a “Read more” button. Expired posts are filtered out.

### Verify release 1.0.5

```text
File:        Fleur-Store-1.0.5-universal.apk
SHA-256:     9A30829B7C2517D1793DA1BBCF2C88A832C4176CF93373E0B095524CD7845895
Certificate: 92:6E:2B:4F:73:9D:CE:EA:42:B0:E0:DC:13:75:82:BE:0B:BC:3B:0C:9C:03:6E:56:12:64:F4:91:E1:6A:B2:1A
```

Check the digest with `sha256sum Fleur-Store-1.0.5-universal.apk` (or `Get-FileHash` on Windows), and the signer with `apksigner verify --print-certs`.

---

## 🛠️ Build

<div id="build"></div>

**Toolchain:** JDK 21, Gradle 8.13, Android Gradle Plugin 8.10.1, Kotlin 2.1.0, compileSdk 36, minSdk 26.

```bash
git clone https://github.com/fleurdeur/Fleur-Store.git
cd Fleur-Store
# Point local.properties at your Android SDK
./gradlew assembleDebug
```

The debug build uses the debug key and the `com.fleur.store.debug` application ID, so it can live beside a release install.

### Release signing

Release builds read `keystore.properties` from the repository root, or the equivalent environment variables:

```properties
storeFile=keystore/fleur-release.jks
storePassword=…
keyAlias=fleur
keyPassword=…
```

```bash
./gradlew assembleRelease
```

`keystore.properties`, `*.jks` and `*.keystore` are git-ignored. Never commit signing material. If the properties are absent, the release variant is left unsigned rather than falling back to a debug key.

### Project layout

```text
app/src/main/java/com/fleur/store/
  data/        GitHub API, Room ETag cache, settings, library, repository
  install/     resumable downloads, APK verification, PackageInstaller, notifications
  ui/          Compose theme, components, screens and view models
  work/        periodic update checks
  widget/      update widget
```

---

## 🌱 How it works

Fleur Store is a single-activity Compose app with no server.

1. The catalogue loads `GET /users/{username}/repos` with an `If-None-Match` header. A `304` reuses the Room-cached body; a `200` refreshes the cache.
2. Each repository’s releases come from `GET /repos/{owner}/{repo}/releases`. APK assets are grouped by ABI from their filenames.
3. Artwork is discovered from the README (Markdown or HTML); an app page adds one recursive tree call, while the home grid reads only README artwork. The resolver understands `docs/`, `assets/`, launcher mipmaps, `.store/`, GitHub blob URLs and relative paths, then ranks square icons, banners and phone screenshots. It rejects badges and README documentation images. When no usable square icon exists, a deterministic monogram is drawn locally instead of a stretched banner.
4. Downloads use HTTP range requests into the app cache, keep the process alive through a foreground service and resume from the partial file where they stopped.
5. Before Android installs anything, the file is hashed, parsed as a package, and compared with the installed signer.

---

## 🌍 Localization

The interface ships in English. Android resource qualifiers drive layout direction and formatting, and the UI is built to survive longer translations and RTL. A full French translation is planned; contributions are welcome.

---

## ❓ Support

- [Open an issue](https://github.com/fleurdeur/Fleur-Store/issues/new) for a bug or a feature request.
- [Report a security concern](https://github.com/fleurdeur/Fleur-Store/security/advisories/new) privately.
- Include your Android version, device model and the app version from **Settings → About** when reporting a problem.

Fleur Store is a personal project maintained in the open. Forks are welcome; fork-specific builds are not supported.

---

## 🙏 Acknowledgements

Fleur Store is built on the work of the Android open-source community:

- [Jetpack Compose](https://developer.android.com/jetpack/compose) and [Material 3](https://m3.material.io/) for the interface.
- [Navigation Compose](https://developer.android.com/jetpack/androidx/releases/navigation), [Room](https://developer.android.com/training/data-storage/room) and [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager).
- [OkHttp](https://square.github.io/okhttp/) and [Coil](https://coil-kt.github.io/coil/) for networking and images.
- [Kotlin Coroutines](https://kotlinlang.org/docs/coroutines-overview.html) for concurrency.
- The maintainers of the GitHub REST API, which makes a serverless store possible.

The README layout follows the spirit of [ArchiveTune](https://github.com/rukamori/ArchiveTune); no code or assets were copied from it.

---

## ⚖️ License

Fleur Store is licensed under the **Apache License 2.0**. See [LICENSE](LICENSE).

Copyright © 2026 fleurdeur and the Fleur Store contributors.

The **Fleur Store** name, flower mark, application icon and feature artwork are project branding and are not licensed for use in a way that implies an official release or endorsement. Forked builds must use their own name and icon.

Android and Google Play are trademarks of Google LLC. Apple App Store is a trademark of Apple Inc. GitHub is a trademark of GitHub, Inc. Fleur Store is independent and unaffiliated with all three.
