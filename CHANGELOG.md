# Changelog

All notable public changes to ExamSignalScanner are documented here.

## [0.1.0] - 2026-07-11

### Added

- Room-scoped Wi-Fi and BLE inspection sessions.
- Default 20-second scan window with early stop and 10-second extension.
- Wi-Fi and BLE RSSI aggregation with average, maximum, minimum, and sample count.
- Same-room comparison for new, disappeared, and at-least-15-dB stronger signals.
- Explainable personal-hotspot and BLE review heuristics.
- Latest-result target finder with 60-second tracking, relative percentage, trend line, and direction hints.
- BLE address, name, and advertisement-similarity target matching.
- Local Room database and CSV/JSON export.
- Unit tests for aggregation, comparison, export, room isolation, and BLE matching.
- Bilingual README, real emulator screenshots, GIF/MP4 demo, technical guide, presentation script, privacy notes, CI, and GitHub contribution templates.

### Known limitations

- Wi-Fi scan results are subject to Android throttling and caching.
- BLE address rotation and similar advertisements can affect identity continuity.
- RSSI is a relative radio measurement, not physical distance.
- Review heuristics can produce false positives and false negatives.
- The public APK is debug-signed and intended for evaluation only.

