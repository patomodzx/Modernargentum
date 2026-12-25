# ARGENTUM 1.4 · PatoModzX / Team ModzX

Versión de prueba de la familia Kotlin de `ARGENTUM_1.1.apk` del proyecto [Modernargentum](https://github.com/patomodzx/Modernargentum). La portada conserva los tres videos originales. Las mejoras de `seguir más` están integradas en las secciones existentes y el panel de borde. Informe de cambios y límites: [ANALISIS.md](ANALISIS.md).

## Descargar e instalar sin compilar

En la web, pulsa la flecha de descarga de arriba. Hay tres opciones:

- **ARGENTUM-1.4.apk**: instalador de prueba ya compilado y firmado. Es lo único que se necesita para usar la aplicación en Android.
- **ARGENTUM-1.4-GitHub.zip**: actualización aislada para el repositorio antiguo y su workflow **App completa**. No es el instalador.
- **ARGENTUM-1.4-fuentes.zip**: proyecto completo y editable de Android y de la web, sin `.env` ni claves de firma.

La APK se llama ARGENTUM 1.4, paquete `com.argentum.tuner.lab` (1010), Android 6+ con WebView actualizado, ARM de 32 y 64 bits. No sustituye a `com.argentum.tuner` 1.1 ni lee sus preferencias. Una Lab anterior puede tener una firma distinta. Exporta perfiles antes de reemplazar una Lab. No actives dos motores a la vez. Los perfiles y el chat local se pueden probar sin privilegios.

## Tu GitHub → Actions → App completa

Para conservar la estructura de Modernargentum y compilar en la misma pestaña:

1. Extrae **solo el ZIP exterior** `ARGENTUM-1.4-GitHub.zip`. Haz una rama o copia de seguridad de tu workflow previo.
2. Sube **`argentum-android.zip` sin descomprimir** a la **raíz** de Modernargentum. Este archivo contiene el módulo Android Kotlin, los tests, Gradle, las fuentes C y el editor local ya empaquetado. No se mezcla con tu otra carpeta `android/` de Java ni con los Kotlin sueltos de la raíz.
3. En GitHub, abre `.github/workflows/app.yml`, pulsa editar y sustituye su contenido por el `app.yml` del paquete. La carpeta `.github` puede estar oculta en tu explorador de archivos. No basta con subir el ZIP exterior. Este entorno no ha hecho push a tu repositorio.
4. Confirma los cambios. En **Actions → App completa → Run workflow**, selecciona la rama con los dos archivos. El workflow debe existir en la rama predeterminada para que GitHub muestre la ejecución manual. Deja desmarcada la firma de publicación para una prueba.
5. Descarga el artefacto **`argentum-apk`** y extrae `ARGENTUM-1.4.apk`. El flujo verifica firma, alineación, tests de C y Android Lint. No requiere tu clave de Hugo para compilar.

Si usas el proyecto de fuentes completo, extrae su contenido en la raíz de una rama limpia con `.github/workflows/app.yml` incluido. **No dejes `argentum-android.zip` en la raíz** en esta modalidad: tiene prioridad. En la rama de fuentes, el flujo usa Node, compila TSX/CSS y prepara los recursos de Android antes de Gradle. Los cambios nuevos a archivos Kotlin/HTML sueltos de una versión antigua no se mezclan automáticamente con la 1.4.

### Firma opcional de publicación

La opción de publicación usa la variante `release` y el identificador original `com.argentum.tuner`. Solo el propietario debe usarla, en una rama de confianza y con sus propios secretos de GitHub: `ARGENTUM_KEYSTORE_BASE64`, `ARGENTUM_KEY_ALIAS`, `ARGENTUM_STORE_PASSWORD`, `ARGENTUM_KEY_PASSWORD`. No incluye ni utiliza las claves públicas de depuración del antiguo repositorio. Si una app instalada tiene otro certificado, Android no acepta una actualización encima. La firma de pruebas generada por un runner nuevo no tiene por qué ser la del anterior. No publiques una clave privada en GitHub ni por chat.

## Rendimiento real y uso seguro

- En Android: **Conectar el motor** → Shizuku autorizado o ADB inalámbrico local. Revisa el enlace en **Sistema → Consola segura → estado**. Si se cerró una conexión ADB ya emparejada, usa «Probar y reconectar ADB». El emparejamiento inicial y la autorización de Shizuku se realizan en la app, nunca enviando códigos al chat.
- **Juegos → Añadir** admite cualquier aplicación instalada con lanzador. Mantén pulsado un juego y entra en **Rendimiento, gráficos y FPS**. También puedes entrar desde **Sistema → Rendimiento** y escoger el paquete. Perfil general es solo una plantilla. En la web usa **Mis juegos → Añadir juego**, catálogo o paquete personalizado. No hay portadas ni un juego obligatorio.
- Empieza por **Rendimiento** para mantener nitidez y pedir Game Mode y refresco alto. **Máx. FPS** prioriza fluidez y pide una escala del 60 %, no calidad ultra; admite otros porcentajes. **Ahorro** solicita un límite de 30 FPS. **Equilibrado** deja los gráficos y la frecuencia en su estado previo. Los modos no son resultados garantizados. Un ajuste externo de límite no desbloquea un límite interno del juego.
- Selecciona **Revisar perfil**. La vista previa no cambia nada. En la APK, si es un juego instalado, usa **Aplicar al jugar** y concede **Acceso de uso** para poder detectar inicio y salida. Autoriza «Mostrar sobre otras apps» si quieres el panel y «No molestar» si vas a silenciar interrupciones. Guardar, vincular y aplicar son estados distintos. La configuración táctil tiene su propia autorización independiente.
- Para que se lea la escala antes de crear la superficie de juego, cierra la partida y vuelve a abrir el juego desde ARGENTUM. Esto requiere que Android exponga los modos y configuración para poder restaurarlos; es más habitual en Android 14+. La preparación previa solo se hace con orientación «Cualquiera» y al abrir el juego desde la app. Si el juego no se detecta, se intenta deshacer tras 20 s. El modo personalizado de Android se usa para una escala o tope explícitos. Los cambios de pantalla y ahorro son preferencias del sistema temporales y afectan al dispositivo durante la sesión.
- El selector experimental **GLES** aparece en Android 15+ cuando se detecta una única implementación ANGLE del sistema. No se descarga ni se sustituye ningún controlador. No se modifica Vulkan ni se tocan texturas, memoria del juego o sus binarios. El selector es local y no viene en los plugins. Cierra el juego antes de volver a abrirlo desde ARGENTUM; la preferencia no garantiza que el fabricante la respete.
- Se conservan los **14 ajustes de Sistema**. El modo de frecuencia fija se reserva a pruebas; Android no lo define como máximo rendimiento. Un ajuste global manual no es lo mismo que el perfil por sesión. Si una restauración falla, reconecta el motor y elige **Restaurar sesión**. En la consola, `plan` revisa compatibilidad y `registro` muestra lo verificado, omitido o pendiente. Se guardan las líneas de base antes de aplicar. No hay una transacción indivisible entre todos los servicios del sistema.
- En el propio juego activa el máximo de FPS que permita el título. Compara la misma escena y revisa temperatura y tirones. En caso de calor deja descansar el equipo; no desactives las protecciones térmicas. Ni esta aplicación ni una pantalla de más Hz garantizan 100 FPS.

**Segundo plano opcional.** En Android 9+ y con un juego instalado seleccionado, Rendimiento → Energía y temperatura → Otros juegos en segundo plano permite elegir hasta tres títulos reconocidos. Con el modo ligero y un perfil vinculado, solo una app elegida que esté en la categoría Activa (10) se solicita temporalmente como Uso regular (20). Se comprueba por lectura y se intenta restaurar al salir si el sistema mantiene el valor solicitado. Está desactivado si no eliges nada. Se respetan Apps protegidas y las exclusiones de servicios esenciales. No se incluyen estas selecciones en un ZIP. Puede retrasar tareas de esos juegos; Android puede rechazar o ignorar el cambio. No lo uses con apps que necesites en segundo plano.

## Panel pegado al borde · TURBO CORE

Activa **Juegos → Game Space** y usa **Ajustar borde**. La pestaña está a 0 px del extremo y solo se desplaza verticalmente. Desliza hacia dentro para abrir. Usa las flechas para moverla al extremo opuesto. Para cerrarla, pulsa la X o desliza la cabecera hacia el borde. «Solo gesto» reduce aperturas involuntarias. Fuera del tirador no hay una ventana táctil transparente de pantalla completa. El mando no es una burbuja.

- **Atajos**: mira, keymap, guía 12 s, contador, motor táctil, ajuste X/Y, enfoque, captura, color, sonido, temporizador, calibración, brillo y volumen. El perfil táctil vinculado se edita en el mismo panel. Con el panel abierto se pausa la ganancia para que los controles no se aceleren.
- **Rendimiento**: cuatro modos, optimización según batería y temperatura, refresco, escala, perfiles, plugins, memoria, enfriamiento, bloqueo del borde y restauración. Para ajustes temporales se necesita una partida detectada en modo automático. Si solo se está editando un perfil los valores no se presentan como ya aplicados.
- **Diagnóstico**: FPS por superficie del juego activo, mediana, mínimos, gráfico de cuadros lentos, estado del motor, reconexión de ADB si ya está emparejado y prueba de red. Un guion indica que no hay suficientes datos o falta permiso. Hz es la frecuencia del panel, no son FPS.

### Prueba A/B y tarjetas

En un dispositivo que permita leer la superficie, abre el panel con el juego activo. Deja que aparezca la lectura y toca **Diagnóstico → Comparar 10 s + 10 s**. Juega una misma escena diez segundos por fase; se prueba Rendimiento (o Equilibrado si ya estabas en Rendimiento) y se intenta volver al perfil anterior. La comparación se interrumpe si faltan datos, cambia el juego, se agota el tiempo o entra protección térmica. En el editor, **FPS y red → Banco de pruebas** muestra hasta 32 mediciones de este dispositivo, con filtros de modelo, RAM y Hz. «Tarjeta PNG» incluye la fuente de la medida, la gráfica y un QR de datos de configuración. El texto del código se puede pegar en **Perfiles → Importar perfil**. También hay exportación JSON legible por juego.

En la web, el ensayo mide solo la interfaz del navegador. «Comparar» toma dos fases de 5 s con movimiento normal y reducido. «Medir» toma una fase de 10 s. No se presenta como FPS del juego. Un 1 % low requiere al menos 100 intervalos y un 0,1 % low, 1.000. La prueba de red mide siete intentos TCP a 1.1.1.1:443 en Android, o HTTP al servidor propio en web; los fallos no equivalen a pérdida de paquetes del juego.

## Sistema → Plugins

Instala una plantilla del catálogo o elige JSON o ZIP. Se muestra la ficha, el autor declarado y todos los efectos antes de aceptar. La instalación deja el módulo **apagado**. Al activarlo, sus ajustes se combinan con el perfil del juego. Cuando dos cambian una opción, prevalece el último activo en el orden de instalación. Para deshacerlo, apágalo o elimínalo. No hay un servicio separado por plugin. Los JSON importados de perfiles completos llegan con sus plugins desactivados.

- Formato `argentum.plugin/1`: id, nombre, autor, versión, descripción y mapa de ajustes. Puedes exportar un ejemplo desde el catálogo. Se admite un ZIP comprimido o sin comprimir con `argentum.json` o `manifest.json` en la raíz y `module.prop` opcional como metadatos coherentes. Límite: 64 KB por archivo, 8 KB por entrada, ocho módulos por juego.
- El gestor se inspira en la organización de módulos, no es un intérprete de scripts de AxManager. No acepta APK, ejecutables, scripts, comandos arbitrarios, WebUI, rutas, archivos adicionales ni claves de sistema libres. Los ajustes están validados en el editor y en Kotlin. Los módulos no pueden obtener permisos. La consola solo admite acciones de diagnóstico predefinidas.

## Táctil y personalización

**Juegos → Táctil** mantiene las curvas, anclaje, gestos y ajustes X/Y. Prueba los cuatro agarres: 2 dedos, 3–4 dedos, arrastre largo y giroscopio (este último no activa sensores). En Probar ajustes compara la trayectoria original y la ajustada, con eje libre o X/Y aislado. En Calibración puedes abrir el mapa de contacto, medir continuidad y detectar contactos durante una prueba sin tocar. El mapa ampliado de pulso representa un cuadro por píxel de desviación y agrupa los extremos. El rechazo de palma de la prueba es una heurística local por tamaño, no una modificación del digitalizador. 240–720 Hz son referencias para el suavizado, no una tasa física impuesta. El multiplicador requiere hardware compatible y permisos; se limita a 0.50–8×, actúa en horizontal y no modifica el juego. No fuerces acceso si el dispositivo lo rechaza. Respeta las reglas de cada juego.

Los 3 videos originales se conservan. Se puede elegir un fondo por sección. El keymap ofrece plantillas y marcadores, imagen temporal, teclas y prueba dentro del editor. La guía es visual y no inyecta pulsaciones. Guarda tus perfiles en JSON antes de limpiar almacenamiento. La APK usa SharedPreferences; la web usa una sesión privada de navegador con PostgreSQL y borradores locales. No hay sincronización silenciosa.

## Hugo y Hugo2.0X

Ambos modos comparten chat. Hugo local orienta sobre rendimiento, temperatura, problemas de ADB, red, plugins y controles sin conexión. El modo conectado se ofrece si el servicio está disponible; antes de enviar puedes elegir el modo local. La conversación local y los diagnósticos locales adicionales no se envían a la nube. El servidor conectado recibe solo las últimas nueve intervenciones en línea y datos básicos del perfil. No se guardan conversaciones en PostgreSQL. La respuesta del modelo nunca se convierte en un comando.

El servidor de desarrollo es privado. Para habilitar Hugo2.0X en teléfonos independientes, el propietario publica la web Next con HTTPS, PostgreSQL, `DATABASE_URL` y una clave renovada `GEMINI_API_KEY` solo en los secretos del servidor. No introduzcas la clave en los ZIP, en GitHub ni en la APK. `GEMINI_MODEL` es opcional. El valor de reserva es `gemini-3.1-flash-lite`; `HUGO_DAILY_LIMIT` es un límite propio agregado, 200 por defecto. Las cuotas y los costes dependen del proyecto de API. Comprueba `/api/hugo` sin iniciar sesión. La APK puede descubrir la URL pública por `argentum-hugo.json` en la raíz de la rama principal de `patomodzx/Modernargentum` (solo `origin` HTTPS, sin ruta), o mediante la variable de compilación `HUGO_PUBLIC_ORIGIN`. No se pide nada a los usuarios. Hasta publicar el servidor, Hugo local funciona por sí solo.

## Desarrollo y validación

- Web: Node 22.18+ y PostgreSQL. `npm ci`, variables privadas del servidor, `npx drizzle-kit push`, `npm run dev`. Producción: `npx next typegen`, `npm exec tsc -- --noEmit`, `npm run build`, `npm start`. `/api/health` verifica la conexión con PostgreSQL.
- Android: JDK 17, SDK 34, build-tools 34.0.0, NDK 26.3.11579264 y gcc. Desde la raíz usa `bash scripts/android-lab.sh` con `ANDROID_HOME` y `ANDROID_NDK_HOME`. Ejecuta pruebas JS, empaqueta el editor, verifica C, construye las bibliotecas ARM, ejecuta pruebas Android y Lint, compila y verifica el instalador. Las fuentes del editor son los archivos de `src/studio`, no el JS generado.
- `python3 scripts/package-source.py` genera los ZIP y `python3 scripts/audit-downloads.py` revisa las tres entregas. No se incluyen a sí mismas ni contienen credenciales. Para las pruebas de navegador usa Python Playwright y Chromium (`tests/web-smoke.py`, `tests/gaming-smoke.py`, `tests/apk-smoke.py`). La prueba opcional `tests/verify-update.py` usa PyYAML para ejecutar en un directorio limpio los pasos de compilación del workflow del paquete de actualización generado. No ejecuta GitHub ni usa claves privadas.

ARGENTUM por PatoModzX · Team ModzX. Recursos de la interfaz original, Inter, Unbounded y Lucide. Las marcas de Android, Shizuku y juegos corresponden a sus titulares. No hay afiliación a los editores ni promesa de mejoras en hardware concreto.
