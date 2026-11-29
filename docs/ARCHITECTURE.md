# FitGoblin Architecture

Status: proposed, pre-implementation. Validate dependencies and SDK compatibility when scaffolding; no versions or build results are asserted yet.

## Stack
Native Android: Kotlin, Jetpack Compose, customized Material 3, Navigation Compose, ViewModel/StateFlow, Coroutines, Room, DataStore, Gradle Kotlin DSL. WorkManager for deferrable work only. Optional Health Connect and camera/barcode integration in later milestones.

## Boundaries
UI renders immutable screen state and emits actions; ViewModels coordinate use cases; domain logic owns calculations and progression; repositories mediate local database and optional integrations. Room is canonical for logged records and reward events. DataStore stores non-sensitive preferences. Start with a simple app module and packages; split into modules only when justified. Suggested logical groups: core model/database/designsystem/navigation/health/analytics/progression and feature onboarding/dashboard/nutrition/hydration/activity/sleep/weight/journal/quests/achievements/character/settings.

## Persistence
Stable IDs, foreign keys, indexes and explicit migrations. Never use destructive migration as a production fallback. Store timestamps and local-date/time-zone context for daily grouping and DST; store measurements in canonical metric units with explicit conversion/rounding. Missing data is distinct from zero. Use transactions for linked operations. Index record source and external ID to prevent duplicate imports.

Entities: UserProfile, WeightEntry, BodyMeasurement, FoodProduct, NutritionEntry, SavedMeal, Recipe, HydrationEntry, ActivityEntry, SleepEntry, JournalEntry, DailyCheckIn, QuestDefinition, QuestProgress, XPEvent, CharacterProfile, AttributeProgress, AchievementDefinition, AchievementUnlock, CampaignRegion, CampaignProgress, CosmeticItem, InventoryItem, AppSettings. Introduce only what each milestone needs.

## Progression
Pure Kotlin deterministic domain engine, auditable XP ledger with stable event IDs and bounded rewards. Record-derived idempotency; editing/deleting records must not create repeat rewards. Never punish weight increases or missed days. Attributes are fictional game stats. Define level thresholds and daily caps before implementing and test boundaries.

## Integration/privacy
Manual logging always available. Request optional Health Connect permissions only when enabled; source attribution and deduplication; graceful unavailable/denied states. Optional Open Food Facts lookup with local cache, verified servings, API and license review. No mandatory backend, accounts, hidden telemetry or automatic health uploads. Disable or exclude sensitive data from automatic Android backup until explicitly designed; user-controlled export and restore via Android document picker. Validate backup format before applying; support complete deletion including local photos and cached personal records.

## Quality
Unit tests for domain calculations, Room migration/integration tests, Compose UI tests where relevant. Check persistence, rotation, navigation, update and multiple display sizes. Run Gradle tasks only when configured; document exact commands and actual results. Keep sensitive data and signing keys out of Git. Build instructions become concrete once Gradle wrapper exists.
