# Food Content Scanner — Technical Specification

## 1. Overview
**Food Content Scanner** is a native Android application (Kotlin, Jetpack Compose, Material 3) that photographs packaged food ingredient labels (chips, snacks, ready-to-eat meals), lets the user crop down to only the ingredients list, extracts ingredients and printed percentages on-device via ML Kit OCR, performs a keyless multi-source public web research check from the user's phone, and renders an interactive color-coded pie chart and detailed safety breakdown.

---

## 2. Tech Stack & Project Configuration
- **Package / Application ID:** `com.foodcontentscanner.app`
- **Minimum / Target / Compile SDK:** `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36` ([app/build.gradle.kts](app/build.gradle.kts))
- **Build Toolchain:** AGP `9.0.1`, Kotlin `2.3.20`, Compose BOM `2026.03.01`, Java 17 toolchain ([gradle/libs.versions.toml](gradle/libs.versions.toml))
- **Core Libraries:**
  - **CameraX (`1.4.1`)**: `camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`
  - **On-Device OCR (`16.0.1`)**: `com.google.mlkit:text-recognition` + `kotlinx-coroutines-play-services`
  - **Runtime Web Client (`4.12.0`)**: `com.squareup.okhttp3:okhttp`
  - **UI**: Jetpack Compose Material 3 + `material-icons-extended`
- **Permissions ([AndroidManifest.xml](app/src/main/AndroidManifest.xml)):**
  - `android.permission.CAMERA` (runtime permission requested; `android.hardware.camera` marked `required="false"`)
  - `android.permission.INTERNET`
  - `android.permission.ACCESS_NETWORK_STATE`

---

## 3. End-to-End User Flow

```
HistoryHomeScreen (App Launch Screen — Camera stays OFF)
   ├─ Lists all locally saved previous scans (with cropped thumbnail, date, timing, tier counts)
   ├─ Tap any saved scan -> opens ResultsScreen directly (including cropped label photos)
   ├─ Delete saved scan  -> removes report & cropped photos from device storage
   └─ Tap [New Scan]     -> opens CameraX & requests Camera Permission if needed
         │
         ▼
Live CameraX Preview (or Gallery Picker / Demo Sample)
   │  [User captures photo]
   ▼
Post-Capture Multi-Photo Crop & Review Screen (CameraX immediately unbound/stopped)
   ├─ Drag corners/edges/box to isolate ONLY the Ingredients box
   ├─ [Apply Crop]   -> Zooms into cropped image iteratively
   ├─ [Reset]        -> Restores original uncropped photo
   ├─ [+ Add Photo]  -> Saves current crop & opens camera with Multi-Photo Mode notice
   │                    to capture all remaining ingredients on long packets
   ├─ Switch / remove any queued photo from the top thumbnail strip
   ├─ [Retake]       -> Reopens live camera for active photo
   └─ [Analyze] / [Analyze All (N Photos)]
         │
         ▼
   OCR-First Readability Pipeline (Per Photo) + Cross-Photo Deduplication
     1. Upscale narrow cropped strips if needed
     2. Run ML Kit TextRecognition FIRST on each queued photo
     3. Validate readable text & extract Ingredients section
     4. ONLY if a photo fails OCR -> jump to that photo, run diagnoseUnreadableBitmap(),
        and show popup ("Adjust Crop" or "Retake Photo")
     5. IngredientParser.mergeAndDeduplicate() removes overlapping duplicates across photos
         │
         ▼
   IngredientParser (Names, INS/E-Codes, Printed Percentages, Sub-ingredients)
         │
         ▼
   Multi-Source Runtime Web Research (IngredientResearchService + IngredientConsensusEngine)
         │
         ▼
   ResultsScreen
     ├─ Critical Deep Red Alert (if any) & 5-Tier Count Summary
     ├─ Cropped Label Photos card (horizontal gallery + tap to zoom full-screen)
     ├─ Aggregate "Best Time of Day to Eat" Card (Morning / Evening / Night + Why)
     ├─ Interactive Color Pie Chart (for printed % ingredients + Other Unlisted % slice)
     ├─ Clickable Ingredient Cards (with separated Ban / Restriction / Recommendation chips)
     └─ Tap Pie Slice or Card -> IngredientDetailSheet
          ├─ Chemical / Scientific Name
          ├─ Why Good or Bad to Eat
          ├─ How It Helps Your Body / Health Risks
          ├─ Government Bans (clickable -> official source in default browser)
          ├─ Legal Restrictions & Limits (clickable -> official source in default browser)
          ├─ Usage Recommendations (clickable -> official source in default browser)
          └─ Multi-Source Web Summary & Verification Note
```

