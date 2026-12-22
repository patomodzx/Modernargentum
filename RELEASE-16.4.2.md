# ARGENTUM 16.4.2

Esta es la versión Android nativa Java procedente del último proyecto enviado por Drive. No es un WebView ni una vista HTML.

## APK recomendada

Descarga únicamente `ARGENTUM-16.4.2-release.apk`.

SHA-256:

```text
7feffdd82e9e81b0a1ed54f06c54b62027d2463607ad7410b968e94b665e3817  ARGENTUM-16.4.2-release.apk
```

La APK fue compilada con Gradle, alineada con `zipalign` y verificada con `apksigner`. La firma de esta entrega es nueva; si ya existe una instalación firmada con otra clave, Android puede requerir desinstalarla antes de instalar esta versión.

## Qué se corrigió

- Aplicación Android nativa compilable con `applicationId com.argentum.app`, versión 16.4.2.
- Puente Shizuku real con detección de binder, solicitud de permiso y ejecución privilegiada con fallback explícito.
- Pantalla de conexión con apertura de Shizuku, permiso de notificaciones, emparejamiento/conexión ADB Wi‑Fi y verificación.
- Escaneo de aplicaciones lanzables instaladas y alta manual por nombre y paquete.
- Lanzamiento mediante `getLaunchIntentForPackage`; la arena nativa solo se usa si el paquete no está instalado.
- Aplicación del perfil antes de abrir el juego, restauración de tamaño/DPI y ajustes reversibles.
- Correcciones de compilación en Hugo, módulos y arena nativa.

## Verificación pendiente en un teléfono

La compilación y la firma se verificaron en el entorno de construcción. El emparejamiento inalámbrico, el permiso Shizuku, las notificaciones, los comandos del fabricante, la detección efectiva de juegos y el impacto de cada optimización requieren instalar esta única APK en el teléfono y probarlos allí. Si Shizuku no está activo y autorizado, ARGENTUM debe informar que no aplicó ajustes privilegiados en vez de fingirlo.
