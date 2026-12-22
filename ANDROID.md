# ARGENTUM Android (APK compilable)

La app web de este repositorio es el **panel/prototipo**. La versión para teléfono está en `android/` y es una **aplicación Android nativa en Java** (ni WebView ni HTML): compila a APK con Gradle en GitHub Actions o en AIDE PLUS.

## Cómo obtener el APK
- **GitHub:** push a `main` o Actions → `Build ARGENTUM APK` → descarga el artefacto `ARGENTUM-APK` (`app-debug.apk`). Una release adjunta el APK automáticamente.
- **AIDE PLUS:** importa `android/` como proyecto Gradle, o crea un proyecto nuevo y copia `app/src/main/`; para compilar sin internet ejecuta `android/fetch-shizuku-aars.sh` y copia los AAR a `android/app/libs/`.

## Funciones que realmente hacen algo
1. **Shizuku real:** `rikka.shizuku.ShizukuProvider` en el manifest, escucha de binder, `checkSelfPermission`/`requestPermission` y ejecución de comandos con identidad shell/root (reflexión a `newProcess`, con fallback honesto si no hay permiso).
2. **Notificación que sí llega:** canal `argentum_pairing` con `IMPORTANCE_HIGH` creado en `Application.onCreate()` **antes** de `notify()`, permiso `POST_NOTIFICATIONS` solicitado al abrir, botón de prueba, y avisos al emparejar, conectar, aprender y terminar partida.
3. **ADB inalámbrico:** `settings put global adb_wifi_enabled`, lectura de `service.adb.tls.port`, `adb mdns services` para el puerto de emparejamiento, `adb pair` con código de 6 dígitos, `adb connect`, `adb devices` y bitácora de eventos. Si el teléfono no trae el binario `adb`, lo dice claramente y guía al usuario.
4. **Abre el juego de verdad:** `getLaunchIntentForPackage()` + `startActivity()`; aplica el perfil con Shizuku **antes** de abrirlo y restaura al salir. Ya no manda a un juego HTML.
5. **Optimizador reversible:** 8 ajustes con comandos reales (`cmd power`, `settings put system peak_refresh_rate`, escalas de animación, `cmd deviceidle`, `zen_mode`, etc.), `wm density`/`wm size` por juego y restauración exacta de la línea base guardada.
6. **Detección automática:** servicio en primer plano con `UsageStatsManager.queryEvents`, aplica el perfil al detectar `MOVE_TO_FOREGROUND` y restaura en `MOVE_TO_BACKGROUND`.
7. **IA ARGENTUM:** un cambio seguro por partida (Fluidez, DPI, modo, renderizador, FPS), puntuación `avgFps*0.6 + low1*0.4 - jank*0.15`, guarda el mejor en SQLite, lo aplica con "Usar lo mejor" y **deshace** el cambio si los FPS caen >8 %.
8. **Medición real:** `Choreographer` para FPS, 1% low y tirones; `ACTION_BATTERY_CHANGED` para temperatura; histórico de partidas por juego.
9. **Base de datos SQLite:** juegos (catálogo + escaneo de `CATEGORY_GAME` instalados), perfiles, partidas, memoria de IA, tweaks y eventos; export/import de copia de seguridad en JSON.
10. **Extras útiles:** Tile de Ajustes rápidos para optimizar/restaurar, búsqueda y alta de paquetes, perfiles Battery/Balance/Maximum, acceso a estadísticas de uso y No molestar, verificación de permisos, `am force-stop` para reiniciar un juego, y arena Canvas nativa de práctica para cuando el juego no está instalado.

## Limitaciones honestas
- minSdk 30 (Android 11+): la depuración inalámbrica no existe en versiones anteriores.
- Sin Shizuku activo y con permiso concedido, los comandos privilegiados no se aplican; la app lo indica en vez de fingir que funcionó.
- `adb pair`/`connect` requieren que el fabricante incluya el binario `adb` y que la Depuración por Wi-Fi esté activa; si no, la guía del emparejamiento nativo está en la pantalla.

---

# Versión 16.4.2+ · Hugo, panel de borde e idiomas

## Idioma del dispositivo
`Lang.java` lee `Configuration.getLocales().get(0)` al entrar, normaliza variantes regionales (pt-BR, zh-CN, in-ID) y carga `assets/i18n/<codigo>.json`. Cadena de fallback: idioma actual → inglés → frase original. 15 idiomas: español, inglés, indonesio, hindi, portugués, francés, alemán, japonés, coreano, chino, ruso, árabe, turco, vietnamita y tailandés. Selector manual en Ajustes y en el panel de borde (persistente). Todo el texto de las Activities pasa por `Lang.t`.

## Panel de borde (no burbuja)
`HugoService` crea con `WindowManager` una barra fina de 7 dp en el extremo (izquierda o derecha, altura arrastrable y recordada). Al deslizar **hacia adentro** (>36 dp) se abre un panel lateral translúcido con `OvershootInterpolator`, fade y entrada escalonada de controles; requiere `SYSTEM_ALERT_WINDOW` y se pide en el wizard. Controles: Hugo en vivo, accesos a juegos, Optimizar, Captura, Ping, No molestar, Restaurar, Idioma, ARGENTUM, Cerrar y switch de vigilancia.

## Hugo vigila el juego sin que salgas
- `HugoBrain` mide FPS reales con `dumpsys SurfaceFlinger --latency <layer>` y cae a `dumpsys gfxinfo <pkg>` (percentil 50 y % de jank). **Cero fabricación**: si no hay datos muestra N/A.
- Escalera de 5 escalones (CPU Boost, animaciones 0.5x, `cmd game mode performance`, escudo DND, standby) con cooldown de 8 s y **verificación de lectura** (`settings get`), guardia térmica a 44 °C, límite con batería <20 % y retroceso tras 30 s estable.
- Cada decisión se guarda en la tabla `hugo`, se muestra en el panel y genera notificación de baja prioridad; todo ocurre mientras el juego está en primer plano.

## Ideas asimiladas de la competencia, hechas mejores
HyperEngine-Game-turbo-Pro (edge trigger, Wild Boost, watchdog de Hz), FpsMAXXING (SurfaceFlinger de solo lectura, monitor opt-in), gamebooster-shizuku (Apply & Verify, A/B con gfxinfo, multi-idioma), SnapBoost/Thermal HUD/DroidPerf (overlay honesto, N/A, guardia térmica), Game Space/Game Turbo/Game Booster (sidebar deslizable, DND, ping, reportes). Se asimilaron los conceptos y se implementaron con verificación, honestidad de métricas, reversibilidad y diseño propio.

## 15 ideas propias integradas
Escalera verificada, cero fabricación, benchmark A/B, captura screencap, ping real, guardia térmica, ahorro por batería, reporte de sesión, wizard de permisos, barra arrastrable con lado configurable, accesos e idioma en el panel, animaciones spring/escalonadas, Tile de ajustes rápidos, escaneo CATEGORY_GAME y bitácora de decisiones.

## Nuevas clases
`Lang`, `HugoBrain`, `HugoService`, `Capture`, `Bench`, `OnboardingActivity`; tablas `hugo` y métodos `report()`/`hugoLog()` en `ArgentumDb`; `AutoDetectService` publica el juego activo para que Hugo sepa qué medir.
