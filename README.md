# Open Camera (Material You · Nothing Phone 4a)

Модернизированное Android-приложение камеры на базе концепции Open Camera с дизайном **Material You**, темой **Nothing Obsidian** и оптимизацией под аппаратную платформу **Nothing Phone (4a)**.

## Оптимизации под Nothing Phone (4a)
- **Калиброванные оптические модули**:
  - `0.6x` — 8MP Sony IMX355, 120° Ultra-Wide
  - `1x` — 50MP Samsung ISOCELL GN9, f/1.88, OIS
  - `2x` — 50MP In-Sensor Crop
  - `3.5x` — 50MP Samsung ISOCELL JN5, Periscope
  - `7x` / `30x` / `70x` — Periscope Hybrid / Ultra Zoom (при поддержке сенсором)
  - Фронтальная `0.8x` / `1x` — 32MP, f/2.2 (ограничение видео до 1080p·60fps для стабильности)
- **Режим 50MP**: максимальная стратегия разрешения, JPEG качество `98`, повышенный приоритет детализации.
- **Профили Nothing True / ISP**: настройка `EDGE_MODE_HIGH_QUALITY` и `NOISE_REDUCTION_MODE_HIGH_QUALITY` для чистой текстуры без перешарпа.
- **Glyph Fill Light**: экранная подсветка для макро и портретов с регулировкой цветовой температуры (холодный / тёплый).
- **Видео 4K·30 / 1080p·60**: явный таргет частоты кадров `CONTROL_AE_TARGET_FPS_RANGE` и разделённый OIS/EIS.
- **Pro-режим Camera2**: ручные ISO, выдержка, фокус (AF-C/AF-S/MAC/INF/MF), EV, баланс белого, живая гистограмма и уровень горизонта.

## Как скачать и установить APK на телефон через GitHub
1. Отправьте проект в свой репозиторий GitHub.
2. Откройте вкладку **Actions** в репозитории и дождитесь завершения сборки **Build Open Camera APK** (тесты + сборка APK запускаются автоматически).
3. Откройте последний успешный запуск → раздел **Artifacts** → скачайте **OpenCamera-Nothing4a-debug-apk**.
4. Распакуйте ZIP на телефоне и установите `app-debug.apk` (при необходимости разрешите установку из браузера/файлового менеджера).

## Локальная сборка
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```
Готовый APK будет находиться в `app/build/outputs/apk/debug/app-debug.apk`.
