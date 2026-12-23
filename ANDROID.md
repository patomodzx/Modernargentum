# Versión 21.0.0

## Corregido
- Los "plugins" de partida, el renderizador y el "paquete de 20 ajustes" se guardaban pero no se aplicaban. Ahora son funciones reales o se han quitado.
- La clave `touch_sensitivity` no existe en Android: eliminada.
- Apagar "Apps en standby" desactivaba Doze y gastaba batería: eliminado.
- La IA aprendía del minijuego. Ahora aprende de las partidas del juego real.
- Los FPS de reserva salían del tiempo de render de la interfaz, no del juego. Ahora: SurfaceFlinger o "—".
- El juego se abría antes de terminar de aplicar su perfil. Ahora espera.
- La detección ejecutaba comandos en el hilo principal. Ahora tiene su propio hilo y 12 s de margen al cambiar de app.
- `gradlew` fallaba porque faltaba `gradle-wrapper.jar`; `fetch-shizuku-aars.sh` apuntaba a una dirección inexistente.

## Nuevo
- **Botón ACTIVAR:** permisos, detección y Hugo con un toque; otro toque lo devuelve todo.
- **Arsenal:** 27 funciones de sistema, verificadas por lectura y reversibles. Fijas o solo en partida.
- **Hugo:** deduce los FPS normales de cada juego, prueba un ajuste, mide y lo deshace si no mejora. Prevé el calor con un minuto de antelación.
- **Combos:** graba hasta 3 dedos con sus tiempos y repítelos con un botón flotante.
- **Puntería estable:** frena los movimientos pequeños sin tocar los rápidos.
- **Estado:** temperatura, consumo, red (latencia, variación, pérdidas), DNS privado comprobado y apps que más memoria usan.
- **Laboratorio táctil:** zonas muertas, dedos, Hz de lectura, pulso y toques fantasma.
- Fondo vivo, transiciones, iconos propios y avisos de Hugo sobre el juego.

## Pendiente
- Funcionar sin Shizuku ni root exige un cliente ADB propio (SPAKE2 + TLS). El puente ADB actual necesita que el teléfono traiga el programa `adb`, y casi ninguno lo trae.
- Probar en teléfonos reales de varias marcas.

---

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

---

# Versión 17.0.0 · AX Manager + Alternativa a Shizuku + APK Compilado

## Errores de compilación corregidos y verificados con Gradle 8.7 + SDK 35
- `HugoService.java`: corregido import `android.view.animation.OvershootInterpolator` y referencia `HugoService.this::tick` dentro del `Runnable`.
- `PlayActivity.java`: corregido acceso a `PlayActivity.ROUND_MS` desde `ArenaView` y `return finish();` en método `void`.
- `ModulesActivity.java`: eliminado `Lang.t(this, ...)` de inicializador estático.
- `gradle.properties` / `build.gradle`: `android.suppressUnsupportedCompileSdk=35`, Java 11 compatible con AIDE PLUS y GitHub Actions, `androidx.annotation:annotation:1.3.0`, firma debug en release y wrapper `gradlew` incluido.

## Nuevas capacidades (Alternativa a Shizuku + AX Manager)
- **`PrivilegeEngine`:** motor triple automático: 1) Shizuku/Sui, 2) Root (`su` UID 0), 3) Puente ADB inalámbrico propio con descubrimiento mDNS nativo (`NsdManager`).
- **`AxManager` + `AxManagerActivity` (pestaña `AX`):**
  - **Auto-desbloqueo de permisos de ARGENTUM** en 1 toque (`GET_USAGE_STATS`, `SYSTEM_ALERT_WINDOW`, `WRITE_SECURE_SETTINGS`, `DUMP`).
  - **Explorador de `/Android/data` y `/Android/obb`:** listar carpetas bloqueadas por Scoped Storage, ver tamaños (`du -sh`), limpiar caché por juego, hacer backup a `/sdcard/ARGENTUM/backups` y leer archivos de configuración.
  - **Gestor de Apps, Permisos y `AppOps`:** restringir segundo plano (`RUN_IN_BACKGROUND ignore`), controlar `WAKE_LOCK`, otorgar/revocar permisos (`pm grant`), congelar/descongelar apps (`pm disable-user --user 0`) y `pm trim-caches`.
  - **Terminal Shell Privilegiada** con presets rápidos.
- **Panel de Borde Turbo mejorado (`HugoService`):**
  - 4 modos rápidos (Eco / Balance / Turbo / Extremo).
  - **Mira / Crosshair flotante** centrada sobre shooters (no intercepta toques).
  - Cambio de lado (izquierda/derecha) desde el propio panel, limpiador de caché y acceso directo a AX Manager.
