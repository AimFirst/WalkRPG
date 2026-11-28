# Kinhearth

**Kinhearth** is a fantasy step-driven idle RPG and co-op Tribe builder built with **Kotlin Multiplatform (KMP)** and **Compose Multiplatform**.

## Phase 1 (MVP) Stack
- **UI & Shared Core (`composeApp/src/commonMain`):** Kotlin Multiplatform + Compose Multiplatform (Material 3 + custom Compose `Canvas` companion widget), strictly free of `android.*` imports.
- **Android Target (`composeApp/src/androidMain`):** Android Health Connect (`androidx.health.connect:connect-client`) step aggregation (`StepsRecord`) + `BuildConfig` secrets injection.
- **Backend:** `supabase-kt` (Auth + PostgREST + RPC) backed by PostgreSQL with Row-Level Security (`supabase/migrations/001_phase1_init.sql`).

## Local Setup
1. Run `supabase/migrations/001_phase1_init.sql` in your Supabase SQL editor.
2. Copy `local.properties.example` to `local.properties` and set:
   ```properties
   sdk.dir=/path/to/Android/sdk
   SUPABASE_URL=https://your-project-ref.supabase.co
   SUPABASE_ANON_KEY=your-supabase-anon-key
   ```
3. Build & test:
   ```bash
   ./gradlew :composeApp:assembleDebug
   ./gradlew :composeApp:testDebugUnitTest
   ```
