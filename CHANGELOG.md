# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.0.1] - 2027-01-01 (RC)

### Added
- Support for the official Amazon Appstore re-signed SHA-256 certificate of BezelTV (`D9:BF:C3:F3:...`) in IPC and companion verification.
- `PRIVACY.md`, `CHANGELOG.md`, and GitHub issue templates (`.github/ISSUE_TEMPLATE/`).
- Keep Android Open notice and voluntary EU standards summary (`CRA`, `UNE-EN 301 549` / `EAA`, `DMA` + F-Droid) in `README.md` / `README.es-ES.md`.

### Changed
- Display both official BezelTV SHA-256 fingerprints (direct/Play/F-Droid and Amazon Appstore) in the signature mismatch warning.
- Standardized Spanish README filename from `README.es.md` to `README.es-ES.md` with English precedence notice.

## [1.0.0] - 2026-12-16 (RC)

### Added
- Initial public Release Candidate of **BezelTV Helper** (`versionCode = 10000`).
- Optional 100% offline accessibility companion for BezelTV built in Kotlin + Jetpack Compose for TV + Material 3 Expressive UI.
- Physical remote button remapping (`keyCode` / `scanCode`, short and long press), live key tester, and step-by-step rule wizard for apps and physical TV inputs.
- Android-based Fire OS Home override with OLED `#0E0F12` veil overlay and wake-to-Home.
- Remote compatibility options (double-volume-step guard, gamepad passthrough, Fire TV BLE power sync) and optional ADB self-repair (`WRITE_SECURE_SETTINGS`).
- Bidirectional `SHA-256` verified passive IPC with BezelTV, English (`en`) and Spanish (`es-ES`) hot language switching, and opt-in Developer Mode (`.txt`) with Privacy Mode.
