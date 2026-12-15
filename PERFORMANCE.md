# HiKibi Performance 0.80

Instala A, B y C junto a la edición estable. Cada variante usa su propio espacio de datos y una firma de pruebas. La edición C permite volver a las interfaces Clásica, Cómic y Deck mediante Interfaz completa. El botón C abre Compose. Las funciones avanzadas como video y letras siguen usando las pantallas originales y su reloj de reproducción.

En Ajustes puedes compartir listas, favoritas de YouTube y apariencia entre pruebas mediante un archivo JSON. Las canciones locales y las descargas se mantienen en cada instalación. La 0.80 oficial no tiene exportador de Performance.

Para comparar, usa el mismo álbum, salida, volumen y brillo. Cierra las otras ediciones. Prueba primero con música local y pantalla apagada durante 30 minutos. Repite con la pantalla encendida, letras y video por separado. Registra batería inicial y final, duración, temperatura, cortes, demoras y respuesta de los controles. Espera a que el teléfono vuelva a la misma temperatura antes de repetir.

Compila con Gradle mediante `gradle :app:clean :app:assembleDebug -Pedition=A`, cambiando la letra por B o C. El flujo de pruebas nunca marca la entrega como estable. No mezclar la configuración de paquetes o los flujos de publicación de esta rama con la rama oficial.
