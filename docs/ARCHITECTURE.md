# FitGoblin Architecture

Milestone 1 uses a single Android module targeting API 35 with a minimum of API 26. Navigation Compose saves tab state. A lifecycle-aware ViewModel observes Room via Flow and coordinates writes. The initial schema contains a single local profile and weight entries, with onboarding saved in one transaction.

Weights are stored in kilograms. An entry retains its selected local day, recording instant and time zone. The chart uses the latest entry per local day. The seven-day average uses all weigh-ins in that window. Weight visibility and unit settings live with the profile in Room. DataStore and integrations remain planned.

## Stack
Native Android: Kotlin, Jetpack Compose, customized Material 3, Navigation Compose, ViewModel/StateFlow, Coroutines, Room, DataStore, Gradle Kotlin DSL. WorkManager for deferrable work only. Optional Health Connect and camera/barcode integration in later milestones.

## Boundaries
UI renders immutable screen state and emits actions; ViewModels coordinate use cases; domain logic owns calculations and progression; repositories mediate local database and optional integrations. Room is canonical for logged records and reward events. DataStore stores non-sensitive preferences. Start with a simple app module and packages; split into modules only when justified. Suggested logical groups: core model/database/designsystem/navigation/health/analytics/progression and feature onboarding/dashboard/nutrition/hydration/activity/sleep/weight/journal/quests/achievements/character/settings.

## Persistence
Stable IDs, foreign keys, indexes and explicit migrations. Never use destructive migration as a production fallback. Store timestamps and local-date/time-zone context for daily grouping and DST; store measurements in canonical metric units with explicit conversion/rounding. Missing data is distinct from zero. Use transactions for linked operations. Index record source and external ID to prevent duplicate imports.

Entities: UserProfile, WeightEntry, BodyMeasurement, FoodProduct, NutritionEntry, SavedMeal, Recipe, HydrationEntry, ActivityEntry, SleepEntry, JournalEntry, DailyCheckIn, QuestDefinition, QuestProgress, XPEvent, CharacterProfile, AttributeProgress, AchievementDefinition, AchievementUnlock, CampaignRegion, CampaignProgress, CosmeticItem, InventoryItem, AppSettings. Introduce only what each milestone needs.

## Progression
Cycling distance is stored separately in kilometres; older entries retain their actual durations and have no inferred distance. Cycling duration may be omitted and is represented internally as zero (never presented or exported as a recorded zero). Duration charts omit missing values and label partial totals; distance charts and exports use only recorded distances. For a high-assistance e-bike ride with distance but no time, calorie estimates use 25.5 km/h, the user's supplied speed when not braking or turning; this may underestimate the duration of a ride with stops. Other ride types require an actual duration for calorie estimates. Estimates based on assumed speed are labelled in the log and CSV; a recorded duration takes precedence. Version 5 adds a nullable distance column through an automatic migration.

Cycling entries distinguish a regular bike (moderate effort) from an e-bike with light or high pedal assistance. Legacy cycling entries retain an unspecified bike type until edited. Gross energy estimates use the latest logged weight on or before the ride and the 2024 Adult Compendium cycling METs (7.0, 6.0 and 4.0 respectively), multiplied by 3.5 × kg ÷ 200 × minutes. Values include resting energy, are approximate, and do not alter nutrition targets. No estimate is generated without an eligible weight, when weight tracking is off, or for an unspecified legacy bike. Separate regular/e-bike charts and CSV export preserve ride type; all count toward aggregate cycling statistics and achievements. Reference: https://pacompendium.com/bicycling/.

Pure Kotlin deterministic domain engine, auditable XP ledger with stable event IDs and bounded rewards. Record-derived idempotency; editing/deleting records must not create repeat rewards. Never punish weight increases or missed days. Attributes are fictional game stats. Define level thresholds and daily caps before implementing and test boundaries.

The achievements screen derives its counts from the current local records, including historical entries. One-time badges recognise a first check-in or workout; repeatable badges count distinct logged days in groups of five. Future dates do not count, and multiple entries on one day count once per badge. Editing or deleting records recalculates badges; there is no separately stored unlock ledger or XP award. Weight badges are hidden while weight tracking is disabled.

The optional home-screen goblin journey derives its level and story stop from distinct past or present days with any saved record, at most one step per day. It uses existing records even when their display is hidden, so changing the visibility preference does not erase progress. Editing or deleting records can recalculate progress; missed days never subtract it. This simple display is not an XP ledger or clinical measure, requires no migration, and does not reward quantities or weight changes.

## Integration/privacy
User-selected health records can be exported as a UTF-8 CSV using Android's document picker, then shared explicitly. Date ranges use the stored local day and are inclusive; optional profile fields describe current settings, not historical values. Record timestamps are UTC, weights are kilograms, and nutrition macros are grams. The analysis export is not a full backup or an import format. Text cells are escaped and protected against spreadsheet formula interpretation; nothing is uploaded automatically.

Today's food and water comparisons use an illustrative linear 8am–10pm local-time pace, refreshed while the screen is visible. Below 40% of that pace is red; 40–<65% is yellow; at least 65% is green unless the full-day reference is exceeded. Full-day overage thresholds remain in effect. Before 8am no low-pace status is shown, and past days and after 10pm use the full-day reference. This simple schedule is not personalised advice, and the full daily reference stays visible.

Manual logging always available. Request optional Health Connect permissions only when enabled; source attribution and deduplication; graceful unavailable/denied states. Optional Open Food Facts lookup with local cache, verified servings, API and license review. No mandatory backend, accounts, hidden telemetry or automatic health uploads. Disable or exclude sensitive data from automatic Android backup until explicitly designed; user-controlled export and restore via Android document picker. Validate backup format before applying; support complete deletion including local photos and cached personal records.

## Quality
Unit tests for domain calculations, Room migration/integration tests, Compose UI tests where relevant. Check persistence, rotation, navigation, update and multiple display sizes. Build and test commands are in the README. Keep sensitive data and signing keys out of Git.
