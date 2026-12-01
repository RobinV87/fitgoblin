# Changelog

## Unreleased

- Added versioned local backup and restore for profile, health records and saved foods, plus Home quick actions for water, food, weight and rides.
- Added reusable saved foods and whole-day meals, configurable cycling defaults and per-ride speed, and seven-day health summaries.
- Added cycling distance with optional duration, distance charts, CSV export and a labelled high-assistance e-bike estimate based on 25.5 km/h when time is missing.
- Added regular and electric bike ride types, assistance-aware estimated calories, and separate ride charts.
- Added date-filtered CSV export with selectable record types and optional profile context for analysis.
- Clarified the intake pace labels, including the green range, without changing its calculation.
- Compare today's logged food and water with a labelled example daytime pace, while retaining daily targets and full-day comparisons for past dates.
- Added a small goblin journey with levels and story stops based on distinct days with saved logs.
- Added achievements based on saved weight check-ins, workouts and daily habits, including repeatable five-day badges.
- Set the app version to 1.1 while keeping Android build numbers monotonic for updates.
- Added optional height, age, activity level and calculation settings, BMI, estimated maintenance calories, and an adjustable drinks reference.
- Added labelled red, yellow, and green comparisons for logged water and calories, with no colour for missing values.

- Added a daily progress overview with numbers and seven-day trends for each tracked metric.

- Organized food, sleep, steps, and body measurements into separate logging sections.
- Grouped progress metrics and added an overview and comparisons with the previous period.
- Moved step logging and history into Training.

- Split habits and training into separate navigation tabs with their own histories.

- Added public release update checks and signed release publishing.

- Added in-app checks and downloads for signed private GitHub builds.

- Added graphs, date ranges, daily details, and summaries for all recorded metrics.
- Added manual logging for food and macros, sleep duration, steps, and body measurements.
- Added a private Android update installer in Profile with APK and build ZIP support.

- Added offline water tracking with quick adds, custom amounts, and daily totals.
- Added cycling, weight lifting, and walking logs with duration, notes, editing, and deletion.
- Added a Room migration that preserves existing profiles and weigh-ins.

- Added the Kotlin and Compose Android app, Gradle wrapper and custom fantasy theme.
- Added onboarding, profile settings, five-tab navigation and illustrated Home, Log and Progress screens.
- Added Room-backed weigh-ins with notes, historical dates, editing, deletion, unit conversion and trends.
- Built the debug APK and verified three weight calculation tests plus one Room persistence test on an Android 15 emulator.
- Added a GitHub Actions workflow that attaches the debug APK to pull request builds.

## Documentation foundation
- Added persistent Codex instructions, full product specification, design system, proposed architecture, roadmap and README.
- Defined offline-first storage, health/privacy guardrails and milestone-based implementation.
- No application features, builds or tests completed as part of this documentation setup.
- Original visual reference must be added separately if not present at docs/design-reference.png.

Record future changes under Unreleased and create dated versions only after verified releases.

## Android 17 compatibility (unreleased)

- Prepare Android API 37 and the supported Android build toolchain; device verification is pending.

- Update Room libraries together for Kotlin 2.2/KSP 2 compatibility; existing database upgrade must be verified on device.
