# Kinhearth CI/CD & Deployment Guide

Every push to `main` (or manual **Actions -> Run workflow** trigger) runs [`.github/workflows/deploy.yml`](../.github/workflows/deploy.yml):

1. **`test`** — Checks out full git history (`fetch-depth: 0`) and runs `./gradlew :wearContract:jvmTest :composeApp:testDebugUnitTest :wearApp:testDebugUnitTest --stacktrace` (including `commonTest` and `SpriteRegistryVerificationTest`).
2. **`deploy-web`** *(after `test`)* — Runs `./gradlew :composeApp:wasmJsBrowserDistribution --stacktrace` with `BUILD_NUMBER=${{ github.run_number }}` and `GIT_SHA=${{ github.sha }}`, and deploys `composeApp/build/dist/wasmJs/productionExecutable` to **GitHub Pages**.
3. **`deploy-play-store`** *(after `test`)* — Decodes the upload keystore, builds signed Mobile & Wear OS release `.aab`s with `BUILD_NUMBER=${{ github.run_number }}` and `GIT_SHA=${{ github.sha }}` (`./gradlew :composeApp:bundleRelease :wearApp:bundleRelease`), verifies both release signatures, and uploads both `composeApp/build/outputs/bundle/release/composeApp-release.aab` and `wearApp/build/outputs/bundle/release/wearApp-release.aab` together to Google Play Console's **Internal testing** track (`com.aimfirststudios.kinhearth`).

---

## 1. Unified Versioning (`1.0.<BUILD_NUMBER>`)

Kinhearth computes one shared version in `composeApp/build.gradle.kts` so Android, Web (`wasmJs`), and Desktop stay in lockstep:

- **Prefix (`gradle.properties`):** `app.versionPrefix=1.0`
- **Build number (`BUILD_NUMBER`):** Set to `${{ github.run_number }}` in CI; defaults to `1` locally.
- **Git commit (`GIT_SHA`):** Set to `${{ github.sha }}` in CI (trimmed to 7 characters); defaults to `"local"` locally.
- **Derived Version Name:** `<app.versionPrefix>.<BUILD_NUMBER>` (for example, `1.0.42`).

Applied automatically to every target:
- **Mobile Android (`composeApp`):** `applicationId = "com.aimfirststudios.kinhearth"`, `versionCode = buildNumber * 10 + 1`, `versionName = appVersionName`.
- **Wear OS (`wearApp`):** `applicationId = "com.aimfirststudios.kinhearth"`, `versionCode = buildNumber * 10 + 2`, `versionName = appVersionName`.
- **Desktop (`nativeDistributions`):** `packageVersion = appVersionName`.
- **Shared UI Constant (`AppBuildInfo.kt`):** The `generateAppBuildInfo` Gradle task generates `com.aimfirststudios.walkrpg.config.AppBuildInfo` (`VERSION_NAME`, `BUILD_NUMBER`, `GIT_SHA`) into `composeApp/build/generated/kinhearth/commonMain`, rendered subtly in-app via `AppVersionFooter` on the Camp and Hero screens.

---

## 2. Required GitHub Repository Secrets

Add these under **GitHub Repository -> Settings -> Secrets and variables -> Actions**:

| Secret Name | Purpose | Notes |
| --- | --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded Android upload keystore (`.jks`) | Decoded at CI runtime to `$RUNNER_TEMP/kinhearth-upload.jks` |
| `ANDROID_KEYSTORE_PASSWORD` | Password for the `.jks` keystore file | Passed to Gradle as `KEYSTORE_PASSWORD` |
| `ANDROID_KEY_ALIAS` | Key alias inside the upload keystore | Passed to Gradle as `KEY_ALIAS` |
| `ANDROID_KEY_PASSWORD` | Password for the upload key alias | Passed to Gradle as `KEY_PASSWORD` |
| `PLAY_STORE_SERVICE_ACCOUNT_JSON` | Raw JSON key for the Google Play service account | Must have Release / Internal testing permissions in Play Console |
| `SUPABASE_URL` | Production Supabase project URL | Injected into Wasm and Android release builds (falls back to placeholder if unset) |
| `SUPABASE_ANON_KEY` | Production Supabase anonymous/public key | Injected into Wasm and Android release builds (falls back to placeholder if unset) |

