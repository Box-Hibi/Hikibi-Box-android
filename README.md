# HiKibi Box Android experimental
Proyecto independiente basado en el diseño HTML proporcionado. Android 8+.

## Compilar
Android Studio: abrir esta carpeta, sincronizar Gradle, Build > Build APK(s). Requiere JDK 17, SDK 35, Gradle 8.9. O subir todos los archivos, incluida `.github`, a un repositorio GitHub y abrir Actions > Compilar APK > Run workflow; descargar el artefacto si la compilación termina correctamente. No se ha compilado en el entorno de creación.

## Motor
NewPipeExtractor (GPL-3.0, https://github.com/TeamNewPipe/NewPipeExtractor), filtro MUSIC_SONGS, MediaPlayer nativo, LRCLIB. La API de extracción es no oficial, puede fallar, y debe usarse respetando permisos de contenido y condiciones del proveedor. No se garantiza acceso sin anuncios o a todo el catálogo. No incorpora MPV de Windows. Los resultados no son simulados. Favoritos e historial locales. Letras sin sincronización automática en esta revisión. No hay servicio de reproducción en segundo plano garantizado, descargas, playlists editables ni funciones sociales todavía. Antes de distribuir, revisar GPL y las licencias de dependencias; proporcionar el código fuente correspondiente y avisos requeridos. No se ha probado en un dispositivo.
