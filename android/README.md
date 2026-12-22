# ARGENTUM · proyecto Android (APK real)

Aplicación **nativa Java** (no WebView ni HTML). minSdk 30 (Android 11+, necesario para depuración inalámbrica), targetSdk 35.

## Compilar en GitHub (recomendado)
1. Sube este repositorio a GitHub.
2. Actions → **Build ARGENTUM APK** → Run workflow (o haz push en `main`).
3. Descarga el artefacto `ARGENTUM-APK` → `app-debug.apk`, instálalo con `adb install -r app-debug.apk`.
4. Para firmware: crea una release y el workflow adjunta el APK.

## Compilar en AIDE PLUS
1. Copia la carpeta `android/` al teléfono. Ejecuta `fetch-shizuku-aars.sh` en un PC y copia los `.aar`/`.jar` a `android/app/libs/` (compilación sin internet).
2. AIDE PLUS → Importar proyecto Gradle → selecciona `android/` → deja que descargue Gradle/AGP si tienes internet → Build / Run.
3. Alternativa sin Gradle: crea un proyecto nuevo y copia `app/src/main/` completo, añade los AAR como librerías y usa el mismo `AndroidManifest.xml`.

## Requisitos en el teléfono
- Shizuku activo (por depuración inalámbrica o root) y permiso concedido a ARGENTUM.
- Permiso de Notificaciones (Android 13+): la app crea el canal `argentum_pairing` con IMPORTANCE_HIGH **antes** de notificar.
- Acceso a estadísticas de uso para la detección automática de juegos (se pide desde Ajustes).

## Funciones nativas reales
Ver `ANDROID.md` en la raíz del repo.
