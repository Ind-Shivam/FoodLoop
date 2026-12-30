# FoodLoop

**Share surplus. Nourish neighbors.**

FoodLoop is a native Android application built with Kotlin, Jetpack Compose, Material 3, and Firebase that connects people and businesses with surplus edible food to NGOs and receivers who need it.

## Download APK

> **Replace the placeholder URL below after exporting your APK and uploading it to a GitHub Release.**

[![Download APK](https://img.shields.io/badge/Download-FoodLoop%20APK-1B5E42?style=for-the-badge&logo=android&logoColor=white)](https://github.com/<YOUR_GITHUB_USERNAME>/<YOUR_REPO_NAME>/releases/latest)

### How to publish the APK link
1. In AI Studio, export/generate the **APK** (or AAB) from the settings menu.
2. Open your GitHub repository → **Releases** → **Create a new release** (e.g., tag `v1.0.0`).
3. Upload the generated `.apk` file to the release and publish it.
4. Replace `<YOUR_GITHUB_USERNAME>/<YOUR_REPO_NAME>` above with your repository path (or link directly to the uploaded asset URL).

## How FoodLoop Works

1. **Donor**: Restaurants, hostel messes, caterers, or households register and list surplus edible food.
2. **Receiver**: NGOs and registered receivers browse available food nearby with search and category filters.
3. **Request**: Receivers claim available listings with an optional pickup note and ETA.
4. **Collection**: Food is collected from the specified pickup location.
5. **Status Tracking**: Every listing moves through a strict lifecycle:

   `Available` → `Requested` → `Collected`

## Key Features

- **Google Sign-In Authentication** via Jetpack Credential Manager
- **Donor & NGO Registration** with role and organization profiles
- **Add / Edit / Delete Food Listings** (name, category, dietary type, quantity, estimated servings, pickup location, availability window)
- **Browse Available Food** with live search and category filtering
- **Request Food & Release Requests** with real-time Firestore sync
- **Collection Status Activity** split into *My Donations* and *My Requests*
- **Impact & Admin Dashboard** with live rescued meal stats, CO₂e estimates, visual status pipeline, and verified admin oversight
- **UN SDG Connections** highlighting alignment with SDG 2 (Zero Hunger), SDG 12 (Responsible Consumption & Production), SDG 13 (Climate Action), and SDG 17 (Partnerships for the Goals)

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material Design 3
- **Backend**: Firebase Firestore & Firebase Authentication (Google Sign-In)
- **Images**: Coil + bundled static assets
- **Typography**: Fraunces & Plus Jakarta Sans (bundled locally)
