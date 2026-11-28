# Kinhearth

**Kinhearth** is a fantasy step-driven idle RPG and co-op Tribe builder built with **Kotlin Multiplatform (KMP)** and **Compose Multiplatform**.

> *"Movement Fuels Discovery; Couch Time Fuels Strategy."*
> Real-world walking and workouts resolve encounters, gather fantasy materials, hatch eggs, and generate Scouting Points for your Tribe—while couch time is for forging gear, tending companions, and pooling resources with family and friends.

For the full game vision and multi-phase design, see [docs/GDD.md](docs/GDD.md).

---

## Design Pillars

- **Movement Fuels Discovery; Couch Time Fuels Strategy:** Steps taken throughout the day translate into RPG progression, loot, and Tribe scouting; downtime is for crafting, pet care, and strategy.
- **Two-Speed Pacing:** Rapid daily individual progression (XP, gear tiers, pet bond milestones) paired with long-term shared Tribe growth.
- **Zero-Friction Co-op:** Tribe members play on their own schedules—every walk contributes Scouting Points, shared eggs/pets, and donated materials without requiring simultaneous online play.
- **Zero-Bill Cloud Architecture:** Built on Supabase's Free tier with PostgreSQL Row-Level Security (RLS) and atomic RPCs ([supabase/migrations/001_phase1_init.sql](supabase/migrations/001_phase1_init.sql)).

---

## Current Status: Phase 1 (MVP — *"Walk, Gather & Hatch"*)

Phase 1 proves the core step-to-RPG loop on **Android** with real Supabase persistence and a modular `commonMain` core ready for future Desktop, Web, and Wear OS targets.

### Implemented Features
- **Auth & Tribe Onboarding:**
  - Email/password sign-in and sign-up via Supabase Auth (`auth-kt`), with automatic `players` row creation on first login.
  - Found a new Tribe (generates a shareable `KH-XXXXXX` invite code and places a starter **Mystery Egg** in `pets` / `pet_custody`) or join an existing Tribe by invite code.
  - Includes an offline **Local Desk Sandbox** mode when Supabase credentials are not yet configured in `local.properties`.
- **Camp & Adventuring Home:**
  - Displays player level/XP, gear tiers, and personal pack inventory (`oak_wood`, `river_stone`, `sunberry`).
  - Choose between two Tier I starter zones: **Whispering Woods** (timber & Sunberry bias) or **Mossy Quarry** (River Stone bias).
  - Reads step deltas via Android **Health Connect** (`StepsRecord.COUNT_TOTAL` aggregation) or queues desk test steps via **+500 Debug Steps**, then resolves actions at `max(10, 50 - (bootsTier - 1) * 2)` steps per action using `StepResolver`.
  - **Animated 2D Companion Widget:** Custom Compose `Canvas` sprite that progresses through *Mystery Egg → Hatchling → Juvenile → Guardian*, reacts to taps and `sunberry` treats, and swaps between your active partner slot and the Tribe Sanctuary via the `set_active_partner_pet` RPC.
- **Forge & Storehouse:**
  - Reforge personal **Boots** (faster steps-per-action) and **Weapon** (more XP/action & harvest crits) using gathered `oak_wood` and `river_stone`.
  - View the shared Tribe Storehouse (`tribe_inventory`) and donate personal materials atomically via the `donate_to_tribe` Postgres RPC.

---

## Tech Stack & Architecture

| Layer | Technology | Purpose |
| --- | --- | --- |
| **Shared Core (`composeApp/src/commonMain`)** | Kotlin `2.4.21` + Compose Multiplatform `1.10.2` | Domain engine (`StepResolver`, `PetProgression`, `LevelProgression`, `GearUpgradeCalculator`), `@Serializable` DTOs, repositories, `KinhearthViewModel`, and Material 3 + `Canvas` UI. Strictly free of `android.*` / `java.*` imports. |
| **Android Target (`composeApp/src/androidMain`)** | Health Connect SDK `1.1.0` + Ktor OkHttp `3.6.2` | `HealthConnectStepSource` (`StepsRecord` aggregation), permission flow in `MainActivity`, and `BuildConfig` credential injection. |
| **Backend** | `supabase-kt` `3.9.0` (Auth + PostgREST + RPC) | Normalized PostgreSQL schema (`players`, `tribes`, `tribe_members`, `player_inventory`, `tribe_inventory`, `pets`, `pet_custody`) with RLS policies. |

### Project Layout
```text
├── composeApp/
│   ├── src/commonMain/kotlin/com/aimfirststudios/walkrpg/
│   │   ├── config/         # Expect/actual platform config
│   │   ├── data/           # DTOs, Supabase repositories, local sandbox backend
│   │   ├── domain/         # Models, StepSource, StepResolver, progression math
│   │   ├── presentation/   # KinhearthViewModel & UI state
│   │   └── ui/             # Theme, CompanionCanvasWidget, Auth/Camp/Forge screens
│   ├── src/androidMain/    # MainActivity, HealthConnectStepSource, AndroidManifest
│   └── src/commonTest/     # StepResolver & Phase 1 game-loop unit tests
├── docs/GDD.md             # Full Game Design Document (Phases 1–4)
├── supabase/migrations/    # 001_phase1_init.sql schema, RPCs, and RLS policies
└── local.properties.example
```

---

## Local Setup

1. **Provision Supabase:**
   - Create a Supabase project and run [supabase/migrations/001_phase1_init.sql](supabase/migrations/001_phase1_init.sql) in the SQL Editor.
2. **Configure Local Properties:**
   - Copy `local.properties.example` to `local.properties` and populate your Android SDK path and Supabase credentials:
     ```properties
     sdk.dir=/path/to/Android/sdk
     SUPABASE_URL=https://your-project-ref.supabase.co
     SUPABASE_ANON_KEY=your-supabase-anon-key
     ```
   - *(Optional)* If you leave the placeholder Supabase values in `local.properties`, you can still launch the app and tap **Start Local Desk Sandbox** to test the full Phase 1 loop immediately.
3. **Build & Test:**
   ```bash
   ./gradlew :composeApp:assembleDebug
   ./gradlew :composeApp:testDebugUnitTest
   ```

---

## Roadmap (from [docs/GDD.md](docs/GDD.md))

- **Phase 1 (Complete):** Core Android MVP — Auth, Tribe founding/joining, Health Connect + Debug step resolution, starter Mystery Egg hatching, animated 2D companion, Boots/Weapon forging, and Tribe Storehouse donations.
- **Phase 2:** Interactive 2D Hex Map with fog-of-war, Shared Incubator & Sanctuary Expeditions, real-time Forge/Alchemy crafting queues, combat gambits, and Supabase Realtime Tribe feed.
- **Phase 3:** Wear OS companion Tile, Health Connect workout Overdrive multipliers (`ExerciseSessionRecord`), Desktop (JVM) & Web (Wasm) clients, and multi-tier Citadel buildings.
- **Phase 4:** Weekly Tribe Migrations / World Bosses, pet fusion, homestead customization, and friend Tribe trading.
