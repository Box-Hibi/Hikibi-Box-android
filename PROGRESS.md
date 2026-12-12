# Android · native-rebuild · base 0.58 (add9eab)
- Referencia existente en docs/native-rebuild/AUDIT-0.58.md. Clásica y Cómic siguen activas.
- PlaybackService conserva reproductores, precarga, efectos, foco y cola. SessionPlayer.kt expone Media3. Estado nativo separado, sin migración destructiva. Reapertura tras muerte de proceso en pausa.
- YouTube Music prioritario, créditos en Compose, perfiles con Room, crossfade en DataStore, caché HD y reloj audiovisual compartido. Migración parcial.
- PlaybackProbe en emulador temporal API 37. Instrumentación sin argumentos para continuidad y TTML, -e recover yes para restauración, -e fade yes para solapamiento y -e network yes para catálogo y streaming.
- APK debug verificado con Android Debug. Continuidad local, cambio sin actividad y restauración en pausa a 7820 ms comprobados. Solapamiento Media3 confirmado. Für Elise (YouTube Music) pasó de 80 a 10869 ms sin actividad. No es prueba de canción completa.
- Pendiente validar en dispositivo físico, reconexión prolongada, consumo y firma original. Avanzar proveedores de karaoke, perfiles y paridad de cola automática sin UI. No publicar.

## Native continuation
- Added network wake mode, validated reconnect callback, queue cursor/visited persistence, Better Lyrics `lyrics`/`ttml` payload support and test, artwork selection retention and artist language reload retaining ID.
- Experimental CI produces separate-package debug APK without touching the stable release. Stable publication restricted to main in branch workflow.
- No completed native UI replacement yet. Physical-device long playback and performance validation pending. No claim of complete artist or lyrics coverage.

## 0.59 native continuation
- Original package and stable signing key restored for branch artifact; certificate must match latest public APK. No release publication.
- Native Compose lyrics settings, non-destructive Room raw-state snapshot/mirror, background WebView pause/resume, QQ QRC and KuGou LRC fallback with fixtures. Artist thumbnail treated as portrait, not banner.
- Room mirror is migration foundation, not yet normalized native library or replacement for WebView. Original settings/data retained. Full Compose migration, provider coverage and physical-device prolonged tests remain pending.

## 0.60
- Service retries same track once with invalidated URL and generation guards before final error; bounded background skipping. Requires playback regression testing.
- Native artwork resolver checks actual square dimensions; provider originals from YTM, iTunes and Deezer, strict metadata match, no bitmap upscale. Expanded UI receives resolved cover. Live image quality still must be tested.
- Native Compose storage information dialog. Legacy UI retained. Signed branch build only.

## 0.61
- 0.60 signed CI passed. Added optional Compose library browser: real favorites/history/downloads/playlists, search, lazy song lists, play/shuffle and management handoff to existing controls. No destructive database changes. Legacy library remains for editing/imports and parity. No full WebView removal yet.

## 0.62
- Added optional native Compose search dialog with direct catalog calls on IO, explicit query, lazy results and bounded thumbnail decoding. Selection passes the real queue through existing playback bridge. Legacy search/explore retained. Full native navigation, mixes and playback UI still pending. CI and device validation pending.

## 0.63
- 0.61 signed build passed. 0.62 CI failed before compilation resolving KSP 2.3.5 (same plugin worked in 0.61). Retained known configuration and retried via new build.
- Moved mix scoring and selection to UI-independent Kotlin with existing four assets and original UI binding. Legacy algorithm retained as fallback. New UI can consume MixEngine directly. Runtime parity and signed CI pending.

## 0.64
- Room schema v2 with explicit non-destructive migration: ordered collection and track tables, observable DAO queries, synchronized legacy writes. Preserves original JSON including custom art and unknown fields.
- Favorite toggle and new playlist generation moved to Kotlin, wired to legacy UI with fallback. Room remains a mirror until native writes/read parity is validated. No new provisional screen.
- Signed build and real migration tests pending.

## 0.65
- Added UI-independent Kotlin queue recommendation policy, URL/title-artist deduplication and recent-history exclusion. Background service can extend eligible queues when no Activity is attached; bounded query attempts, cancellation guards, existing catalog provider and persisted queue.
- Legacy foreground autoplay retained for parity; repeat and offline modes are excluded from background extension. No new provisional UI. Device tests and signed build pending.

## 0.65 stabilization
- Fixed NativeSearch calling a method in MainActivity.Bridge instead of MainActivity. Added explicit Activity catalog API and JSONArray type.
- CI retries dependency resolution failures only, does not retry compiler errors. KSP availability remains external. No new features; signed compilation must pass before further migration.
