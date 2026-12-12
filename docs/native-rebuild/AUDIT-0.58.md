# Auditoría previa a la migración nativa

Referencia: `v0.58`, commit `add9eab689328380798fa6c78e84a1e26f3ade1c`.
Fecha: 2026-12-12. Rama de trabajo: `native-rebuild`.

Esta es una auditoría estática del código, no una certificación de funcionamiento.
El inventario adjunto registra archivos, hashes, funciones JavaScript con nombre,
métodos detectados, claves de datos, puente Android y orden de carga. Las expresiones
regulares son un índice auxiliar, no un analizador semántico completo.

## Funciones y contratos que deben conservarse

| Área | Comportamiento de 0.58 | Implementación de referencia |
|---|---|---|
| Catálogo | Búsqueda paralela YouTube Music/YouTube; deduplicación por video; caché de consultas 5 min; selección de audio 64/128/160 kbps | InnerTubeCatalog, HiKibiAudioEngine, search17 |
| Reproducción | Play/pausa/seek; cola; anterior reinicia tras 3 s; navegación anterior/siguiente; aleatorio; repetir cola/canción; restauración en pausa | MainActivity, app, polish26, fix39 |
| Continuidad | Precarga siguiente; resolución de URL con TTL 90 s; timeout; reintentos de red; watchdog; alternativa verificada por título/artista/duración; salto de fallos limitado | FastAudioPlayer, HiKibiAudioEngine, finish51 |
| Crossfade | Dos reproductores; mezcla de potencia constante cos/sin cada 40 ms; 5 s por defecto, configurable 1–12 s; precarga necesaria; excluye audio local; no transición anticipada durante temporizador | MainActivity.fadeTick/fadeRamp, release38, fix39 |
| Recomendaciones | Historial, favoritos y contadores; cuatro mixes; ponderación por artista, frecuencia y recencia; caché; cola infinita en descubrimiento; autoplay de playlist opcional; exclusión de 25 recientes; hasta 15 consultas | app.renderMixes/recommend, fix39 |
| Biblioteca | Favoritos, historial (100), más escuchadas, locales, descargas; filtros; creación/edición/borrado de playlists; portada/banner propios; selección múltiple; sugerencias; compartir JSON sin archivos locales | app, improvements, playlist-dialogs, fix39 |
| Importaciones | Playlists públicas YouTube/Music, Spotify embed y Deezer; máximo 300; progreso; detección de importación repetida; correspondencia por búsqueda; importación de texto disponible en puente | MainActivity, PublicPlaylist, fix39 |
| Audio local | Selector de archivos múltiple y carpetas recursivas; copia privada; metadatos y portada embebida; decoder PCM + respaldo MediaPlayer; reparación no destructiva de M4A antiguos | MainActivity, LocalPcmPlayer, AudioTags |
| Descargas | yt-dlp; tres simultáneas; pausa/reanudación/prioridad/reintento; playlists completas; descarga HTTPS directa; asociación manual; índice persistente; eliminación individual/múltiple conservando playlists | DlpAudio, MainActivity, offline, audio27, ui30, downloads33, fix39 |
| Sin conexión | Detección de red validada; preferencia por copia local; filas no disponibles desactivadas; portadas locales; mensajes y GIF | offline, OfflineCover, finish51 |
| Hibi Audio | EQ cinco bandas y presets; graves; virtualización; ganancia; velocidad y conservación de tono; reset; efectos sujetos al dispositivo y excluidos del decoder local | FastAudioPlayer, gibi25, release38 |
| Temporizador | Presets, personalizado 1 s–7 días, fin de canción, cancelación; reloj monotónico Android | MainActivity, app |
| Letras | Better Lyrics TTML con score mínimo .85, fallback LRCLIB; tiempos por línea/palabra; offset; caché LRU 32; búsqueda/reintento; tap para seek; importación Enhanced LRC hasta 1 MB; seguimiento manual; karaoke; tamaño 75–180%; transiciones | MainActivity, experience, karaoke23, lyrics58 |
| Video | Búsqueda de video oficial con validación de identidad/duración; hasta 1080p; audio independiente; corrección de desfase; controles autoocultables; letras superpuestas; liberación cuando no visible | OfficialVideo, motion38, video57 |
| Artwork | Variantes HD de proveedor, fallback; caché offline; extracción de paleta; fondo animado; reescalado/nitidez opcionales locales con límite de trabajos y caché | OfflineCover, MainActivity, artwork56, personal47 |
| Artistas | Pantalla de canciones por búsqueda; seguir/dejar de seguir; retrato de canal YouTube o SoundCloud; biografía Wikipedia con filtro de ambigüedad; banner derivado del retrato | ui30, personal47, profile52, finish51 |
| Perfil personal | Nombre, bio, avatar, banner, marcos, colores/efectos, insignias, tiempo escuchado diario/semanal/total, bienvenida y mascota personalizable | hikivibe, premium24, experience |
| Apariencia | Claro/oscuro y alias de launcher; clásica/cómic con paletas/fuentes/contornos/sombras; gestos, miniplayer, modo expandido/horizontal, accesibilidad de movimiento reducido, intro y GIF originales | HTML/CSS, premium24, comic50, intro38, optimization49 |
| Idiomas | Traducción dinámica ES/EN/PT/JA; biografía acepta además FR/DE/IT/KO; traducción incompleta de algunos textos dinámicos | language56, profile52, MainActivity |
| Sistema | Sesión multimedia Android y notificación; widget; permisos; instalador de APK con comparación de firma/paquete/versión; consultas de actualización periódicas y en primer plano | MusicControls, MusicWidget, UpdateCheck, UpdateInstallReceiver |
| Otros | Estadísticas de almacenamiento; borrar historial/contadores; enlaces Discord/TikTok; privacidad; ayuda/creador; algunas secciones sociales son placeholders sin backend | repair15/16, hikivibe, finish51 |

