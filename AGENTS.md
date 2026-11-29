# FitGoblin — Agent Instructions

## Project identity
FitGoblin is an offline-first native Android health, weight management and habit-tracking application with RPG progression, intended for eventual Google Play publication.

## Sources of truth
Read only the relevant documentation for the current task:
- `docs/PRODUCT_SPEC.md` — product requirements.
- `docs/DESIGN_SYSTEM.md` — visual identity.
- `docs/ARCHITECTURE.md` — architecture and technical decisions.
- `docs/design-reference.png` — primary visual reference when present; report if missing or unreadable.
- `ROADMAP.md` — milestones and status.
- `CHANGELOG.md` — implementation history.

## Technical standards
- Kotlin, Jetpack Compose, Room, offline-first.
- Reusable components; clear UI, domain and data separation.
- Use stable compatible dependencies; avoid unnecessary complexity and mandatory servers.
- Keep health integrations optional; never fabricate measurements or imported data.

## Design rules
- Preserve the original FitGoblin identity: charcoal, warm orange, compact information-rich UI, original fantasy artwork.
- Use centralized design tokens and accessible, reusable components.
- Avoid generic dashboard styling, excessive gradients and unnecessary containers.
- Provide loading, empty and error states; respect reduced motion.

## Health and privacy
- Reward sustainable habits, appropriate recovery and returning after setbacks, not weight loss or calorie restriction.
- Never reward starvation, skipped meals, excessive exercise or hydration, or ignoring pain.
- Never punish missed days or weight fluctuations.
- Health and RPG attributes are not medical diagnoses or clinical measurements.
- Store health data locally by default; optional integrations require consent.
- Never commit secrets, signing keys or actual personal health records.

## Development workflow
- Inspect existing code before changes.
- Work on the requested feature or milestone only; preserve working functionality.
- Avoid unrelated refactoring, unnecessary repository-wide analysis and architecture rewrites.
- Run relevant tests and builds; report actual results and blockers. Never claim unexecuted tests passed.
- Do not implement future milestones unless requested.
- Keep plans and reports concise. Update ROADMAP when status changes and CHANGELOG after implementation; document significant decisions.
- Prefer incremental, testable changes and meaningful commits.
