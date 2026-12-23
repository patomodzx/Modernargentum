# ARGENTUM v2.4
### by PatoModzX · Team ModzX — Todos los derechos reservados

Tuner de rendimiento + panel de juego + **multiplicador táctil ×0.1–×100** + modo automático + mira + «Mi teléfono» + AR-IA con acciones. Android 6.0+.

> Creador: **PatoModzX** → wa.me/523326096546 · Administrador: **DacenaModzX** → wa.me/527443581230
> Free Fire es marca de Garena; Android, de Google. ARGENTUM no está afiliado a ninguna.

## ⬇ APK
La web incluye el APK release (R8, ~3 MB) dentro de la página. También en `apks/`:
`ARGENTUM-v2.4-R8-ofuscada.apk` · `ARGENTUM-v2.4-debug-instalable.apk`

## Novedades 2.4 (rediseño)

- Violeta como identidad: **ARGENT**UM con el acento violeta por defecto (sigues pudiendo elegir Menta, Plata, Azul, Coral y Ámbar).
- Filas tipo consola: cada ajuste con disco de icono circular, pastilla «Activo/Apagado», descripción y «Más info ›» con el comando real que ejecuta.
- Toggles grandes con borde visible al estar apagados, barra «Conectar» redondeada y acabado más redondo en todo.

## En 2.3
- **Multiplicador de sensibilidad táctil ×0.1 a ×100**, X e Y por separado o vinculados, con presets (×1 … ×100) y zona (mitad derecha, izquierda, toda la pantalla o recuadro propio). Funciona en vertical y horizontal.
- **Modo automático:** detecta el juego que abres (permiso «Acceso de uso») y aplica, y al salir revierte, su perfil, multiplicador, saturación y mira.
- **Ajustes propios por juego:** multiplicador, color, perfil del sistema, mira y sensibilidad X/Y.
- **Game Space ampliado:** ping en vivo, táctil, multiplicador, color y sonido a un toque.
- **Pantalla y sonido:** saturación 0–200 %, ecualizador de pasos y disparos, volumen extra, medidor de ping.
- **Herramientas:** Hz de la pantalla táctil, toques fantasma, prueba de fluidez, prueba táctil, ficha técnica, benchmark antes/después.
- Juegos en secciones: Juegos · Táctil · Pantalla · Mira.

## Cómo funciona el multiplicador táctil
`android/native/` contiene un programa en C (`argtouch`) que corre con permisos de shell (lo lanza Shizuku, la depuración inalámbrica o root): abre la pantalla táctil, la **toma en exclusiva**, crea un dispositivo virtual (`/dev/uinput`) y reenvía los toques. Los dedos que empiezan dentro de la zona se reenvían con el movimiento multiplicado; el resto (joystick, botones) pasa sin cambios. Si el movimiento sale de la zona, se levanta y se vuelve a apoyar el dedo virtual en el centro para poder seguir girando.

- **Seguridad:** si el programa muere, el kernel devuelve la pantalla solo. Además se cierra si la app deja de enviar latidos (12 s) o con el botón «Activar».
- **Probado:** el núcleo matemático tiene 16 pruebas automáticas en el PC (`gcc -o test_core test_core.c argtouch_core.c -lm`). La capa que habla con el sistema (`argtouch.c`) compila para arm64 y armv7 pero **no la he podido ejecutar en un teléfono**. Si algún fabricante bloquea `/dev/uinput` al shell, la app lo dirá en el Registro.
- Recompilar: `ANDROID_HOME=… android/native/build-native.sh` (NDK 26).

## Cómo está hecha
Interfaz en HTML (`android/app-ui/`: `index.template.html` + `extra*.css/js`, `python3 build.py` la genera con tipografías incrustadas) dentro de un WebView; motor y overlays nativos en Kotlin (`android/app/src/main/java/com/argentum/tuner/`). Vista previa en navegador con `mock-bridge.js`.

## Honestidad
- **No probado en un teléfono físico.** El Registro (Perfil → Más) muestra cada comando y su resultado.
- Casi todo necesita el motor conectado (Shizuku o depuración inalámbrica) o root.
- «1000 FPS» no existe: un panel de 60 Hz no pasa de 60.
- Un multiplicador de sensibilidad externo puede ir contra las reglas de algunos juegos competitivos. Úsalo bajo tu responsabilidad.
- INTERNET solo para tu ADB local (127.0.0.1) y para medir el ping (1.1.1.1). Sin cuentas ni analítica.

**© 2026 PatoModzX · Team ModzX — Todos los derechos reservados.**
