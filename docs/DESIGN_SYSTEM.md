# FitGoblin Design System

The Milestone 1 implementation uses the reference supplied with the build request. A copy of the reference is absent from the repository. Original generated goblin and mountain artwork ships as a WebP resource for the character header.

## Visual identity
Premium dark Android fitness companion with subtle original fantasy RPG art. Friendly green goblin adventurer, orange/brown hood, gear and expressive face. Adult-oriented, not cartoon overload. Charcoal cards, warm orange highlights, restrained textures and consistent typography. No copied franchise assets or flattened mockup screens.

## Tokens
| Token | Hex |
|---|---|
| Background | #101012 |
| Surface | #1B1B1E |
| Elevated | #242428 |
| Border | #343438 |
| Primary | #FF923D |
| Secondary | #D96B24 |
| Achievement | #E9B949 |
| Hydration | #4BA9ED |
| Recovery | #A78BFA |
| Positive | #71D083 |
| Text | #F5F5F5 |
| Muted text | #A1A1AA |

Use semantic color roles and centralized Compose theme tokens. Verify contrast in actual rendered screens; color is not the sole signal. Suggested spacing scale 4/8/12/16/24 dp; radius 12–16 dp; tap targets at least 48 dp. Adapt to screen width and font scaling. Use standard system typography initially, with restrained fantasy display treatments for headings only.

## Screen composition
Home: small branded toolbar, original mascot/level header, XP progress, responsive compact metric grid, weight chart and daily quests. Log: date controls, today's XP, optional achievement, nutrition rings, quick food entry, hydration quick adds, activity and mood/energy. Progress: selectable date ranges, weight/waist charts, habit calendar, badges and character attributes. Achievements and Profile: consistent cards and clear navigation. Bottom tabs: Home, Log, Progress, Achievements, Profile.

## Components
GoblinHeader, XPBar, MetricTile, TrendChart, QuestRow, MacroIndicator, QuickAddButton, AchievementBadge, AttributeBar, SectionHeader, EmptyState and app navigation. Use real state/data; previews and demo mode only for sample stats. Support loading/error/empty states, accessibility, reduced motion and responsive layouts. Use neutral language for body-weight fluctuations and missed habits.

## Art
Original mascot and region illustrations may be added when available. Do not cut UI artwork out of a promotional image as a substitute for functional components. Keep original assets and licenses documented. Avoid generic glassmorphism, excess gradients, oversized headings and decorative clutter.
