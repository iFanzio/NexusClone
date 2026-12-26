# Changelog

All notable changes to **NexusClone** are documented here.

## [v1.0.4] - 2026-12-26

### Highlights
- **Persistent Release Signing Key:** All GitHub Releases are now signed with a single permanent certificate instead of ephemeral runner debug keys—future updates will install cleanly over existing installations without ever needing to uninstall or lose cloned app data.
- **Professional Release Pipeline:** Releases now ship signed Release APKs with structured changelogs, architecture selection guidance, and SHA-256 checksums.

### Bug Fixes
- Fixed **"App not installed"** errors caused by mismatched signing keys across GitHub Actions builds.
- Fixed **Check Updates** downloading `arm64-v8a` on `universal` installations—now detects the exact installed APK variant (`universal`, `arm64-v8a`, `armeabi-v7a`).
- Fixed extra Google/system apps appearing in the Cloned Apps grid by switching to strict per-user `getInstalledPackagesAsUser` listing and removing automatic GMS installation on clone.

> **One-time upgrade note:** Because `v1.0.0`–`v1.0.3` were signed with temporary runner keys, please uninstall the older build **once** before installing `v1.0.4`. Every update from `v1.0.4` onward will upgrade seamlessly in-place.

## [v1.0.3] - 2026-12-26
- Variant-aware GitHub update checker (`universal` / `arm64-v8a` / `armeabi-v7a`).
- Strict per-slot clone filtering in `CloneEngineManager`.

## [v1.0.2] - 2026-12-26
- Removed automatic GMS installation on clone.
- Polished rounded `Live` / `Open` buttons on clone cards.

## [v1.0.1] - 2026-12-26
- Fixed VirtualDisplay black screen preview (`ActivityStack` `setLaunchDisplayId` forwarding + `allowEmbedded` proxy stubs).
- Redesigned UI with Frosted Slate-Glass aesthetic.
- Added Google Play Services notification suppression & optional GMS bridge toggle.
- Added multi-account Roblox Cookie Sessions (Verify, slot picker, `CookieManager` auto-injection).
- Added built-in per-session crosshair Auto Clicker with configurable intervals.

## [v1.0.0] - 2026-12-26
- Initial open-source keyless release of NexusClone.