### Generating the Upload Keystore & Base64 Secret

If you do not already have an upload keystore, generate one locally (store the `.jks` file and passwords safely outside the git repository):

```bash
keytool -genkeypair -v \
  -keystore kinhearth-upload.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias kinhearth-upload
```

Encode it as a single-line base64 string for `ANDROID_KEYSTORE_BASE64`:

```bash
# macOS
base64 -i kinhearth-upload.jks | tr -d '\n' | pbcopy

# Linux
base64 -w 0 kinhearth-upload.jks
```

---

## 3. One-Time GitHub Pages Setup

1. Open your GitHub repository -> **Settings -> Pages**.
2. Under **Build and deployment -> Source**, select **GitHub Actions**.
3. Subsequent runs of `deploy-web` on `main` will publish the Compose Wasm bundle automatically.

---

## 4. One-Time Google Play Console Setup & First Manual `.aab` Upload

Google Play requires the **first** `.aab` on an app to be uploaded manually through Play Console before the Google Play Developer API allows automated CI uploads.

1. In **Google Play Console**, create the app with package name **`com.aimfirststudios.kinhearth`** (matching `android.defaultConfig.applicationId` in `composeApp/build.gradle.kts` and `wearApp/build.gradle.kts`).
2. Enable the **Wear OS** form factor in Google Play Console before the first multi-AAB upload (**Test and release -> Advanced settings -> Form factors -> Add form factor -> Wear OS**).
3. Link your Google Cloud service account under **Play Console -> Users and permissions** (granting **Release apps to testing tracks** / **Manage testing tracks** access for Kinhearth) and save its JSON key as `PLAY_STORE_SERVICE_ACCOUNT_JSON`.
4. Build the initial signed release bundles locally with `BUILD_NUMBER=1` (producing Mobile `versionCode = 11`, Wear OS `versionCode = 12`, and `versionName = "1.0.1"`):

   ```bash
   KEYSTORE_PATH=/path/to/kinhearth-upload.jks \
   KEYSTORE_PASSWORD="your-keystore-password" \
   KEY_ALIAS="kinhearth-upload" \
   KEY_PASSWORD="your-key-password" \
   BUILD_NUMBER=1 \
   ./gradlew :composeApp:bundleRelease :wearApp:bundleRelease
   ```

5. Upload both generated bundles:
   - `composeApp/build/outputs/bundle/release/composeApp-release.aab`
   - `wearApp/build/outputs/bundle/release/wearApp-release.aab`
   to **Play Console -> Testing -> Internal testing**, create the initial release, and roll it out.
6. After that first manual upload, every CI run on `main` automatically increments `BUILD_NUMBER` (`versionCode`) using `${{ github.run_number }}` (`* 10 + 1` for Mobile and `* 10 + 2` for Wear OS). Ensure `buildNumber * 10 + 1` is greater than the highest previously uploaded `versionCode`.

> **Initial Draft App Note:**
> `.github/workflows/deploy.yml` uses `status: completed` for `r0adkll/upload-google-play@v1`. While a brand-new app in Play Console is still in **Draft** state (before store listing, content rating, and app access declarations are completed), the Play Developer API rejects `status: completed`. If CI fails with a draft-app error, temporarily change `status: completed` to `status: draft` in `.github/workflows/deploy.yml`, then switch it back to `completed` once the app leaves draft state.

> **Local Builds Without Keystore Env Vars:**
> Running `./gradlew :composeApp:bundleRelease` locally without `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` falls back to `debug` signing so local verification builds succeed without production secrets.

---

## 5. How Family Testers Opt In

1. Open **Google Play Console -> Kinhearth -> Testing -> Internal testing -> Testers**.
2. Create or select a **Tester email list** and add each family member's Google Play account email address, then save changes.
3. Under **How testers join your test**, click **Copy link** to copy the Play Store Internal Testing opt-in URL.
4. Share that opt-in URL with your family testers. On their Android device (signed into the invited Google account):
   - Open the opt-in link and tap **Accept invite**.
   - Tap **Download it on Google Play** (or open Google Play Store directly once accepted).
5. Future pushes to `main` will deliver new Internal Testing builds directly through Google Play updates.
