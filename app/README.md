# LifeLoop

Offline-first Android life simulation RPG built with Kotlin, Jetpack Compose, and Material 3.

**Current Version:** `0.2.0.0 (Beta)`

## Features

- **Localized Multi-Country Economy:** Play across 8 countries (Japan, United States, United Kingdom, Germany, France, Singapore, Brazil, Indonesia) using canonical FX, tax, healthcare, salary, and cost-of-living profiles.
- **Emigration / Relocation:** Move abroad from age 18 when not in prison. Requires net worth of at least **3x destination annual COL**, charges a relocation fee (`0.5x destination annual COL` converted to your current currency), converts liquid cash and owned assets into the new currency, and requires resigning your current job.
- **Monolithic Chronological Life Feed:** Compact oldest-to-newest event log grouped under a single header per age/step (`January` through `December` in Monthly mode), with automatic scroll to the latest update.
- **Separate Occupation & Assets Sections:** Dedicated top-level **Occupation** (education, job, job market) and **Assets** (**Buy Assets** and **Owned** sub-tabs) screens. Duplicate owned assets roll up into sub-groups showing total count and value, with a detail dialog to inspect and sell individual units.
- **Relationships & Generations:** Family, friends, partners, spouses, children, pets, and multi-generation inheritance with cross-currency normalization.
- **Mini-Games & Time Machine:** Beach Treasure Dig, Gym Workout rep-timing game, and 5-year snapshot rewind.
- **Childhood & Teenage Memory Stories (Ages 0 to 17):** 14 distinct 3-chapter stories (7 Childhood at Ages 0 to 12, 7 Teenage at Ages 13 to 17 before college). One story per phase is picked purely at random; finishing Chapter 3 always awards its unsellable Keepsake (0% inheritance tax, unaffected by emigration FX/fees). All 14 keepsakes share **Assets > Owned > Memories** with a single shared limit of 3 active slots, auto-activation when slots are free, and a manual swap picker when full.
- **Education, Campus Choice & Orphanage System:** Select from 3 schools/campuses at Elementary (6), Middle School (12), High School (15), University (48 mo), and Grad School (24 mo). Choosing the **Parents' Pick** is auto-approved; other picks roll parental approval from GPA, closeness, generosity, scholarship, and tuition gap. Rejected schools are blocked for that year with no dropout option until accepted and enrolled. College self-pay, merit scholarships, and 4% APR student loans bypass parental consent entirely. Includes a **Raised as Orphan** creator toggle and orphanage care (no school choice while in care, mandatory until age 16, stay-or-leave choice at 16, hard cap at age 22).
- **Hybrid Market & Trading Desk (BitLife + OpenLifeSim):** 38 live instruments across 6 asset classes (8 Blue-Chip Stocks, 6 Penny Stocks, 6 Funds/ETFs, 6 Bonds with maturity/coupons/default risk, 8 randomized Crypto Coins with hype/rug-pull risk, and 4 Commodities). Driven by global macro regimes (Expansion, Boom/Bubble, Stagflation, Recession, Crash, Recovery), interest rates, inflation, 36-tick OHLC price history charts, Market/Limit Buy/Take Profit/Stop Loss/DCA orders, DRIP dividend reinvestment, FIFO short-term vs. long-term capital gains tax with annual tax-loss harvesting, 3-tier Financial Advisors, 30+ dynamic news headlines, NPC opinions, insider-trading Crime/Karma events, watchlist alerts, and custodial investing from age 13 (parental approval required for safe classes; orphans unlock trading at age 18).
- **100 Age-Accurate General Events & Rolling Quota:** 100 distinct general random events across infants/toddlers (0 to 3, strictly home/sensory with zero money or errands), early childhood (4 to 6), kids (7 to 12), teens (13 to 17), general adults (18 to 59), career-field-specific roles (Tech, Finance, Medicine, Law, Arts & Media, Hospitality & Trades), and seniors (60+). Capped at an exclusive **4 general events per rolling 12 months** with an 18-event no-repeat cooldown. Story chapters, orphanage decisions, and school pickers stay strictly outside the quota, and multiple events in one turn resolve sequentially through a FIFO queue (`Event 1 of N`).
- **Dev Mode:** Hidden testing console with toggles for **Bypass All Events** (skips blocking decision popups, queued events, random illnesses, and tragedies while keeping the life feed updating), **God Mode**, **Free Time Machine**, and **Unlock All Careers**.

## Version Naming System

LifeLoop uses a 4-segment `Version.Iteration.Build.Patch (Stage)` scheme:

| Segment | Meaning | When to Increment |
| :--- | :--- | :--- |
| **`Version`** | Major platform milestone | Fundamental system-wide architectural rewrites |
| **`Iteration`** | Major feature milestone | Major new features or cross-platform milestones |
| **`Build`** | Revamp milestone | Major visual, UX, or gameplay revamps |
| **`Patch`** | Maintenance patch | Minor updates, functions, bug fixes, and documentation refinements |

