# AB BOT (fresh Android project scaffold)

## Build
- Android Studio: open this folder, use JDK 17 and Android SDK 35, then Sync.
- Or GitHub Actions: push this folder to a GitHub repository. The workflow runs unit tests and builds `app-debug.apk`.
- This archive does not include Gradle wrapper binaries. Android Studio can generate a wrapper, or CI uses the installed Gradle 8.9.

## Current implementation
- Kotlin + Jetpack Compose dashboard
- Market selector and 1m / 5m forecast horizon
- Candle model and EMA, RSI, ATR, SMA calculations
- Baseline heuristic forecast engine
- Market-data provider interface and fallback repository
- Room prediction record, DAO and database
- Foreground service declaration for future MediaProjection integration
- GitHub Actions workflow and unit tests

## Not yet implemented
- No concrete live market-data provider adapters or API keys
- No Quotex OTC feed or broker API integration
- No MediaProjection permission flow, screenshot capture, chart-region detection, OCR-to-candle extraction, or OpenCV processing
- No floating overlay, voice alerts, trained AI model, adaptive online learning, or outcome settlement pipeline
- No claim of real-world prediction accuracy

The dashboard button intentionally analyzes generated demo candles only. It must not be used as a live trading signal. Ordinary Forex API data must never be labelled as Quotex OTC data. Add providers only through their documented and permitted APIs, preserving source, timestamp, market type and interval.
