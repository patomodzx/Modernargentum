# ARGENTUM · Android visual integrado

La carpeta `android/` contiene la aplicación Android nativa visual completa de ARGENTUM. Esta entrega conserva la interfaz de tarjetas, pestañas, animaciones de análisis, Game Space flotante, overlay FPS, perfiles, configuración de juegos y restauración de resolución.

## APK recomendada

Descarga únicamente `ARGENTUM-visual-shizuku-release.apk`.

SHA-256:

```text
caa90dd5c0533f8760ddf893d382c8304c1d0c0bbf8cdefe54dfe61acddabb26  ARGENTUM-visual-shizuku-release.apk
```

La APK está compilada como Release, firmada y verificada con `apksigner`. Está firmada con la clave debug/ad-hoc de esta base; una instalación existente firmada con otra clave puede requerir desinstalación previa.

## Integración realizada

- Interfaz visual nativa completa, no la pantalla Java mínima de la versión anterior.
- Game Space flotante con rail arrastrable, perfiles de rendimiento, resolución y FPS.
- Overlay FPS independiente y análisis animado antes de aplicar optimizaciones.
- Launcher de juegos instalados mediante `getLaunchIntentForPackage`.
- Resolución por juego y botón de restauración `wm size reset`.
- Puente Shizuku real con binder, solicitud de permiso y ejecución como shell/root cuando Shizuku está autorizado.
- Fallback explícito a shell/permiso ADB; no se presenta como conectado si no lo está.
- Android mínimo API 24 por el requisito de Shizuku 13.1.5.

## Limitaciones de prueba

La compilación y la firma fueron verificadas en el entorno de construcción. La autorización de Shizuku, notificaciones, overlay, conexión ADB inalámbrica, detección de paquetes y efecto de los comandos requieren instalar la APK en el teléfono físico. La compatibilidad concreta de comandos puede variar según fabricante y versión de Android.
