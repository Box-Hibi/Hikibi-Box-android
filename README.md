# HiKibi Box 0.58 — referencias de diseño
Exportación de las dos interfaces reales de la aplicación: Clásica y Edición Cómic. Ambas comparten HTML y scripts; el tema Cómic añade comic50.css y comic50.js. No son dos aplicaciones separadas.

- interfaz/index.html: estructura original de todas las pantallas.
- interfaz/style.css, hikivibe.css, premium24.css, landscape36.css: estilos base.
- interfaz/comic50.css y comic50.js: tema Cómic, paletas, tipografías y ajustes.
- interfaz/*.js: comportamiento original, incluido reproductor, letras, video, biblioteca, artistas, ajustes y descargas.
- recovery/: GIF originales en fragmentos Base64. Ejecutar preparar_gifs.py para reconstruirlos en interfaz/.
- La interfaz original usa un puente Android Native. En un navegador normal no se garantiza reproducción, descarga o búsqueda real. Para diseño, usar datos de demostración y no modificar el motor.
- Destino final: Android nativo, Kotlin + Jetpack Compose. Solicitar prototipo HTML/CSS/JS responsive, recursos separados y especificación de componentes/estados/tokens de diseño. No migrar lógica de audio al prototipo.