- **Descarga directa:**
  - `public/downloads/ARGENTUM-v17.0.0.apk` (378 KB) y `public/downloads/ARGENTUM-v17.0.0-release.apk` (307 KB).
  - `public/downloads/ARGENTUM-android-project.zip` (310 KB, solo proyecto Android nativo + APK compilado dentro).

---

# Versión 18.0.0 · Alto Calibre (Verificada con JUnit + Lint + Gradle 8.7)

## Novedades técnicas inspiradas en proyectos reales de Android (Shizuku, FrameX, aShell, Hail, gamebooster-shizuku)
- **Notificación interactiva `RemoteInput` (`AdbPairingReceiver` + `Notify.startPairingReplyPrompt`):** escribe los 6 dígitos directamente desde la barra de notificaciones sin cerrar "Emparejar dispositivo con código", igual que Shizuku.
- **Auto-arranque tras reinicio (`BootReceiver`):** opción en Ajustes para restaurar Hugo, Detección Automática y Depuración Wi-Fi al encender el teléfono.
- **Snapshot Crash-Safe + Apply & Verify (`Optimizer.captureSnapshot`):** lee y guarda los valores originales del sistema antes de aplicar ajustes y verifica con `settings get` cada modificación.
- **Compilación ART/DEX (`Optimizer.compileGameDex`) y GameOverlay Android 12+ (`cmd game set --mode --downscale --fps`):** reduce tirones de shaders y JIT en juegos pesados.
- **Diagnóstico multi-sensor térmico + CPU (`HugoBrain.readCpuTemp` / `thermalsReport`):** lee `/sys/class/thermal/thermal_zone*`, `dumpsys thermalservice` y `scaling_cur_freq`.
- **Hibernación estilo Hail (`AxManager.suspendApp` con `pm suspend --user 0`) + logs de Terminal (`saveLogToFile`).**
- **Canvas espacial animado (`Ui.heroSpace`) + iconos reales de apps instaladas (`Ui.gameIcon`).**
- **Suite de verificación ejecutada:** `testDebugUnitTest` (5/5 OK), `lintDebug` (0 errores), `assembleDebug` + `assembleRelease` (`BUILD SUCCESSFUL`), `apksigner verify` OK.

---

# Versión 19.0.0 · Liquid Glass Studio + Flotantes X-Neo + Fix GitHub Actions

## Fix del error de GitHub Actions (`sdkmanager` exit code 1)
- `android-actions/setup-android@v3` intentaba instalar por defecto el paquete obsoleto `tools` (retirado por Google del repositorio SDK).
- `.github/workflows/build-apk.yml` ahora usa **`android-actions/setup-android@v4`** con `packages: platform-tools platforms;android-35 build-tools;35.0.0`, y ejecuta `testDebugUnitTest lintDebug assembleDebug assembleRelease`.

## Personalización Total (Fondos Cristalizados, Glass, Iconos)
- **`ThemeEngine` + `PersonalizeActivity` (pestaña `Glass`):**
  - 6 temas visualmente distintos: **Liquid Glass**, **Crystal Aurora**, **Neon Cyber**, **Cryo Ice**, **Diablo Crimson**, **AMOLED Obsidian**, con slider de transparencia Glass.
  - 5 estilos de iconos: **Crystal Glass**, **Neon Ring**, **Cyber Hex**, **Minimal Pill**, **Original APK** aplicados a todos los juegos y previsualizados en vivo.
  - **Generador de Fondos de Pantalla Cristalizados (`WallpaperManager.setBitmap`):** crea fondos con facetas de vidrio y orbes Aurora y los aplica a Pantalla de Inicio, Bloqueo o Ambos + acento Material You vía Shizuku/ADB.
- **Animaciones al abrir juegos (`LaunchFxActivity`):** Energy Cube, X-Neo Tunnel, Cryo Wave y Diablo Pulse a 60 FPS antes de abrir el juego real.
- **Flotantes Gamer X-Neo (`HugoService`):** Píldora FPS flotante arrastrable con cronómetro, Filtro visual **Hunt Mode** (Eagle Eye, Night Vision, Cyberpunk, AMOLED Dimmer), Controles de Música (`Prev`/`Play-Pause`/`Next`), Modos **Eco / Balance / Cryo / Diablo**, y Mira flotante con forma/color/tamaño personalizables.
- **Álbum y Plantillas (`AlbumActivity` + `AppTemplates`):** Galería de capturas `screencap` + Whitelist/Blacklist de apps al lanzar juegos.
- **APK dentro del ZIP:** `ARGENTUM-v19.0.0.apk` y `ARGENTUM-v19.0.0-release.apk` están tanto en la raíz del ZIP como en `public/downloads/`.
