# FitGoblin — Product Specification

Status: planned, not implemented. This specification consolidates the original development brief. See ROADMAP.md for sequencing; AGENTS.md governs implementation. See DESIGN_SYSTEM.md and ARCHITECTURE.md for detailed standards.

## 1. Vision
FitGoblin is a native Android, offline-first weight management, nutrition, fitness and habit companion with RPG progression. Tagline: Track. Build Habits. Level Up. Combine the practical functionality of a food diary, activity tracker and habit journal with original fantasy adventures, achievements and character development. Intended for eventual Google Play publication; no copied franchise characters or assets.

## 2. Visual identity
Use docs/design-reference.png when available; report if unavailable. Recreate the UI with real interactive components, not a flattened screenshot. Dark charcoal, warm orange, gold achievements, blue hydration, purple recovery, restrained green, compact readable cards, consistent spacing, accessible typography and subtle fantasy styling. Original adult-oriented friendly green goblin with pointed ears, orange/brown adventuring clothes and expressive personality; eventually unlock outfits/equipment. See DESIGN_SYSTEM.md.

## 3. Architecture
Kotlin, Jetpack Compose, customized Material 3, Room, Coroutines, StateFlow, ViewModel, Navigation Compose, DataStore, optional Health Connect, WorkManager where appropriate, Gradle Kotlin DSL. Stable compatible dependencies; separate UI, domain, data, health integrations, nutrition, analytics and progression. Avoid unnecessary architecture complexity; adapt to existing repo.

## 4. Offline and privacy
Core functionality works without internet, accounts, authentication, paid APIs, cloud databases or subscriptions. Local health records; JSON backup/restore, CSV export, migrations, complete deletion, opt-in integrations. Do not commit real health data. Internet only for optional lookup and explicitly enabled features.

## 5. Onboarding
Character name, preferred units, optional current/target weight, height, age and activity level only as necessary, preferred activities, personal goals and optional nutrition targets. Skip optional fields. Goals: sustainable weight management, maintenance, fitness, movement, habits and sleep. Independently disable weight and calorie tracking. Explain estimates and avoid aggressive deficits or automatic unsafe targets; do not provide medical advice.

## 6. Navigation
Five tabs: Home, Log, Progress, Achievements, Profile. Preserve relevant screen state and correct Android back behavior.

## 7. Dashboard
Character header, mascot, name, level, current XP and next level bar, optional goal progress. Customizable grid: current weight, 7-day average, total weight change, calories, protein, hydration, steps, sleep, activity minutes and habit consistency. Compact trend chart. Daily quests with icon, description, completion, XP and progress. Quick logging for weight, food, water, activity, mood. Allow hiding modules; avoid excessive scrolling.

## 8. Nutrition
Daily diary by breakfast, lunch, dinner, snacks, drinks. Entries: name, serving amount/unit, energy, protein, carbs, fat, fibre, sugar, optional sodium/salt, timestamp and meal category. Manual food creation, quick calorie entry, recent/favourite foods, saved meals, recipes, reusable portions, copy previous meals, totals and weekly averages, edit/delete. Grams and ml primary; macro rings/bars. Never reward eating below target or exercise to compensate for food.

Optional camera barcode scanner: local lookup first, then optional Open Food Facts lookup, user confirms product and serving, cache confirmed data for offline use. Manual fallback. Prioritize Dutch/EU foods. Verify current provider API, attribution and licensing before integration; never invent nutrition data.

## 9. Weight
Historical measurements (kg/lb), timestamp, notes, edit/delete, 7-day rolling and monthly averages, baseline/current/optional goal, change and historical trends. Chart ranges 7/30/90 days, 6 months, 1 year, all time. Neutral fluctuations; no XP penalty or failure framing. Distinguish missing data from zero.

## 10. Body measurements
Optional waist, chest, hips, upper arms, thighs and body fat percentage. History and trends. Optional private local progress photos, no automatic uploads.

## 11. Hydration
Configurable quick adds (150/250/500 ml/custom), reusable containers, user-set goals, daily/history totals. No excessive consumption encouragement.

## 12. Activity
Manual walking, cycling, running, strength training, swimming, hiking, stretching and custom activities. Duration, distance, optional intensity/estimated expenditure, notes, timestamp. Daily/weekly/monthly stats. GPS not required. Optional Health Connect imports steps, walking distance, exercise, sleep, weight and active energy if supported and authorized; least privilege, source labels, deduplication including XP; fully usable without permissions.

## 13. Sleep and recovery
Duration, bedtime, wake time, subjective quality, energy, rest days and notes. Optional Health Connect import. Reward appropriate recovery and consistency; do not diagnose sleep disorders or equate duration with medical sleep quality.

## 14. Progression
Deterministic configurable engine; auditable XP event ledger: unique ID, source, XP, timestamp, associated record ID and category. Initial balance: daily check-in 10, meal log 15, planned walk 30, workout 50, recovery 20, daily quest 25, weekly quest 150, campaign chapter 300. Apply daily limits, deduplicate, prevent repeat farming and never remove earned XP for missed days. Derive levels from accumulated XP. Never reward starvation, rapid weight loss, excessive exercise/water, skipped meals or ignoring pain/illness. Attribute XP/level, progress, related actions and history: Strength (appropriate resistance), Endurance (aerobic activity), Vitality (balanced routines), Discipline (participation), Recovery (rest). Attributes are game mechanics, not clinical measures.

