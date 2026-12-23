# ARGENTUM 21 · proyecto Android

App nativa en Java. Android 11 o superior. Sin WebView, sin HTML y sin binarios sueltos.

## GitHub
1. Sube a tu repositorio las carpetas `android/` y `.github/` (sustituyen a las que tienes).
2. Pestaña **Actions** → **Build ARGENTUM APK** → **Run workflow**.
3. Al terminar, descarga **ARGENTUM-APK**.

## Windows
- **Android Studio:** *Open* → elige la carpeta `android` → *Build APK*.
- **Sin abrirlo:** doble clic en `compilar.bat`. Necesita Android Studio instalado, o JDK 17 y el SDK 35.

## AIDE Plus
1. Copia `android/` al teléfono e impórtalo como proyecto Gradle.
2. Sin internet: ejecuta antes `fetch-shizuku-aars.sh` en un PC y, en `app/build.gradle`, borra las tres líneas `implementation '...'` para no duplicar librerías.

## En el teléfono
1. Instala **Shizuku** e inícialo con la depuración inalámbrica (o usa root).
2. Abre ARGENTUM, toca **ACTIVAR** y acepta el permiso de Shizuku. Los demás permisos se dan solos.
3. Abre tu juego.

## Firma
`firma/debug.keystore.txt` es una clave de pruebas pública: sirve para que cada compilación actualice a la anterior.
Si publicas la app en una tienda, crea una clave propia y privada.

## Pruebas
- `gradle testDebugUnitTest`
- Motor táctil (Linux, root): `native/test_e2e.py`
