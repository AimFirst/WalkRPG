## Game Design Document: **Kinhearth**

**Genre:** Fantasy Step-Driven Idle RPG & Co-op Tribe Builder

**Target Platforms:** Android (Pixel 10a), Wear OS (Pixel Watch 5), Desktop (JVM), Web (Wasm)

**Tech Stack:** Kotlin Multiplatform (KMP), Compose Multiplatform, `supabase-kt` (v3.9.0), Android Health Connect (`connect-client` 1.1.0 stable)

---

### 1. Vision & Design Pillars

1. **Movement Fuels Discovery; Couch Time Fuels Strategy:** Real-world walking and workouts resolve combat, gather raw fantasy materials, hatch eggs, and clear mist from the map. Sitting on the couch is for forging gear, brewing potions, dispatching pets on timed expeditions, and tending to companions.
2. **Two-Speed Pacing (Fast Individual, Deep Tribe):** Individual players get rapid, daily dopamine hits (gear upgrades, skill levels, pet bond milestones every walk) while the shared **Tribe** works together on a multi-month campaign across escalating fantasy tiers so nobody hits "endgame" in two weeks.
3. **Zero-Friction Co-op:** Tribe members play on their own schedules. Steps taken at soccer practice, at work, or on weekend hikes pool into shared Tribe progress, shared eggs, and shared territory without requiring simultaneous online play.
4. **Zero-Bill, Local-First Architecture:** Built on Supabase's card-free Free tier with Row-Level Security (RLS) and local SQLite caching so the game works offline and can never incur surprise cloud charges.

---

### 2. Core Gameplay Loop

#### A. Active Loop (On Your Feet)

1. **Assign Focus:** Before walking, pick an unlocked hex tile on the Tribe map (e.g., *Tier I Whispering Woods* or *Tier III Mithril Crags*) and equip your active **Partner Pet**.
2. **Accumulate Steps & Workouts:** Your Pixel Watch 5 and Pixel 10a passively log steps and workout sessions into Android Health Connect.
3. **Cash In & Resolve:** Opening the app reads the step delta via Health Connect's `aggregate()` API. Every 50–100 steps triggers an automated encounter or gathering action:
* **Gathering & Combat:** Defeat fantasy creatures (wolves, swamp hydras, crystal golems) and harvest tier-scaled timber, ore, herbs, and monster parts.
* **Workout Overdrive:** Logged workouts or high-intensity activity grant **Overdrive Charges** (2x XP and boosted rare egg drop rates for the next 2,500 steps).
* **Tribe Scouting Points:** Simultaneously, 100% of your steps also generate **Scouting Points** used to dispel the mist on adjacent fog-covered hexes.



#### B. Passive & Interactive Loop ("Couch Mode")

1. **The Tribe Forge & Alchemy Lab:** Queue real-time crafting timers (15 min – 4 hours) to smelt ores, forge weapons/armor, and brew pet treats. A quick timing/rune mini-action at craft start can upgrade item quality (*Standard $\rightarrow$ Masterwork*).
2. **Sanctuary Expeditions:** Dispatch non-active pets from the **Tribe Sanctuary** on 2-to-8-hour passive missions to unlocked hexes. Matching pet elements (Flame, Moss, Stone, Frost, Astral) to the biome yields bonus loot.
3. **Pet Care & Bonding:** Feed crafted treats, play quick affection mini-interactions, and equip cosmetic accessories. Higher bond levels boost the pet's passive buff during real-world walks.
4. **Combat Gambits:** Configure skill rotations and potion thresholds (*"Drink Healing Draught below 40% HP"*) to conquer higher-tier monster hexes.

---

### 3. Progression Systems

#### Individual Progression ("Trailblazer")

* **4 Specialization Paths:** **Pathfinder** (faster hex scouting), **Forager** (rare herbs & egg drops), **Artisan** (craft speed & masterwork chance), and **Beast-Tamer** (pet XP & expedition yields). Players level all four independently through usage.
* **4 Gear Slots:** **Boots** (steps-per-action efficiency), **Pack** (loot capacity & drop bonus), **Weapon** (combat power for higher-tier hexes), and **Relic/Lantern** (rare encounter chance).
* **Partner Pet:** One active pet travels with you, gaining Bond XP from your personal steps and evolving through 3 stages (*Hatchling $\rightarrow$ Juvenile $\rightarrow$ Guardian*).

#### Tribe Progression (Shared Co-op World)

* **Tiered Fantasy Hex Map:** Concentric rings of procedural/handcrafted fantasy hexes radiating from the Tribe's **Citadel**.
* Unlocking outer rings costs exponentially more Scouting Points (*Tier I: 1,000 steps $\rightarrow$ Tier III: 15,000 $\rightarrow$ Tier V: 100,000*).
* Higher tiers repeat familiar biomes (*Forest, Swamp, Cavern, Peaks*) at elevated fantasy grades (*Whispering Woods $\rightarrow$ Enchanted Elderwood*), dropping stronger materials and spawning tougher monsters.


