# Kinhearth Repository Agent Rules

## 1. Software Engineering & SOLID Principles
- **Single Responsibility (SRP):** Keep files small, focused, and modular (aim for under 250–300 lines per file). Separate domain simulation logic, Supabase network DTOs, repository interfaces, state management, and Compose UI components into distinct files.
- **Open/Closed (OCP):** Make game content data-driven. Adding a new pet species, equipment item, building, quest, or biome should require adding a new entry to a strongly-typed Kotlin catalog (`com.kinhearth.domain.catalog`)—not modifying `when` blocks scattered across the UI or resolver.
- **Liskov Substitution (LSP):** All platform implementations (`HealthConnectStepSource`, `MockStepSource`, `NoOpStepSource`) must honor their `commonMain` interface contracts cleanly without throwing `UnsupportedOperationException` at runtime.
- **Interface Segregation (ISP):** Keep interfaces narrow and purpose-built (e.g., `StepSource`, `WorkoutSource`, `TribeRepository`, `InventoryRepository`, `SpriteProvider`) rather than creating bloated "god repositories."
- **Dependency Inversion (DIP):** High-level game logic (`StepResolver`, `QuestAndAchievementService`) must depend only on `commonMain` interfaces—never directly on Android SDKs, Ktor clients, or Supabase concrete classes.

## 2. Strict Typing & Kotlin Conventions
- **Zero Dynamic / Untyped Maps:** Never use `Map<String, Any>` or raw untyped JSON strings for domain models or game state. Use strongly-typed Kotlin `data class` models, `sealed interface` / `sealed class` hierarchies, and `enum class` / `@Serializable` DTOs.
- **Immutability First:** Prefer `val`, immutable collections (`List`, `Map`, `Set`), and pure functions in the domain engine (`StepResolver` takes immutable state + step delta and returns a deterministic `StepResolutionResult`).
- **Explicit Null Safety:** Avoid `!!` (non-null assertions). Handle missing rows, offline states, and unequipped slots explicitly with sealed result types (`Result<T>` or domain `Outcome` sealed interfaces).

## 3. Multiplatform `commonMain` Rules (Strict)
- Keep `composeApp/src/commonMain` strictly free of `android.*`, `java.io.*`, `java.awt.*`, and `javax.*` imports so Android, JVM Desktop, and Wasm Web compile cleanly.
- Use Compose Multiplatform's official `org.jetbrains.compose.resources` (`imageResource` / `painterResource`) with `FilterQuality.None` (nearest-neighbor scaling) so pixel art renders razor-sharp at any DPI.
- All targets (`:composeApp:assembleDebug`, `:composeApp:desktopRun`, `:composeApp:wasmJsBrowserDevelopmentRun`) must compile and run without errors.

## 4. Package Layout
- `com.kinhearth.domain.catalog` — Domain catalogs and entity definitions (`PetSpeciesCatalog`, `BuildingCatalog`, `MonsterCatalog`, `WorldBossCatalog`, `HomesteadCatalog`, `EquipmentCatalog`, `ConsumableCatalog`, `ItemDefinition`).
- `com.kinhearth.ui.sprites` — Core sprite-strip engine (`SpriteSpec`, `HasSprite`, `VillagePropSprites`, `SpriteRegistry`, `SpriteStripAnimator`, `DrawScope.drawSpriteFrame`).
- `com.kinhearth.generated.resources` — Generated Compose Multiplatform `Res` class (`composeApp/src/commonMain/composeResources/`).
- `com.aimfirststudios.walkrpg.*` — Shared domain models, engine math, repositories, presentation ViewModels, and UI screens/components.

## 5. Visual Asset & Rendering Rules (Strict)
- **Never write custom procedural `Canvas` vector drawings** (`drawCircle`, `drawOval`, `drawPath`, `drawRoundRect`) for new pets, monsters, village buildings, homestead cabins, or inventory items.
- **All entity visuals must use `SpriteStripAnimator` / `drawSpriteFrame`:** Every visual entity catalog definition (`PetSpeciesInfo`/`PetSpecies`, `BuildingDefinition`, `MonsterDefinition`, `WorldBossTemplate`, `ItemDefinition`, `CabinTierInfo`, `HomesteadTrophy`) must implement `HasSprite` (`val sprite: SpriteSpec`) pointing to a horizontal PNG sprite strip inside `composeApp/src/commonMain/composeResources/drawable/<resourceKey>.png`.
- **Register every drawable in `SpriteRegistry`:** Map `"<resourceKey>"` to `Res.drawable.<resourceKey>` inside `com.kinhearth.ui.sprites.SpriteRegistry`.
- **100% Sprite Coverage Guardrail (`SpriteRegistryVerificationTest`):** `composeApp/src/commonTest/kotlin/com/kinhearth/ui/sprites/SpriteRegistryVerificationTest.kt` **must pass on every commit** and enforces 100% sprite-strip registration and coverage across all game catalogs (`PetSpeciesCatalog` × all stages, `BuildingCatalog` × all visual tiers, `HomesteadCatalog`, `ItemKey`, `ConsumableCatalog`, `EquipmentCatalog`, `ResourceNodeCatalog`, `MonsterCatalog`, `WorldBossCatalog`, `EnemyCatalog`, `AchievementCatalog`, `DailyChallengeCatalog`, `OnboardingCatalog`, `VillagePropSprites`, and `AdventureSprites`).
- **Render with nearest-neighbor pixel fidelity:** Always render standalone sprites with `SpriteStripAnimator` and `Canvas`-scene sprites with `rememberSpriteBitmaps` + `DrawScope.drawSpriteFrame` using `FilterQuality.None`.
- **Graceful Missing-Asset Fallback Only:** Unregistered `resourceKey`s return `null` from `SpriteRegistry` and automatically render a clean, tinted pixel-style placeholder frame/badge instead of throwing a missing resource exception.
- **Procedural `Canvas` is restricted strictly to:** terrain backgrounds, sky/horizon, dirt paths, stepping stones, pond water ripples, ground shadows, selection rings, particle bursts (sparkles/smoke/hearts/embers/fireflies), progress bars, and day/night lighting overlays.

## 6. Sprite Strip Asset Spec
- Format: Horizontal PNG sprite strip (`width = frameWidthPx * frameCount`, `height = frameHeightPx`), 32-bit transparent RGBA PNG.
- Naming: Strictly lowercase `snake_case` filenames matching `SpriteSpec.resourceKey` (for example, `pet_ember_drake_hatchling.png`, `pet_mosskit_hatchling.png`, `village_campfire.png`).

## 7. Supabase & Database Migration Rules
- **Never Edit Remote Schema Manually:** All database changes must be written as sequential, idempotent SQL migration files in `supabase/migrations/` (following our existing numbering sequence).
- **Atomic Multi-Table Writes:** Any action that moves items or updates shared Tribe state (donations, building upgrades, hex unlocks, pet custody swaps, gift transfers) must use a `security definer` PostgreSQL RPC function rather than multiple sequential client-side `UPDATE` calls.
- **Row-Level Security (RLS):** Every new table must enable RLS (`alter table ... enable row level security;`) and enforce access via `current_player_id()` or `is_tribe_member(tribe_id)`.
