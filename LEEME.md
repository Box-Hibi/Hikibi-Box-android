# HiKibi Box · Nova 12.2

Edición de prueba para Android 8 o superior. La rama `nova-12-ui` parte del commit `1962822478b67b4eae0ed915927b9cb467c04033` de `nova-lab`. Su identificador es `com.hikibi.box.nova4`. La versión `12.2-nova.1` usa el código 101.

## Novedades de Nova 12.2

- En Biblioteca puedes fijar playlists con una pulsación larga. El filtro de Canciones conserva favoritas, recientes y descargas. En Inicio → Ver todo alterna entre cuadrícula y lista.
- Busca opciones con la lupa de Ajustes. La barra flotante y la burbuja sobre otras aplicaciones tienen interruptores independientes.
- En una fila de canción, desliza a la derecha para revelar A la cola o a la izquierda para revelar Descargar. Toca la acción para confirmarla. Usa Biblioteca → Artistas y el botón + del perfil para seguir a un artista. Tocar un crédito múltiple permite elegir a quién abrir.
- Mantén pulsado el reproductor para elegir Obsidiana o editar Órbita. En Editar → Controles selecciona Anillo, Progreso o Sin efecto. La visualización depende del audio procesado durante la reproducción y de la opción Movimiento. Las letras se configuran por separado.
- El motor de descarga se prepara en segundo plano. Un rechazo de acceso explícito no provoca reintentos de la cola. Los archivos autorizados también se pueden importar desde Biblioteca → Locales.

## Uso

- En Ajustes → Apariencia se eligen el color, el reflejo de las superficies, las esquinas, el fondo OLED, la densidad de la biblioteca, las secciones de Inicio, los gestos hápticos y el movimiento.
- En Ajustes → Iconos se conservan los ocho iconos del lanzador. El cambio puede tardar en aparecer en la pantalla de inicio.
- La portada del reproductor abre la letra al tocarla. Mantenerla pulsada o tocar el nombre de HiKibi abre la personalización. Desliza a los lados para cambiar de canción, hacia arriba para abrir la letra o hacia abajo para minimizar.
- Toca el minirreproductor para ampliarlo. También admite deslizamientos horizontales y hacia arriba. Mantenerlo pulsado abre las acciones de la canción.
- En Biblioteca → + → Importar música se pueden elegir canciones, carpetas o una playlist pública por enlace. En Ajustes → Biblioteca y datos se exportan e importan las copias de listas, favoritas en línea y preferencias. Los archivos locales y las descargas se conservan por separado en el teléfono.
- Para usar la burbuja, habilita Burbuja sobre otras apps en Ajustes y concede el permiso de Android. Un toque muestra los controles, dos muestran la letra. Arrastra la burbuja para moverla.
- La notificación usa MediaSession. Android decide la composición final en la pantalla bloqueada. La opción Alta frecuencia solicita hasta 120 Hz según los modos compatibles de la pantalla y las decisiones de Android.

## Arquitectura

La interfaz principal se implementa en Kotlin con Jetpack Compose en `app/src/compose/java/com/hikibi/box/PerfHost.kt`. Los paneles de detalle se integran mediante `performance.js` y `nova12.css`. Se mantiene la comunicación con el motor, la lógica de extracción, el procesado de sonido, las listas, las descargas y los proveedores de Nova 11. El cambio en PlaybackService se limita a la presentación de la notificación.

La aplicación usa una interfaz oscura única. Los ajustes antiguos se migran al cargar el perfil. Para impedir cambios involuntarios de reproducción, los menús de otras canciones envían la colección y el identificador de la fila seleccionada.

## Compilación y pruebas

El flujo `.github/workflows/performance.yml` se ejecuta en `nova-12-ui`. Usa Java 21, Gradle 9.9.3, la plataforma Android 37.0 y las herramientas de compilación 36.0.0. La firma se aplica en el flujo del repositorio. Nunca incluyas claves de firma en el código fuente.

```sh
gradle :app:assembleDebug -Pedition=B
gradle :app:connectedDebugAndroidTest -PnovaTest -Pedition=B
```

El primer comando compila para ARM de 32 y 64 bits. Una compilación local sin la firma habitual de Nova no permite actualizar la instalación existente. El segundo comando requiere un emulador x86_64 con Android 14 y genera capturas de prueba con datos sintéticos.

Con Node.js, Playwright 1.56.1 y Chrome disponibles, los controles de interfaz se prueban desde la raíz del proyecto. La variable opcional `CHROME` permite usar otro ejecutable de Chromium.

```sh
node tests/nova.cjs
node tests/nova4.cjs
node tests/nova12.cjs
```

Las pruebas usan señales de audio, respuestas simuladas y video local. La disponibilidad de cada proveedor externo y el rendimiento sostenido de una pantalla de alta frecuencia se deben medir en equipos reales. Las licencias se encuentran en `app/src/main/assets/licenses`.
