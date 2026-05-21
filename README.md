# TN Election 2026 - Live Results Android App

An Android app that displays **Tamil Nadu Assembly Election 2026** live results fetched directly from the Election Commission of India (ECI) website, with **auto-refresh every 1 minute**.

## Features

- **Live data** scraped from `results.eci.gov.in`
- **Horizontal bar chart** showing top parties (with majority line at 118)
- **Party-wise table**: Won | Leading | Total seats
- **Auto-refresh every 60 seconds**
- **Pull-to-refresh** support
- Color-coded bars for DMK, ADMK, TVK, NTK, BJP, INC, etc.

## Screenshot Layout

```
┌─────────────────────────────────────────┐
│  🗳️ Tamil Nadu Election 2026            │
│  Total Seats Counted: 215 / 234         │
│  Updated: 10:32 AM  •  Auto-refresh: 1m │
├─────────────────────────────────────────┤
│  [Horizontal Bar Chart - Top 8 Parties] │
│  DMK  ████████████████████ 157          │
│  ADMK ████ 23                           │
│  TVK  ██ 10        |118 Majority        │
│  NTK  | 0                               │
├─────────────────────────────────────────┤
│  #  Party  Won  Leading  Total          │
│  1  DMK    140    17      157           │
│  2  ADMK    20     3       23           │
│  3  TVK      8     2       10           │
│  4  NTK      0     0        0           │
└─────────────────────────────────────────┘
```

## How to Build

### Prerequisites
- Android Studio Hedgehog or newer
- JDK 17+
- Android SDK (API 34)

### Steps

1. Open **Android Studio** → **Open Project** → select this folder `d:\TNElection`
2. Wait for Gradle sync to complete (downloads dependencies)
3. Click **Run** (▶) or press `Shift+F10`
4. Choose an emulator or connected device (Android 7.0+)

### Or build via command line:
```bash
# Windows
.\gradlew.bat assembleDebug
# Output: app\build\outputs\apk\debug\app-debug.apk
```

## Data Source

The app scrapes: `https://results.eci.gov.in/ResultAcGenMay2026/partywiseresult-S22.htm`

- **S22** = Tamil Nadu state code on ECI
- The table has columns: Party Name | Won | Leading | Total
- Results start at **8:00 AM on May 4, 2026**

## Parties Tracked

| Party | Full Name | Color |
|-------|-----------|-------|
| DMK | Dravida Munnetra Kazhagam | Red |
| ADMK | All India Anna Dravida Munnetra Kazhagam | Green |
| TVK | Tamilaga Vettri Kazhagam | Blue |
| NTK | Naam Tamilar Katchi | Orange |
| BJP | Bharatiya Janata Party | Saffron |
| INC | Indian National Congress | Light Blue |
| VCK | Viduthalai Chiruthaigal Katchi | Dark Red |

## Dependencies

- [MPAndroidChart](https://github.com/PhilJay/MPAndroidChart) - Charts
- [Jsoup](https://jsoup.org/) - HTML parsing
- [OkHttp](https://square.github.io/okhttp/) - HTTP client
