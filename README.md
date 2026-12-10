# TRUTHSCAN AI

An open-source, free-first Android application for multi-source Fake News, Misinformation, and Fact Verification built with **Kotlin 2.0**, **Jetpack Compose**, **Premium Midnight Glassmorphism UI**, **On-Device ML Kit OCR**, **Local SQLite**, and an optional **Cloudflare Workers Free-Tier Gateway**.

## Integrated Sources (14 Independent Adapters)

| # | Source | Category | Region | Key Required? |
|---|---|---|---|---|
| 1 | GDELT DOC 2.0 API | Public API | Global & India | No |
| 2 | Wikipedia REST API | Public API | Reference | No |
| 3 | Wikidata SPARQL | Public API | Reference | No |
| 4 | Google Fact Check Tools API | Free Keyed API | Global | Free key via Worker |
| 5 | Currents API | Free Keyed API | Global | Free key via Worker |
| 6 | NewsData.io API | Free Keyed API | India & Global | Free key via Worker |
| 7 | The Guardian Open Platform | Free Keyed API | International | Optional (`test` key fallback) |
| 8 | Google News RSS | Public RSS Feed | India & Global | No |
| 9 | BBC News RSS | Public RSS Feed | International & India | No |
| 10 | Reuters (via Permitted Syndication RSS) | Public RSS Feed | International | No |
| 11 | The Hindu National RSS | Public RSS Feed | India | No |
| 12 | Alt News Fact-Check RSS | Fact-Check Website | India | No |
| 13 | BOOM Live Fact-Check Feed | Fact-Check Website | India | No |
| 14 | Factly India Fact-Check RSS | Fact-Check Website | India | No |

## Quick Setup (100% Free — Works Directly from GitHub Mobile)

1. **Create a GitHub repository** and upload/push all files from this project.
2. **Customize Developer Profile**: Edit `app/src/main/java/com/truthscan/ai/config/DeveloperConfig.kt` to replace `[YOUR NAME]`, `[YOUR BIO]`, `[YOUR IMAGE]`, `[YOUR EMAIL]`, `[YOUR GITHUB]`, and `[YOUR WEBSITE]`.
3. **(Optional) Deploy Free Cloudflare Worker Gateway**:
   - Sign in to Cloudflare Workers Free Tier (`100,000 req/day`).
   - Create a Worker and paste `backend/worker.js`.
   - Under **Worker Settings -> Variables and Secrets**, add any free API keys you obtain:
     - `GEMINI_API_KEY` (Google AI Studio)
     - `GOOGLE_FACT_CHECK_KEY` (Google Cloud Console)
     - `CURRENTS_API_KEY` (currentsapi.services)
     - `NEWSDATA_API_KEY` (newsdata.io)
     - `GUARDIAN_API_KEY` (open-platform.theguardian.com)
   - Add your Worker URL as a GitHub Repository Secret named `WORKER_BASE_URL` (or paste it inside the app's **Settings** screen).
4. **Build APK via GitHub Actions**:
   - Push to `main` (or trigger **Actions -> TruthScan AI — Android Build & Release -> Run workflow**).
   - Download `TruthScanAI-Release-APK` or `TruthScanAI-Debug-APK` from the workflow artifacts.
   - Push a tag like `v1.0.0` to automatically publish a **GitHub Release** with attached APKs.
