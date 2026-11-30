# FitGoblin

**Track. Build Habits. Level Up.**

FitGoblin is a native Android, offline-first health and habit companion for adults who enjoy RPG progression. Track weight, nutrition, hydration, activity and recovery; earn progress through sustainable actions, not restrictive eating or rapid weight loss.

## Status
FitGoblin includes local onboarding, weight tracking, habits, training, progress charts, achievements, and profile settings. The Habits tab tracks water, food, sleep, and body measurements. The Training tab tracks steps, cycling, weight lifting, and walking. Recovery and RPG rewards are planned in later milestones.

## Technology
Kotlin, Jetpack Compose, Navigation Compose and Room. Optional Android Health Connect and food barcode lookup in later milestones. No mandatory accounts, servers or subscriptions.

## Project documentation
- [Agent instructions](AGENTS.md)
- [Product specification](docs/PRODUCT_SPEC.md)
- [Design system](docs/DESIGN_SYSTEM.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Roadmap](ROADMAP.md)
- [Changelog](CHANGELOG.md)

## Development
Use JDK 17 or 21, Android SDK Platform 35 and Build Tools 35.0.0. Set `ANDROID_HOME` to the SDK or set `sdk.dir` in an untracked `local.properties` file. Android Studio can sync and run the `app` module on Android 8.0 (API 26) or later.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

The first command writes the debug APK to `app/build/outputs/apk/debug/app-debug.apk`. The second runs the Room persistence test on a connected device or emulator. Pull request builds also provide a `FitGoblin-debug` artifact in GitHub Actions.

To try weight tracking, finish onboarding and select **Log weight** on Home. In **Habits**, use the arrows to browse dates and the edit icon to update or delete an entry. **Progress** shows the weight trend by range. **Profile** lets you change units, a target weight, and weight tracking visibility.

In **Habits**, use the water quick-add buttons or enter a custom amount in mL. In **Training**, use **Log activity** to select cycling, weight lifting, or walking and enter the duration and optional notes. Browse older entries with the date arrows or the history section.

## Privacy and health
Personal health data stays local by default. Optional integrations must be explicitly enabled. FitGoblin is not a medical diagnostic tool; estimates and game attributes are not clinical measurements. No real health data or signing secrets belong in Git.

## License
Not yet selected by the repository owner. No open-source license is implied.

In **Habits**, enter calories and optional protein, carbs, and fat for a named food, sleep duration, steps, or a body measurement. Body measurements include waist, chest, hips, upper arm, thigh, and body fat. Use **Progress → Daily overview** to browse the numbers logged each day. Tap a row for its detailed graph. Use **Metric detail** to choose a range, metric group, and metric, compare with the preceding period, tap a chart for a period value, or open **Show daily details** for individual days. Macro totals represent the values entered, and long chart ranges group days into periods.

## Intake estimates and BMI

In **Profile**, enter height, adult age, sex used for the calculation, and activity level. With a weight entry, FitGoblin estimates maintenance calories using Mifflin–St Jeor. BMI uses weight in kilograms divided by height in metres squared. It is shown as a number without a diagnosis or category.

For water, the general adult drinks reference is 1,600 mL for the female reference and 2,000 mL for the male reference in moderate conditions. Water logs exclude other drinks, so this is an approximate comparison rather than a measure of hydration. Needs vary with climate, activity, health conditions, pregnancy, and medication. You can enter your own calorie and water targets in Profile. Targets can be cleared to return to the estimate.

Colours compare the logged value with the current target. Red means below 80% or above 120%. Yellow means 80–<95% or >105–120%. Green means 95–105%. A day with no entries is shown as missing. Historical days use the current profile settings and the latest weight on or before that day.

## Private Android updates

Open **Profile → App updates**, enter a fine-grained GitHub personal access token scoped to `RobinV87/fitgoblin` with **Actions: Read-only**, then tap **Check for updates**. If a newer signed build is available, tap **Download & install**. Android may ask you to allow installs from FitGoblin, then asks you to confirm the update.

FitGoblin holds the token in memory while the updater screen is open. It sends the token to GitHub’s API and follows the update download redirect without credentials. Only the update controls use the internet. From **Open private builds**, you can also download a ZIP in your signed-in browser and use **Select APK or ZIP**.

The repository owner can enable repeatable signing by setting the private GitHub Actions secret `FITGOBLIN_ANDROID_KEYSTORE_BASE64` to a base64-encoded copy of a dedicated Android debug keystore. It must use the standard debug alias `androiddebugkey` and store/key password `android`. Keep a private backup of that keystore and use it for all future updates. For local builds, set `FITGOBLIN_UPDATE_KEYSTORE` to the path of the same keystore. CI assigns increasing build numbers from the workflow run number.

GitHub build artifacts are private. The in-app check lists newer **FitGoblin-update-<build>** artifacts. An artifact named **FitGoblin-debug** uses the temporary runner key and is excluded from that check. Android only installs an update over a build signed with the same certificate. If your existing preview uses a different certificate, keep it installed while arranging to save or transfer its local records.


## Public Android updates

When the repository is public, **Profile → App updates → Check for public updates** checks GitHub releases without a token. Run **Android debug build** manually with **Require the private update signing key** enabled to build and publish a signed prerelease. The workflow requires the existing `FITGOBLIN_ANDROID_KEYSTORE_BASE64` secret. The first installed release and every later release must use the same key for Android to retain app data during updates.