---

## 4. Data Models & 5-Tier Color System
Defined in `app/src/main/kotlin/com/foodcontentscanner/app/model/IngredientModels.kt`:

### 4.1 `SafetyTier`
| Tier | Color | Meaning |
| :--- | :--- | :--- |
| `GREEN` | `#16A34A` | **Good to Eat** — Wholesome, nutritious, generally safe for regular consumption. |
| `YELLOW` | `#EAB308` | **Eat Early (Freshness Sensitive)** — Good when fresh, but degrades, oxidizes, or loses quality if kept or eaten late (e.g., cold-pressed oils, tree nuts, whole wheat germ, probiotics, fresh fruit puree). |
| `ORANGE` | `#F97316` | **Good, But Bad to Eat More** — Acceptable in small amounts, harmful in excess (e.g., sugar, salt, palm oil, refined flour, maltodextrin). |
| `RED` | `#DC2626` | **Bad to Eat** — Synthetic additives, preservatives, artificial dyes/sweeteners, or high-risk processed ingredients. |
| `DEEP_RED` | `#7F1D1D` | **Very Bad — DO NOT EAT AT ALL** — Substances banned or prohibited due to severe toxicity/carcinogenicity (e.g., Potassium Bromate, Titanium Dioxide E171, BVO, Azodicarbonamide, Red No. 3, industrial trans fats). |