## Hallazgos que requieren atención

1. El reproductor, focus, temporizadores y ejecutores pertenecen a MainActivity.
   `onDestroy` libera audio. No hay foreground service ni sus permisos.
2. La cola, la decisión de crossfade, recomendaciones y estadísticas dependen de
   JavaScript. Un servicio vacío o mover solamente ExoPlayer no elimina esa dependencia.
3. `MusicControls.update` consulta JavaScript cada 300 ms incluso en segundo plano.
   El widget usa una referencia estática a controles ligados a la Activity.
4. `InnerTubeCatalog` aplana `song.artists` con `joinToString`. Se pierde identidad.
   No separar por coma o `&`: esos caracteres pueden pertenecer a un nombre real.
5. Artwork mezcla originales de proveedor con reescalado. Los originales HD deben
   distinguirse de imágenes ampliadas; no inventar detalles ni prometer una resolución
   que el proveedor no entregue. Validar dimensiones, formato, tamaño y cancelación.
6. JS llama a `artistPhoto` y `cacheSize`, inexistentes en el puente 0.58.
   No confundir una opción visible con una función operativa. Deben repararse en migración.
7. Algunas escrituras de playlists, avatar y tema usan directamente localStorage;
   `hibi-ui-state` no es un respaldo completo. Incluso puede contener un valor anterior.
8. `AudioTags.embed` devuelve false intencionadamente; conservar audio e índice,
   incluida la reparación de archivos de versiones anteriores.
9. Hay numerosos wrappers que reemplazan funciones anteriores. El orden de carga
   de los 32 scripts es parte del comportamiento y está en el inventario.
10. El workflow manual de compilación original puede publicar como estable desde
    cualquier rama si encuentra la firma. La rama experimental debe impedirlo.

## Compatibilidad de datos y firma

- Mantener `com.hikibi.box`, minSdk 26, aliases DarkLauncher/LightLauncher y archivos.
- Firma: conservar las variables `HIBI_KEYSTORE_FILE`, `HIBI_STORE_PASSWORD`,
  `HIBI_KEY_ALIAS`, `HIBI_KEY_PASSWORD`. No generar otra clave estable.
  La clave privada no viene con el repositorio. La compatibilidad de instalación
  requiere comparar el certificado del APK anterior con el futuro firmado.
- Origen WebView: `file:///android_asset/index.html`; no eliminar su almacenamiento.
- Preferencias: `hibi-ui-state`, `audio`, `offline_index`, `updates`, preferencias
  privadas de Activity. Consultar el inventario para claves por archivo.
- Archivos: `files/music`, `files/offline_covers`, `files/stream-cache`, `motion.mp4`;
  caches `local-playback`, parciales de descargas y actualización.
- Importación futura: snapshot íntegro de WebView y preferencias, transacción Room,
  marcador de migración solamente tras validar conteos y relaciones; reejecución
  idempotente; conservar campos desconocidos y originales. No usar migración destructiva.
- Los datos de ambas fuentes pueden divergir: resolver por clave con reglas explícitas
  y conservar ambas copias antes de elegir. No borrar localStorage al migrar.

## Arquitectura objetivo y orden de sustitución

1. Herramientas reproducibles, inventario, compilación base y barrera de publicación.
2. Modelos Kotlin y políticas verificables de cola/recomendaciones/crossfade.
3. Servicio Media3 dueño del audio, cola y focus; MediaController para cualquier UI.
4. Room para biblioteca, relaciones canción-artista, playlists, historial y progreso;
   DataStore para preferencias; migración no destructiva y verificable.
5. Repositorios independientes de catálogo, artistas, artwork, letras y descargas.
6. Sustitución progresiva mediante adaptadores; Compose consume estado y comandos.
   Las dos interfaces futuras comparten los mismos casos de uso y motor.
7. Retirar WebView sólo cuando cada fila de la matriz esté implementada y probada.

Referencia técnica del servicio:
https://developer.android.com/media/media3/session/background-playback

## Pruebas de aceptación pendientes para el cambio de motor

- Reproducir con pantalla apagada, Home y Activity destruida; verificar progreso,
  cola, notificación, Bluetooth y widget sin JavaScript; distinguir cierre forzado
  del usuario de destrucción normal de Activity.
- Crossfade: curva, duración, canción corta, precarga lenta, buffer, seek, pausa,
  pérdida de focus, repeat-one, temporizador y exclusión local según referencia.
- Recomendaciones: fixtures de historial/favoritos/contadores; mismos scores,
  deduplicación, recencia, autoplay, contexto finito y modo offline.
- Migración: instalar sobre 0.58 con misma firma y datos reales copiados; comparar
  biblioteca, orden, imágenes, preferencias, LRC, archivos y reinicio interrumpido.
- Medir RAM/CPU/batería con el mismo dispositivo, canciones y duración antes/después.
  No afirmar ahorro basándose únicamente en cambiar de tecnología.
