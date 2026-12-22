# ARGENTUM v1.0

Aplicación Android de optimización de juegos y rendimiento con **Shizuku / ADB** (sin root).
Burbuja flotante estilo gamer, resolución dinámica, sensibilidad X/Y del dispositivo,
comandos especiales Free Fire (ANGLE), macros, IA en vivo y terminal ADB.

> **Equipo ModzX** — Creador: **PatoModzX** · Admin: **DacenaModzX** · Contacto: +52 332 609 6546
> Versión 1.0 (fase de desarrollo)

---

## Cómo compilar

### Opción 1 — GitHub Actions (recomendado, sin instalar nada)
1. Sube esta carpeta a tu repositorio (p. ej. `Modernargentum`).
2. Ve a la pestaña **Actions** → **Build APK** → **Run workflow**.
3. Al terminar, descarga el artefacto `argentum-debug-apk` (el APK listo para instalar).

### Opción 2 — AIDE+ (en el teléfono)
1. Copia la carpeta del proyecto al teléfono.
2. Abre el proyecto en AIDE+ y pulsa **Build APK**.
3. Requiere AIDE+ con soporte Gradle/Kotlin (versión reciente).

### Opción 3 — Windows (Android Studio)
1. Abre la carpeta en Android Studio.
2. Espera a que sincronice Gradle.
3. **Build → Build APK(s)**.

> Si Android Studio pide el wrapper: **Tools → SDK Manager** no es necesario;
> el wrapper se genera solo con `gradle wrapper` o usando el Gradle del sistema.

---

## Requisitos
- Android 7.0 (API 24) o superior
- **Shizuku** instalada y autorizada (sin Shizuku la app no puede aplicar comandos)
- Permiso de "Mostrar sobre otras apps" para la burbuja flotante

## Funciones principales
- **Burbuja ARGENTUM**: FPS en vivo, anillo de calor, tamaños, ocultar en borde, mantener = liberar RAM, arrastrar a la X = ocultar
- **Resolución dinámica**: escala 50–100% con `cmd game --downscale` / `wm size`, sin cambiar el tamaño de pantalla
- **Sensibilidad X/Y del dispositivo**: universal para todos los juegos + prueba de toque
- **Especial Free Fire / MAX**: ANGLE + modo rendimiento con un toque (comandos `settings put global angle_*` y `cmd game set --mode performance`)
- **FPS Unlocker** hasta 1000 · **Macros** estilo GG Mouse Pro · **Grabación/captura** desde el panel
- **IA ARGENTUM**: sigue tu partida y ajusta sola (resolución, Hz, calor) sin modificar la APK
- **Terminal ADB** con todos los comandos ejecutados
- Perfiles Battery / Balance / Maximum, Game View, Contador en pantalla, Fluidez, Mira Adaptativa, Copiloto IA

## Estructura
```
app/src/main/java/com/modzx/argentum/
├── MainActivity.kt    → UI completa (Compose): Home, Game, System, Modules, terminal, créditos
├── Core.kt            → ShizukuBridge (ejecuta ADB), Commands (ANGLE, resolución, sensi…), AiEngine
└── BubbleService.kt   → Burbuja flotante con anillo de calor y panel gamer
```

## Reportar errores
Desde la app: **Home → Reportar un error** (equipo ModzX).