## 15. Character
Name, level, equipped title, attributes, unlocked equipment, achievements. Future cosmetics: headgear, clothes, armour, boots, backpacks, accessories, pets, backgrounds. Unlock via sustainable habits, not purchased advantages; no pay-to-win.

## 16. Quests
Daily: check-in, breakfast log, planned walk, balanced meal preparation, mood, recovery. Weekly: three planned movement sessions, meal logs on five chosen days, bedtime routine, review, meal prep. Custom quests: name, description, frequency, criteria, start/end dates, bounded XP, attribute. Rest days, rescheduling, accessibility adjustments, no punishment. Automatic completion from relevant records where possible.

## 17. Adventure
Original regions: Starting Burrow, Emberwood Forest, Ironfoot Mountains, Recovery Springs, Citadel of Resolve, Adventurer's Guild. Each has artwork/icon, narrative, quest chapters, cosmetics, completion criteria, title. Chapters progress through sustainable actions (e.g. check-ins, planned movement, recovery days), never specific body weight. No full combat or fantasy simulation in v1.

## 18. Achievements
Consistency: First Check-In, Seven Days of Adventure, Thirty Days of Progress, Back on the Road. Activity: First Walk, Explorer, Ironfoot, Trailblazer. Nutrition: First Food Journal, Meal Planner, Kitchen Alchemist. Recovery: Rested Adventurer, Recovery Apprentice, Balanced Hero. Exploration: First Campaign Chapter, Emberwood Explorer, Guild Initiate. Each has stable ID, name, description, icon, category, rarity (bronze/silver/gold/legendary), criteria, progress, unlock timestamp. Celebrate returning after missed periods; avoid rigid streak punishment.

## 19. Analytics
Weight and body measurements, activity, nutrition, hydration, sleep, attributes, XP, habits, achievements. Weekly/monthly reports: average weight, rolling change, movement time, average sleep, habits completed, XP, attribute development, unlocks. Missing is not zero; no unsupported medical conclusions.

## 20. Journal
Optional quick-entry mood, energy, motivation, hunger, stress, observations, victories and challenges. Search and calendar navigation; local unless explicitly exported.

## 21. Widgets and notifications
Home widgets: quests, level, hydration quick add, steps, quick logging. Optional local check-in, meal, hydration, planned activity and weekly review reminders; configurable, quiet hours, easy disable, no guilt language.

## 22. Settings
Metric/imperial, language, dark/optional light theme, notifications, dashboard customization, nutrition settings, Health Connect permissions and data sources, goals, backup/restore, CSV export, privacy, complete deletion, version, open-source acknowledgements. Prepare English/Dutch localization, Dutch dates and decimal formatting.

## 23. Data model
UserProfile, WeightEntry, BodyMeasurement, FoodProduct, NutritionEntry, SavedMeal, Recipe, HydrationEntry, ActivityEntry, SleepEntry, JournalEntry, DailyCheckIn, QuestDefinition, QuestProgress, XPEvent, CharacterProfile, AttributeProgress, AchievementDefinition, AchievementUnlock, CampaignRegion, CampaignProgress, CosmeticItem, InventoryItem, AppSettings. Stable IDs, relationships, indexes, migrations, appropriate precision, time zones/local dates/DST, source deduplication. See ARCHITECTURE.md.

## 24. UX quality
Empty/loading/error states, validation, accessible descriptions, destructive confirmations, consistent navigation, meaningful feedback, reduced motion. Sparing XP/quest/achievement/level/campaign animations. Common logging in few taps. No hardcoded production stats; sample data only in previews or explicit demo mode.

## 25. Publication
No mandatory accounts, trackers, data sale, hidden analytics, automatic health uploads or unnecessary permissions. Privacy documentation and third-party disclosure. Verify applicable Google Play health and billing policies before release. Free initially with optional supporter/donation mechanism in future; no essential tracking paywall. Do not implement payments in MVP unless requested.

## 26. Milestones
1. Foundation: architecture, build, theme, navigation, Room, onboarding, dashboard/settings, weight entries/trend and persistence.
2. Daily logging: food/custom foods, nutrition, hydration, manual activity, log, journal, saved meals.
3. RPG: ledger, levels, attributes, daily/weekly quests, achievements, profile.
4. Integration/analytics: Health Connect, barcode/Open Food Facts, sleep, body measurements, weekly reports, advanced charts, backup/restore.
5. Adventure: regions, chapters, cosmetics, customization, original narratives, progress.
6. Release: accessibility, performance, automated tests, EN/NL, privacy, release config, icons, store assets, AAB.

## 27. Testing
Unit/integration/UI tests: XP/levels/quests/deduplication/achievements, rolling averages, nutrition, units, migrations, backup/restore, Health Connect deduplication. Persistence across restart, rotation, navigation, update. Multiple screen sizes. Report actual executed results, never invent a pass.

## 28. Repository
README, AGENTS, ROADMAP, CHANGELOG, CONTRIBUTING, LICENSE after owner selection, docs/ARCHITECTURE.md, DESIGN_SYSTEM.md, DATA_MODEL.md, PROGRESSION_ENGINE.md, PRIVACY.md, design-reference.png. Document build requirements, decisions, implementation, limitations and milestones; meaningful commits. No signing keys, credentials, personal health records or generated build artifacts.

## 29. Implementation instruction
Inspect existing repository and reference. Update docs, establish design system and implement Milestone 1 only first. Build, run available tests, fix failures, document status. Preserve working functionality and avoid unrelated refactors. Report features, architecture, changed files, actual builds/tests, APK location if built, limitations and next milestone. Prioritize working, polished increments over superficially implementing every feature.