### 4.2 Separated Regulatory Findings (`RegulatoryCategory` & `RegulatoryFinding`)
Bans, legal caps/restrictions, and advisory recommendations are strictly separated:
- `BAN`: Total/legal prohibition in food by a government or food authority.
- `RESTRICTION`: Legal usage caps, infant/baby-food exclusions, or mandatory warning labels.
- `RECOMMENDATION`: Advisory intake guidance and less-usage recommendations (e.g., WHO free sugars, WHO sodium, EFSA guidance).
Each `RegulatoryFinding` stores `authority`, `detail`, `sourceTitle`, and `sourceUrl` (opened via `Intent.ACTION_VIEW` in the user's default browser).

---

## 5. Module-by-Module Architecture

### 5.1 Image Handling & Cropping
- **`util/BitmapUtils.kt`**:
  - `imageProxyToUprightBitmap()`: Converts CameraX `ImageProxy` using `rotationDegrees` and downscales to max `1920px`.
  - `uriToBitmap()`: Loads gallery images using `ImageDecoder` (API 28+) or `BitmapFactory` (API 26–27).
  - `computeNormalizedCropBounds()` & `cropNormalized()`: Maps normalized `[0..1]` coordinates cleanly to clamped pixel rectangles (`PixelCropBounds`).
- **`ui/components/CropImageBox.kt`**:
  - Renders captured bitmap with `ContentScale.Fit`, dimmed outer mask (`BlendMode.Clear` inside selection), 3×3 grid, 4 corner handles, 4 edge handles, and pan-inside support via `detectDragGestures`.

### 5.2 OCR-First Readability & Parsing
- **`domain/ReadabilityChecker.kt`**:
  - `checkOcrTextReadability()`: Verifies minimum character count (`>= 12`), minimum 3-letter words (`>= 2`), and alphanumeric signal ratio (`>= 0.45`).
  - `diagnoseUnreadableBitmap()`: Executed **only after** OCR fails, diagnosing tiny crops (`< 48×36`), darkness (`avgBrightness < 20`), glare (`> 248`), or blur (`gradient < 3.8`).
- **`domain/IngredientParser.kt`**:
  - `extractIngredientsSection()`: Isolates text between `Ingredients`/`Contents` headers and trailing sections (`Nutrition`, `Allergen`, `Best Before`, `Manufactured By`, `MRP`, etc.).
  - `parseIngredients()`: Splits outside nested parentheses using `findMatchingParen()`, extracts printed percentages (`Potatoes (62%)`, `Seasoning 10%`, `Edible Vegetable Oil (Palmolein Oil) (28%)`), resolves `INS`/`E` codes, and recursively expands nested additive groups (`Flavour Enhancers (INS 621, 627)`) without inventing missing percentages.
  - `mergeAndDeduplicate()`: Merges ingredient lists across multiple cropped photos, removing overlapping duplicates by normalized ingredient name (including singular/plural stems) and `INS`/`E` additive code while preferring entries that carry printed percentages or additive codes.
  - `fromEditedEntry()`: Converts user-corrected ingredient name and optional percentage text into a `ParsedIngredient` with freshly extracted `INS`/`E` codes for re-analysis.

### 5.3 Multi-Source Public Web Research & Consensus Engine
- **`data/IngredientResearchService.kt`**:
  - Runs at runtime on `Dispatchers.IO` (`connectTimeout = 10s`, `readTimeout = 15s`, `Semaphore(3)` concurrency).
  - Queries multiple keyless public sources per ingredient:
    1. **Wikipedia API**: Article search + REST summary (Pass 1 identity), nutrition/benefits search (Pass 1), food-additive ban/restriction search (Pass 2), and WHO/EFSA/FDA recommendations search (Pass 3).
    2. **DuckDuckGo Instant Answer API**: Public web abstract & reference URL.
    3. **PubChem (NIH) PUG REST & PUG-View**: `IUPACName`, `MolecularFormula`, `CID`, compound `description/JSON`, plus `pug_view` sections for `Food Additives and Ingredients` (FDA 21 CFR / JECFA) and `Toxicity`.
    4. **Open Food Facts**: Additive (`/additive/<etag>.json`) and ingredient (`/ingredient/<slug>.json`) usage counts.
- **`data/IngredientKnowledgeBase.kt`**:
  - Verified baseline profiles for common whole foods (including **Tree nuts**, **Turmeric**, **Potato**, grains, spices), oils/sugars/salts, and regulated additives (`E102`, `E110`, `E127`, `E129`, `E133`, `E150d`, `E171`, `E211`, `E216`, `E250`, `E319`, `E320`, `E321`, `E407`, `E443`, `E621`, `E627`, `E631`, `E917`, `E924`, `E927a`, `E950`–`E955`, trans fats), each linked to official regulatory URLs.
- **`domain/IngredientConsensusEngine.kt`**:
  - Filters out adulteration (`adulterat`, `metanil`, `lead chromate`), school/nut-allergy (`school`, `nut-free`, `allerg`), and pet-toxicity noise before evaluating bans or `DEEP_RED` severity.
  - Prevents wholesome curated foods (`GREEN`/`YELLOW`) from receiving false bans from search snippets.
  - Separates dynamic web findings into `BAN`, `RESTRICTION`, and `RECOMMENDATION` via sentence-level food-context classification.

### 5.4 Aggregate Meal Timing
- **`domain/MealTimingAnalyzer.kt`**:
  - Evaluates the aggregate ingredient list to produce a `MealTimingRecommendation` with `morningVerdict`, `eveningVerdict`, and `nightVerdict` (`BEST`, `OKAY`, `AVOID`) plus a plain-English `whyExplanation`.

### 5.5 Local History Persistence & UI
- **`data/ScanHistoryRepository.kt`**:
  - Persists completed `ScanResult` JSON (`report.json`) and cropped JPEG images (`crop_0.jpg`, `crop_1.jpg`, ...) under `context.filesDir/scan_history/<scanId>/`, and supports `saveScan()`, `listHistory()`, `loadScan()`, and `deleteScan()`.
- **`MainActivity.kt` & `Navigation.kt`**: Hosts `ScannerViewModel` across `AppDestination.HISTORY_HOME` (`HistoryHomeScreen`), `AppDestination.CAMERA_SCAN` (`CameraScreen`), and `AppDestination.RESULTS` (`ResultsScreen`), with `BackHandler` support.
- **`ui/home/HistoryHomeScreen.kt`**: Launch screen showing all saved previous scans (with cropped preview thumbnails, timestamp, meal timing summary, tier counts, delete button) and the **New Scan** button that opens the camera only on demand.
- **`ui/scanner/ScannerViewModel.kt`**: `AndroidViewModel` coordinating saved scan history, camera capture review, iterative cropping (`applyCropSelection`, `resetCropToOriginal`), OCR-first analysis, and `runSampleScan()`.
- **`ui/scanner/CameraScreen.kt`**: Live CameraX preview with torch toggle, gallery picker, demo button, `CapturedPhotoCropContent`, loading overlay, and readability error `AlertDialog`.
- **`ui/components/IngredientPieChart.kt`**: Custom Compose `Canvas` pie chart for ingredients with printed `%`, adding an `Other Unlisted %` slice when total printed `% < 99%`, with polar-coordinate tap hit-testing.
- **`ui/results/ResultsScreen.kt`**: Displays Deep Red alerts, multi-source status, **Cropped Label Photos** gallery (with full-screen zoom dialog), `MealTimingCard`, `IngredientPieChart`, 5-tier legend, clickable ingredient cards with separated `Banned` / `Restricted` / `Advised` chips, an **Edit / Fix** trigger on the top bar and cards, and collapsible **View Scanned Label Text** comparing original OCR text alongside any user-edited text.
- **`ui/components/EditIngredientsSheet.kt`**: Modal editor allowing users to correct OCR-scanned ingredient names, edit/add/clear percentages, delete false lines, add missing ingredients, and trigger full **Re-Analyze** (preserving cropped photos in saved scan history).
- **`ui/components/IngredientDetailSheet.kt`**: Modal bottom sheet with theme-aware surface/text contrast (Light & Dark mode safe), edit shortcut, chemical name, health benefits/risks, separated clickable cards for **Government Bans**, **Legal Restrictions & Limits**, and **Usage Recommendations**, plus live web research summary.

---

## 6. Verification & Tests
- **Unit Tests:** `app/src/test/kotlin/com/foodcontentscanner/app/domain/IngredientParserTest.kt` (10 tests covering section extraction, nested percentages, readability checks, separated bans/restrictions/recommendations, meal timing, Turmeric/FSSAI adulterant regression, Tree Nuts/allergy regression, clamped crop bounds, and multi-photo cross-image deduplication).
- **UI Instrumentation Test:** `app/src/androidTest/kotlin/com/foodcontentscanner/app/ui/main/MainScreenTest.kt` (verifies `ResultsScreen` renders timing card, pie chart, and ingredients).
- **Build Commands (Windows PowerShell with Android Studio JBR):**
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
  .\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
  ```
- **Output APK:** `app/build/outputs/apk/debug/app-debug.apk`

## 7. Apple iPhone (iOS) Implementation (`ios/FoodContentScanner`)
A feature-parity native **iOS 16+ SwiftUI** project lives under `ios/FoodContentScanner/`:
- **Xcode Project & Scheme:** `ios/FoodContentScanner/FoodContentScanner.xcodeproj` (and `project.yml` for XcodeGen).
- **Frameworks:** `SwiftUI`, `AVFoundation` (live camera preview + torch + photo capture), `PhotosUI` (`PhotosPicker`), `Vision` (`VNRecognizeTextRequest` on-device OCR), and `URLSession` (multi-source public web research).
- **Full Feature Parity:**
  - Launch on `HistoryHomeView` (previous scans stored in `Documents/scan_history/` with cropped JPEGs); opens camera only on **New Scan**.
  - Stops `AVCaptureSession` immediately on photo capture; interactive corner/edge/box cropper (`CropImageView`) with iterative **Apply Crop**, **Reset**, **+ Add Photo** (with Multi-Photo Mode banner), and cross-photo deduplication.
  - OCR-first pipeline (`VisionOcrService` + `ReadabilityChecker.diagnoseUnreadableImage`), 2-pass multi-source consensus engine (`IngredientResearchService` + `IngredientConsensusEngine` + `IngredientKnowledgeBase`), `MealTimingAnalyzer`, interactive `IngredientPieChartView`, separated **Government Bans / Legal Restrictions & Limits / Usage Recommendations** opening in Safari, **Edit Ingredients & %** sheet (`EditIngredientsSheet`) preserving original OCR text alongside edited text, and `IngredientParserTests.swift` XCTests.
- **Note on Building iOS:** Compiling and running `FoodContentScanner.xcodeproj` requires **macOS + Xcode 15+** (cannot be compiled natively on Windows).