* **Shared Citadel Buildings:** Tribe members donate gathered resources to upgrade the **Blacksmith**, **Alchemy Lab**, **Pet Sanctuary**, and **Watchtower** (10+ tiers each), unlocking Tribe-wide passive perks.
* **Co-op Hatchery & Sanctuary:** Rare eggs discovered on hexes can be placed in the **Shared Incubator**, where every Tribe member's steps count toward hatching. Hatched pets live in the Sanctuary for anyone to care for, name, and send on expeditions.

---

### 4. Technical Architecture

| Layer | Technology | Role |
| --- | --- | --- |
| **Shared Core (`commonMain`)** | Kotlin + Compose Multiplatform | Game simulation, XP/combat math, hex grid renderer (`Canvas`), local SQLite cache, and UI screens. |
| **Backend & Sync** | `supabase-kt` v3.9.0 (Auth, PostgREST, Realtime) | Stores `tribes`, `players`, `explored_hexes`, `pets`, `inventory`, and `crafting_queues` with RLS policies. |
| **Android Client** | Jetpack Compose + Health Connect SDK `1.1.0` | Reads aggregated step deltas (`StepsRecord`) and workout sessions (`ExerciseSessionRecord`); syncs state to Wear OS. |
| **Wear OS Companion** | Jetpack Compose for Wear OS + Tiles API | Glanceable Pixel Watch 5 Tile showing active Partner Pet sprite, daily step progress ring, and 1-tap "Cash In" trigger. |
| **Desktop / Web** | Compose Multiplatform (JVM / Wasm) | Wide-screen "Citadel & Sanctuary" client for couch crafting, map planning, and family members on laptops/tablets. |

---

### 5. Development Roadmap & Priorities

#### Phase 1: MVP — "Walk, Gather & Hatch" *(Priority: Highest — Target: 2–3 Weekends)*

*Goal: Prove the core step-to-RPG loop on your Pixel 10a with real cloud persistence.*

* **Auth & Profile:** Supabase email/password or Google Sign-In; single Tribe creation and invite code join.
* **Health Connect Integration:** Permission flow + `aggregate()` step delta reader (with a debug "+500 steps" button for fast desk testing).
* **Core Step Loop:** Select between 2–3 starter Tier I hexes; cash in steps to gain XP, gather 3 basic resources (Timber, Stone, Berries), and resolve simple auto-combat.
* **Starter Pet System:** Hatch 1 starter egg via steps, display an animated 2D sprite on the home screen, and feed it berries to level it up.
* **Basic Gear:** Craft and upgrade 2 gear slots (Boots & Weapon) using gathered resources.

#### Phase 2: Co-op Tribe & Couch Mode *(Priority: High — Target: Weeks 4–6)*

*Goal: Make the game fun for your daughter/family to play together and worthwhile to open on the couch.*

* **Interactive 2D Hex Map:** Pan/zoom Compose `Canvas` hex grid with fog-of-war clearing using shared Tribe Scouting Points and Tier I–III progression.
* **Tribe Sanctuary & Shared Incubator:** Co-op egg hatching, pet naming, multiple pet species with elemental affinities, and 2-to-8-hour passive Sanctuary expeditions.
* **Real-Time Crafting Queues:** Forge & Alchemy Lab timers so crafting ticks down while off your feet, plus basic combat gambits (auto-potion triggers).
* **Supabase Realtime Feed:** Live Tribe log showing when someone clears a hex, hatches a pet, or levels up.

#### Phase 3: Wear OS & Multi-Platform Polish *(Priority: Medium — Want to Have)*

*Goal: Seamless wrist glanceability and big-screen couch play.*

* **Pixel Watch 5 Tile:** Wear OS Tile + Wearable Data Layer sync displaying your active Partner Pet, step progress ring, and quick step cash-in.
* **Workout Overdrive Multipliers:** Read Health Connect `ExerciseSessionRecord` to award Overdrive buffs after soccer games or strength sessions.
* **Desktop & Web Clients:** Package the Compose Multiplatform JVM desktop app and Wasm web build for managing the Sanctuary and map from a computer.
* **Citadel Building Upgrades:** Multi-tier shared buildings (Sanctuary, Forge, Watchtower) that visually evolve on the central map tile.

#### Phase 4: Expansion & Depth *(Priority: Low — Maybes / Future Ideas)*

*Goal: Long-term variety once the core family loop is humming.*

* **Weekly Tribe Migrations / World Bosses:** 7-day collective step and resource bounties with cosmetic banners and rare variant eggs.
* **Pet Breeding / Fusion:** Combine two max-bond Sanctuary pets to discover rare hybrid fantasy companions.
* **Personal Homestead Customization:** Individual tent/cabin plots inside the Citadel that players decorate with crafted trophies.
* **Friend Tribes & Trading:** Expand invite codes for friends, allowing asymmetric resource gifting or friendly weekly step challenges.