During active early development, builds use the **`0.1.x.x (Beta)`** track. The displayed version in Settings and Stats reads directly from `BuildConfig.VERSION_NAME` in `app/build.gradle.kts`.

### Recent Milestones

- **`0.2.0.0 (Beta)`:** Reworked the economy and trading system into a **BitLife + OpenLifeSim hybrid Trading Desk**: 38 live canonical-FX instruments across 6 classes (Blue-Chip Stocks, Penny Stocks, Funds/ETFs, Bonds, randomized Crypto, Commodities), macro regimes/rates/inflation, 36-tick Line & OHLC charts, Market/Limit/TP/SL/DCA orders, DRIP, FIFO short-term (`taxRate`) vs. long-term (`0.5x taxRate`) capital gains tax with annual tax-loss harvesting, municipal bond tax exemption, 3-tier Financial Advisors, dynamic news desk, NPC opinions, insider-trading Crime/Karma risk, legacy investment migration, and age 13 custodial investing (parental approval for safe classes; orphans unlock at age 18).
- **`0.1.5.0 (Beta)`:** Overhauled general random events to **100 distinct, age-accurate events** (including strict home/sensory infant and toddler events with zero cash or errand prompts, plus career-field-specific events and senior events). Replaced the 1-event-per-turn cap with an exclusive **4-per-12-month rolling quota** for general events, kept Childhood/Teenage Memory Stories and orphanage/school decisions strictly outside the quota, added a FIFO `pendingDecisionQueue` with an `Event 1 of N` badge on the decision card, and added an 18-event repeat cooldown.
- **`0.1.4.1 (Beta)`:** Switched game timeline clock labels from `Age X` to `Year X` across all modes (with full month names in Per Semester mode: `Year X, January (S1)` / `Year X, July (S2)`), kept `Age X` for NPC ages in Relationships, and snapped the first Age Up from Year 0 directly to `Year 1, January` in Monthly and Per Semester modes.
- **`0.1.4.0 (Beta)`:** Added full school and campus choice (Elementary 6, Middle School 12, High School 15, University 48 mo, Grad School 24 mo) with Parents' Pick, transparent parental approval checks (GPA, closeness, generosity, scholarship, tuition gap), blocked retries for declined picks, post-enrollment dropout rules, dynamic GPA with Study Harder, 4% APR student loans with 10% auto-pay after graduation, college self-pay bypass, **Raised as Orphan** Character Creator toggle, and orphanage care lifecycle (mandatory until 16, optional until 22).
- **`0.1.3.0 (Beta)`:** Added 7 complete 3-chapter Teenage Memory Stories (ages 13, 15, and 17, capped before college) and 7 new Keepsakes wired across career, university, workouts, aging, emigration, relationships, volunteering, and lottery/beach activities. Unified all 14 keepsakes into a single shared **Assets > Owned > Memories** category sharing 3 active slots with era labels.
- **`0.1.2.1 (Beta)`:** Synced Home Menu and About dialog version labels to `BuildConfig.VERSION_NAME`, fixed Avatar Studio edits being discarded on return to Character Creator, and kept active-life snapshots so Time Machine allows chained 60-month rewinds (capped at 60 months per jump).
- **`0.1.2.0 (Beta)`:** Added 7 complete 3-chapter Childhood Memory Stories (ages 0 to 12, pure random, 1 per childhood, guaranteed keepsake unlock), global **Memories** category inside **Assets > Owned** (max 3 active, auto-activation when slots are free, manual deactivate picker when full, unsellable, 0% inheritance tax), and wired all 7 keepsake effects into the simulation engine.
- **`0.1.1.1 (Beta)`:** Fixed Bypass All Events so the monolithic life feed keeps updating while skipping blocking popups and random drama; split **Occupation** and **Assets** into completely separate top-level screens.
- **`0.1.1.0 (Beta)`:** Mockup UI revamp, monolithic auto-scrolling life feed with month names, canonical `CountryProfile` FX hydration fix, split/grouped asset management, Dev Mode rename with Bypass All Events, country emigration, and initial README.

## Architecture

- **UI:** Jetpack Compose, Material 3, Navigation Compose, `StateFlow` / `collectAsStateWithLifecycle`
- **State & Logic:** MVVM (`GameViewModel`), pure Kotlin simulation engine (`SimulationEngine`, `MarketEngine`, `MarketCatalog`, `MarketNews`, `MarketAdvisor`, `GeneralEvents`, `EarlyGeneralEvents`, `AdultGeneralEvents`, `EducationSystem`, `SimulationCatalog`, `MiniGameEngine`)
- **Persistence:** Room + Moshi JSON serialization (`LifeJsonCodec`) and Preferences DataStore (`SettingsDataStore`)

## Build & Test

Run local unit tests:

```bash
./gradlew :app:testDebugUnitTest
```

Build debug APK:

```bash
./gradlew :app:assembleDebug
```
