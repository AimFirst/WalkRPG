# Kinhearth Repository Agent Rules

## 1. Multiplatform `commonMain` Rules (Strict)
- Keep `composeApp/src/commonMain` strictly free of `android.*`, `java.io.*`, `java.awt.*`, and `javax.*` imports so Android, JVM Desktop, and Wasm Web compile cleanly.
- Use Compose Multiplatform's official `org.jetbrains.compose.resources` (`imageResource` / `painterResource`) with `FilterQuality.None` (nearest-neighbor scaling) so pixel art renders razor-sharp at any DPI.
- All targets (`:composeApp:assembleDebug`, `:composeApp:desktopRun`, `:composeApp:wasmJsBrowserDevelopmentRun`) must compile and run without errors.

## 2. Package Layout
- `com.kinhearth.domain.catalog` — Domain catalogs and entity definitions (`PetSpeciesCatalog`, `BuildingCatalog`, `MonsterCatalog`, `WorldBossCatalog`, `HomesteadCatalog`, `EquipmentCatalog`, `ConsumableCatalog`, `ItemDefinition`).
- `com.kinhearth.ui.sprites` — Core sprite-strip engine (`SpriteSpec`, `HasSprite`, `VillagePropSprites`, `SpriteRegistry`, `SpriteStripAnimator`, `DrawScope.drawSpriteFrame`).
- `com.kinhearth.generated.resources` — Generated Compose Multiplatform `Res` class (`composeApp/src/commonMain/composeResources/`).
- `com.aimfirststudios.walkrpg.*` — Shared domain models, engine math, repositories, presentation ViewModels, and UI screens/components.

## 3. Visual Asset & Rendering Rules (Strict)
- **Never write custom procedural `Canvas` vector drawings** (`drawCircle`, `drawOval`, `drawPath`, `drawRoundRect`) for new pets, monsters, village buildings, homestead cabins, or inventory items.
- **All entity visuals must use `SpriteStripAnimator` / `drawSpriteFrame`:** Every visual entity catalog definition (`PetSpeciesInfo`/`PetSpecies`, `BuildingDefinition`, `MonsterDefinition`, `WorldBossTemplate`, `ItemDefinition`, `CabinTierInfo`, `HomesteadTrophy`) must implement `HasSprite` (`val sprite: SpriteSpec`) pointing to a horizontal PNG sprite strip inside `composeApp/src/commonMain/composeResources/drawable/<resourceKey>.png`.
- **Register every drawable in `SpriteRegistry`:** Map `"<resourceKey>"` to `Res.drawable.<resourceKey>` inside `com.kinhearth.ui.sprites.SpriteRegistry`.
- **Render with nearest-neighbor pixel fidelity:** Always render standalone sprites with `SpriteStripAnimator` and `Canvas`-scene sprites with `rememberSpriteBitmaps` + `DrawScope.drawSpriteFrame` using `FilterQuality.None`.
- **Graceful Missing-Asset Fallback Only:** Unregistered `resourceKey`s return `null` from `SpriteRegistry` and automatically render a clean, tinted pixel-style placeholder frame/badge instead of throwing a missing resource exception.
- **Procedural `Canvas` is restricted strictly to:** terrain backgrounds, sky/horizon, dirt paths, stepping stones, pond water ripples, ground shadows, selection rings, particle bursts (sparkles/smoke/hearts/embers/fireflies), progress bars, and day/night lighting overlays.

## 4. Sprite Strip Asset Spec
- Format: Horizontal PNG sprite strip (`width = frameWidthPx * frameCount`, `height = frameHeightPx`), 32-bit transparent RGBA PNG.
- Naming: Strictly lowercase `snake_case` filenames matching `SpriteSpec.resourceKey` (for example, `pet_ember_drake_hatchling.png`, `pet_mosskit_hatchling.png`, `village_campfire.png`).
