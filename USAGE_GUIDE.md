# Food Content Scanner — Complete Usage Guide

**App Location:** [`FoodContentScanner.apk`](FoodContentScanner.apk) (in this root folder, alongside `/app`, `/gradle`, `/ios`, and [`SPEC.md`](SPEC.md))

Food Content Scanner photographs packed-food ingredient labels (chips, biscuits, snacks, ready-to-eat meals, beverages, etc.), reads the ingredients and percentages, verifies each ingredient across multiple live web sources, and displays a color-coded safety breakdown, meal-timing guidance, and clickable official regulatory references.

---

## Quick Navigation
1. [Installing & Opening the App](#1-installing--opening-the-app)
2. [Home Screen & Previous Scans](#2-home-screen--previous-scans)
3. [Taking Photos or Picking from Gallery](#3-taking-photos-or-picking-from-gallery)
4. [Cropping & Multi-Photo Mode (Long Labels)](#4-cropping--multi-photo-mode-long-labels)
5. [Analysis Overview, Alerts & Best Time of Day to Eat](#5-analysis-overview-alerts--best-time-of-day-to-eat)
6. [Packet Composition Pie Chart & What Every Color Means](#6-packet-composition-pie-chart--what-every-color-means)
7. [Understanding Bans vs. Restrictions vs. Recommendations](#7-understanding-bans-vs-restrictions-vs-recommendations)
8. [Editing Scanned Names/Percentages & Label Comparison](#8-editing-scanned-namespercentages--label-comparison)
9. [Quick Reference: What Each Badge & Icon Means](#9-quick-reference-what-each-badge--icon-means)

---

## 1. Installing & Opening the App

### Android
1. Copy [`FoodContentScanner.apk`](FoodContentScanner.apk) onto your Android phone (or install over ADB with `adb install -r FoodContentScanner.apk`).
2. Tap the APK file on your phone and allow **Install unknown apps** when prompted.
3. Grant **Camera** permission when you start your first scan. An active internet connection (Wi-Fi or mobile data) is used to run multi-source verification against Wikipedia, PubChem (NIH), DuckDuckGo, and Open Food Facts.

### iOS
The equivalent SwiftUI iOS app project lives at [`ios/FoodContentScanner/FoodContentScanner.xcodeproj`](ios/FoodContentScanner/FoodContentScanner.xcodeproj). Open it in Xcode on macOS to build and run on an iPhone or Simulator.

---

## 2. Home Screen & Previous Scans

When you open the app, it starts on **Food Content Scanner** (your saved reports dashboard) instead of launching the camera immediately. This lets you review past packets offline or start a fresh scan when ready.

<p align="center">
  <img src="screenshots/01_home_screen.png" alt="Home Screen with Previous Scans" width="320" />
</p>

### What you see here:
- **New Scan:** Opens the camera viewfinder to scan a new food packet.
- **Demo:** Runs a built-in sample snack packet (`17` ingredients including `Potato (62%)`, `Palmolein Oil (28%)`, `Seasoning 10%`, `INS 621/627/631`, `TBHQ / INS 319`, `Tartrazine E102`, `Titanium Dioxide E171`, and `Cold-Pressed Mustard Oil`) so you can explore every safety tier immediately.
- **Previous Scans:** Lists every saved packet report stored on your phone with:
  - A **cropped label thumbnail** from that scan.
  - A quick **ingredient text summary**, scan **date & time**, and **item count**.
  - The **Best Time of Day** verdict (`Best in Morning ... • Avoid at Night`) and color-coded count pills (`1 Bad`, `1 Good`, `1 crop(s)`).
  - **Tap any card** to reopen its full report and cropped photos without rescanning.
  - **Trash icon:** Permanently deletes that saved scan from history.

---

## 3. Taking Photos or Picking from Gallery

Tap **New Scan** to open the camera viewfinder:

<p align="center">
  <img src="screenshots/02_camera_viewfinder.png" alt="Camera Viewfinder" width="320" />
</p>

### Controls:
- **Back arrow (top-left):** Returns to Previous Scans.
- **Demo button (top-right):** Runs the sample packet analysis directly.
- **Flash icon (top-right):** Toggles the camera torch on/off for glossy foil packets or low light.
- **Green Viewfinder Box:** Align the **"INGREDIENTS:"** block inside this frame and hold steady so text is crisp.
- **Gallery icon (bottom-left):** Picks an existing food-label photo from your phone's Photos/Gallery.
- **Shutter button (bottom-center):** Captures the photo and **immediately stops the camera** so you know the picture has been taken and can crop it calmly.

---

## 4. Cropping & Multi-Photo Mode (Long Labels)

Immediately after capturing or selecting a photo, the camera stops and opens **Crop Ingredients Box**:

<p align="center">
  <img src="screenshots/03_crop_ingredients.png" alt="Crop Ingredients Box" width="320" />
</p>

### Why crop?
Packet backs often contain nutrition tables, barcodes, marketing claims, and cooking instructions. Narrowing the green crop box to **only the Ingredients list** ensures OCR does not mix unrelated numbers or sentences into your pie chart.

### How to crop and scan long multi-line labels:
1. **Drag the green corner handles or sides** so the box tightly surrounds only the ingredients text.
2. Tap **Apply Crop** to preview the narrowed crop, or **Reset** to restore full frame, or **Retake** to go back to the camera.
3. **For long wrapped ingredient lists (`+ Add Photo`):**
   - If a packet wraps ingredients around a fold or onto a second line/side, tap **`+ Add Photo`**.
   - Photograph the remaining part of the ingredients list, crop that photo too, and repeat if needed.
   - When analyzed, the app reads all cropped photos and **automatically removes duplicate ingredients** across overlapping photos.
4. Tap **Analyze Ingredients** to start OCR text recognition followed by 2-pass multi-source web verification.
   - *Note:* The app always attempts to read your cropped image first. It will only show a **Retake Photo** popup if OCR genuinely cannot extract readable ingredient text.

---

## 5. Analysis Overview, Alerts & Best Time of Day to Eat

Once multi-source lookup completes, **Ingredient Analysis** opens with the overall packet summary:

<table>
  <tr>
    <td align="center">
      <img src="screenshots/04_results_overview.png" alt="Results Overview and Best Time of Day" width="300" /><br />
      <sub><b>Regular Packet Overview:</b> Cropped photo preview + Best Time of Day</sub>
    </td>
    <td align="center">
      <img src="screenshots/05_do_not_eat_alert.png" alt="Do Not Eat Alert and Timing" width="300" /><br />
      <sub><b>High-Risk Packet:</b> DO NOT EAT ALERT banner + 5 tier summary</sub>
    </td>
  </tr>
</table>

### What each top section means:
1. **DO NOT EAT ALERT (when present):** Appears as a red warning banner whenever one or more ingredients are rated **Deep Red** due to government bans or severe toxicity risks.
2. **2-Pass Multi-Source Verification Summary:** Shows how many ingredients fell into each tier (`Good`, `Eat Early`, `Moderation`, `Bad`, `DO NOT EAT`).
3. **Cropped Label Photo(s):** Shows thumbnails of the exact cropped image(s) used for this report (e.g., `Crop 1`, `Crop 2`). Tap any thumbnail to inspect it full-screen; these crops stay saved in your scan history too.
4. **Best Time of Day to Eat:** Evaluates the **entire packet as a whole** across three time windows:
   - **Morning:** Higher insulin sensitivity and daytime activity make small portions of energy-dense snacks easier to burn off (`Small Portion` / `Good Choice` / `Avoid`).
   - **Evening:** Suitable only in moderation unless toxic/ultra-processed additives dominate (`Small Portion` / `Limit` / `Avoid`).
   - **Night:** Usually **`Avoid`** for fried fats, simple sugars, caffeine, flavor enhancers (`INS 621`), or heavy sodium because digestion slows before sleep and disrupts rest/blood pressure.
   - If any ingredient is **Deep Red**, all three slots change to **`Avoid Eating at Any Time of Day`**, with a clear **Why:** explanation naming the offending additive.

---

## 6. Packet Composition Pie Chart & What Every Color Means

Scroll slightly down to see the **Packet Composition Pie Chart** and the **5-Tier Safety Color Guide**:

<p align="center">
  <img src="screenshots/06_pie_chart_and_legend.png" alt="Packet Composition Pie Chart and 5-Tier Safety Color Guide" width="320" />
</p>

### How to read the Pie Chart:
- Each colored slice represents the **percentage (`%`) printed on the food packet** for that ingredient (or grouped sub-ingredients).
- If printed percentages add up to less than `100%`, the remainder is shown as a neutral gray **`Other (Unlisted %)`** slice.
- **Tap any slice** on the pie chart to jump straight into that ingredient's chemical identity, health explanation, and regulatory details.

### What Every Color Means (5-Tier Safety Guide):

| Color | Label | Meaning & Guidance | Typical Examples |
| :--- | :--- | :--- | :--- |
| **Green** | **Good to Eat** | Nutritious, minimally processed whole foods, herbs, or safe natural spices. | Potatoes, Oats, Turmeric, Onion Powder, Almonds, Walnuts |
| **Yellow** | **Eat Early (Yellow)** | Safe/beneficial ingredients that spoil, oxidize, or go rancid quickly if stored long after opening — eat fresh and as early as possible. | Cold-Pressed Mustard Oil, Flaxseed Oil, Cold-Pressed Olive Oil, Live Probiotic Yogurt |
| **Orange** | **Good, But Bad to Eat More** | Acceptable in small occasional amounts, but harmful when eaten frequently or in large portions (high sodium, refined sugar, saturated oil, refined starch). | Palmolein Oil, Refined Salt / Iodised Salt, Sugar, Maltodextrin, INS 330 |
| **Red** | **Bad to Eat** | Synthetic additives, controversial flavor enhancers, artificial dyes, or restricted preservatives linked to adverse health risks or strict regulatory limits. | `TBHQ / INS 319`, `INS 621` (MSG), `INS 627`, `INS 631`, `Tartrazine E102` |
| **Deep Red** | **Very Bad — DO NOT EAT AT ALL** | Ingredients carrying active **government food bans**, banned carcinogen/genotoxicity flags, or severe toxicity warnings. Avoid eating the product. | `Titanium Dioxide E171`, `Potassium Bromate E924`, `BHA / BHT` (where banned), `Brominated Vegetable Oil` |

---

## 7. Understanding Bans vs. Restrictions vs. Recommendations

Below the Pie Chart, ingredients are grouped into two clear sections (`Ingredients with Printed Percentage` and `Other Ingredients Without Printed %`), followed by clickable detail sheets:

<table>
  <tr>
    <td align="center">
      <img src="screenshots/07_ingredients_list.png" alt="Ingredients List with Separated Badges" width="300" /><br />
      <sub><b>Ingredients List:</b> Color stripe, % pill, and clickable agency pills</sub>
    </td>
    <td align="center">
      <img src="screenshots/08_ingredient_detail_bans.png" alt="Deep Red Detail Sheet with Government Bans" width="300" /><br />
      <sub><b>Detail Sheet (Top):</b> Chemical Name, Risks &amp; Government Bans</sub>
    </td>
  </tr>
</table>

Scrolling inside an ingredient's detail sheet shows **three strictly separated regulatory sections** plus live multi-source research:

<p align="center">
  <img src="screenshots/10_bans_restrictions_recommendations.png" alt="Separated Bans, Legal Restrictions & Limits, and Usage Recommendations" width="320" />
</p>

### Crucial Difference: Ban vs. Restriction vs. Recommendation

The app intentionally keeps these three categories separate so normal ingredients (like turmeric, salt, or oils) are never falsely labeled as "banned":

| Section / Pill | Visual Badge | What It Means | Example |
| :--- | :--- | :--- | :--- |
| **Government Bans** | Red prohibition icon (`Banned: Agency`) | **Legally banned / prohibited** as a food additive in that country or union. | `Titanium Dioxide E171` banned across EU (`EFSA`), Switzerland (`FSVO`), Saudi Arabia (`SFDA`); `TBHQ` not approved in Japan (`MHLW`). |
| **Legal Restrictions & Limits** | Amber gavel icon (`Restricted: Agency`) | **Permitted in food**, but legally capped by maximum ppm/mg limits, banned from infant foods, or required to carry warning labels. | `TBHQ` legally capped at `0.02%` of fat/oil by US FDA and `200 mg/kg` by EFSA; `Tartrazine E102` warning label in UK/EU. |
| **Usage Recommendations** | Blue info/thumbs icon (`Advised: Agency`) | **Advisory nutrition/health guidance** (not a legal ban) recommending lower daily intake for better health. | WHO recommending reducing free sugars (`Sugar`), sodium (`Iodised Salt`), and saturated fats (`Palmolein Oil`). |

### Opening Official Sources:
- Every card under **Government Bans**, **Legal Restrictions & Limits**, **Usage Recommendations**, and every pill on the ingredient list shows an **external link icon (`↗`)**.
- **Tap any agency card or pill** to launch your phone's default web browser directly to the official food safety / regulatory page (e.g., EFSA, FDA, FSSAI, FSANZ, WHO, Japan MHLW, PubChem NIH) so you can verify why it is banned, restricted, or advised against from the authentic source.

---

## 8. Editing Scanned Names/Percentages & Label Comparison

Printed food wrappers are often shiny, wrinkled, or curved, which can cause OCR typos (for example, missing a `%` sign or misreading an `INS` number). You can correct anything before or after analysis:

<table>
  <tr>
    <td align="center">
      <img src="screenshots/09_edit_ingredients.png" alt="Edit Ingredients and Percentages Sheet" width="300" /><br />
      <sub><b>Edit Sheet:</b> Fix names, edit %, delete bad rows, or add missing items</sub>
    </td>
    <td align="center">
      <img src="screenshots/11_scanned_label_text.png" alt="View Scanned Label Text Comparison" width="300" /><br />
      <sub><b>Bottom of Report:</b> Deep Red/Yellow cards &amp; Scanned Label Text viewer</sub>
    </td>
  </tr>
</table>

### How to Edit & Re-Analyze:
1. Tap the **Pencil icon** in the top bar, **`Edit / Fix`** next to the Printed Percentage section, or the pencil icon on any individual ingredient card/detail sheet.
2. In **Edit Ingredients & Percentages**:
   - Edit any **Ingredient name** (e.g., fix `lodised` -> `Iodised` or `INS 3I9` -> `INS 319`).
   - Enter or update the **`%`** box (`0` to `100`).
   - Tap the **Trash icon** next to a row to delete OCR noise (e.g., marketing lines like "Made in a factory...").
   - Tap **`+ Add Missing Ingredient`** at the bottom to insert an ingredient OCR missed.
3. Tap **`Re-Analyze`** to re-run internet verification, rebuild the pie chart, update the safety counts & meal timing verdict, and save the updated report.

### Viewing & Comparing Scanned Label Text:
- Scroll to the bottom of the report and tap **`View Scanned Label Text`**.
- **Unedited scans:** Displays the exact raw `Scanned Label Text:` read by OCR from your cropped photo(s).
- **After editing:** Shows **Edited Label Text Used for Analysis** right next to **Original OCR Scanned Label Text** so you can verify every correction side-by-side against the physical packet.

---

## 9. Quick Reference: What Each Badge & Icon Means

| UI Element | Where It Appears | Meaning |
| :--- | :--- | :--- |
| **Pencil icon** | Results top bar, Edit/Fix button, Ingredient cards, Detail sheet | Opens **Edit Ingredients & Percentages** to fix typos or % values and re-analyze. |
| **Chevron (`>`)** | Right edge of every Ingredient card | Opens the full **Ingredient Detail Sheet** (Chemical Name, Why Good/Bad, Benefits/Risks, Bans, Restrictions, Recommendations, Web Evidence). |
| **External Link (`↗`)** | Regulatory pills & agency cards | Opens the **authentic government / scientific web source** in your device's default browser. |
| **Green Globe (`2-pass multi-source...`)** | Top of Results & bottom of Detail Sheet | Indicates the ingredient was checked across **Wikipedia, PubChem (NIH), DuckDuckGo, and Open Food Facts**, then cross-verified in a second pass before grading. |
| **`62%` / `28%` / `10%` pills** | Next to Ingredient titles | Exact percentage read from the packet (or updated by you in Edit mode); determines slice size in the Pie Chart. |
| **`+ Add Photo`** | Crop Ingredients Box screen | Adds another photo for multi-side or very long ingredient lists; duplicates across photos are automatically merged. |
| **Crop Thumbnails (`Crop 1`, ...)** | Top of Results & Previous Scans cards | Shows the cropped label photos saved with the report; tap on the Results screen to zoom in full screen. |
