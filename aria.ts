// ─────────────────────────────────────────────────────────────
//  AR-IA · Asistente experto LOCAL de ARGENTUM
//  100% offline · cero llamadas de red · conocimiento curado
//  by PatoModzX · Team ModzX
// ─────────────────────────────────────────────────────────────
import { FIRE_DEVICES, computeSens, SENS_LABELS, type SensProfile } from "../data/pro";

const norm = (s: string) =>
  s.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");

interface Intent { test: RegExp; reply: (q: string) => string }

// ── Telefonía general + otros juegos (amplia el alcance de AR-IA) ──
const GENERAL_INTENTS: Intent[] = [
  { test: /bater|descarga|duracion|ahorra|ahorra bateria/i,
    reply: () => "AHORRO DE BATERÍA REAL:\n1. Brillo al 50-60% — el panel es el mayor culpable.\n2. wifi_scan_always_enabled=0 (el perfil lo pone).\n3. Cierra apps de red (WhatsApp/Facebook drenan).\n4. Ahorro de energía SÍ en reposo; NO en partida (recorta CPU).\n5. ¿La batería se hincha o supera 45 °C? Servicio técnico: no la fuerces.\n\nCon ARGENTUM: perfil Ahorro silencia radios y animaciones." },
  { test: /whatsapp|mensaj/i,
    reply: () => "¿WHATSAPP PESA?\nAjustes → Apps → WhatsApp → Almacenamiento → BORRAR CACHÉ (nunca «Borrar datos» sin backup).\nLos videos reenviados son el 80% del peso: WhatsApp → Almacenamiento → Administrar almacenamiento → ordena por tamaño y borra de una vez." },
  { test: /whatsapp|cerrando|crash|se cierra|detenido|forz/i,
    reply: () => "APPS QUE SE CIERRAN SOLAS:\n1. Borra su caché (Ajustes → Apps → app → Almacenamiento → Borrar caché).\n2. Libera RAM: mata procesos (ARGENTUM → MATAR PROCESOS).\n3. Actualiza la app y reinicia el teléfono — de verdad funciona.\n4. Si empezó tras actualizar el sistema: borra caché del Sistema WebView." },
  { test: /almacen|espacio|llena|se llena|llena el/i,
    reply: () => "ALMACENAMIENTO LLENO:\n1. Ajustes → Almacenamiento → REVISAR: fotos duplicadas + memes de grupos.\n2. WhatsApp suele ser el 80% (ver respuesta de WhatsApp).\n3. «Liberar caché» en ARGENTUM (pm trim-caches) recorta TODAS las apps de golpe.\n4. Borra videos 4K viejos, descargas y APKs ya instalados.\n5. SD: mueve fotos/videos, NO apps." },
  { test: /calienta|temperatura|caliente|sobrecalienta/i,
    reply: () => "CALOR = ENEMIGO #1:\n· Funda fuera mientras juegas.\n· Brillo al 50-60%.\n· Jugar cargando = doble calor. Evítalo.\n· Thermal Guard de ARGENTUM avisa a 38 °C; a 42+ el SoC se protege y pierdes FPS.\n· ¿Se calienta en reposo? Ajustes → Batería → uso por app: algo está despierto robando CPU." },
  { test: /bluetooth|parear|emparejar/i,
    reply: () => "BLUETOOTH:\n· ¿Se desconecta solo? Batería del accesorio baja o interferencia 2.4 GHz (WiFi + microondas).\n· Borra el emparejamiento y vuelve a emparejar: arregla el 90% de los fantasmas.\n· Audio entrecortado: sube el códec a AAC/aptX si tu audífono lo soporta." },
  { test: /camara|foto|tomar/i,
    reply: () => "CÁMARA:\n· Borrosas en movimiento: toca para enfocar y baja 1 punto la exposición (desliza el sol).\n· De noche usa modo Noche, no el flash.\n· Video estable: 1080p60 + estabilización; 4K sin gimbal tiembla igual y pesa el doble." },
  { test: /actualiza.*android|android.*actualiza|update.*sistema/i,
    reply: () => "ACTUALIZAR ANDROID:\n· Siempre con >50% batería y WiFi — un corte a la mitad puede brickear.\n· Backup de fotos/contactos antes.\n· Tras actualizar: si las apps fallan, borra caché del WebView + reinicia.\n· ¿Tu modelo ya no recibe updates? ROMs comunitarias SOLO si sabes: riesgo real de perder IMEI/cámara." },
  { test: /privacid|permisos|rastre/i,
    reply: () => "PERMISOS SIN MIEDO:\n· Ajustes → Privacidad → Gestor de permisos → revoca lo que no necesitan (micrófono y ubicación, sobre todo).\n· Desactiva «Etiquetado de ubicación» en la cámara.\n· Google → Anuncios → inhabilitar personalización.\n· ARGENTUM mismo pide CERO permisos de red." },
  { test: /codm|call of duty/i,
    reply: () => "CODM:\n· Multijugador: 90 FPS si el panel lo da; si no, 60 estables > 90 inestables.\n· BR competitivo: calidad Baja + FPS Alto.\n· Sensibilidad: empieza en 6/10 y sube 1 punto por semana hasta que tu mira responda.\n· PROFILE Rendimiento + 720p de ARGENTUM = la combinación favorita de los tryhards." },
  { test: /pubg/i,
    reply: () => "PUBG MOBILE:\n· Suave + Extremo FPS es el punto competitivo; Ultra es marketing con lag.\n· Si el juego se cierra solo: thermal/RAM → perfil Equilibrado + 720p + cierra apps.\n· Anti-aliasing OFF en gama baja/media." },
  { test: /mobile legends|mlbb|wild rift|moba/i,
    reply: () => "MOBA (MLBB / Wild Rift):\n· Prioriza FPS y latencia, no gráficos: HFR mode ON.\n· Game Space → KILL antes de clasificatoria.\n· Nunca juegues con batería <20%: el ahorro recorta la CPU justo donde importa." },
  { test: /wifi.*lag|ping alto|latencia|laguea.*wifi/i,
    reply: () => "PING ALTO PERO LA RED ESTÁ BIEN:\n· Suele ser thermal o RAM, no red. Plan anti-lag primero (ver «mi celular se laguea»).\n· Ping 300+: 2.4 GHz saturado → cambia a 5 GHz o datos.\n· Router lejos o paredes de concreto: el ping está condenado, muévete." },
  { test: /gracias/i,
    reply: () => "¡Con gusto! Si ARGENTUM te mejoró el juego, comparte el APK original con tus cuates — sin re-empaquetar, ¿va?" },
  { test: /como estas|que tal/i,
    reply: () => "En línea y sin gastar ciclos de más, como todo buen programa. ¿Qué hacemos: Free Fire, batería o almacenamiento?" },
];

const fmtSens = (deviceName: string, style: Parameters<typeof computeSens>[1] = "equilibrado") => {
  const d = FIRE_DEVICES.find((x) => norm(x.name).includes(norm(deviceName)));
  if (!d) return null;
  const s = computeSens(d, style);
  const rows = SENS_LABELS.map(({ key, label }) => `${label.padEnd(22, ".")} ${s[key as keyof SensProfile]}`).join("\n");
  return `Sensibilidad para ${d.name} (${d.chip}) · perfil ${style} (0-200):\n\n${rows}\n\nSe configura en Ajustes → Sensibilidad, dentro del juego. Afina en el modo Entrenamiento.`;
};

const INTENTS: Intent[] = [ ...GENERAL_INTENTS,
  // ── Identidad ─────────────────────────────────────────────
  { test: /quien eres|que eres|eres una ia|eres chatgpt|asistente/i,
    reply: () => "Soy AR-IA 1.0, el asistente experto local de ARGENTUM: conocimiento curado de ARGENTUM (la app) y de Free Fire (sensibilidades, controles, rendimiento). No soy un modelo externo ni mando nada a la nube: todo corre en tu dispositivo. Me crearon PatoModzX y Team ModzX." },
  { test: /creador|quien te (hizo|creo)|patomod|team modz|contacto|admin|soporte|ayuda real|hablar con/i,
    reply: () => "Puedes hablar directamente con el equipo:\n\n· Creador — PatoModzX\n  WhatsApp: +52 1 (33) 2609-6546\n  https://wa.me/523326096546\n\n· Administrador — DacenaModzX\n  WhatsApp: +52 (744) 358-1230\n  https://wa.me/527443581230\n\nPara bugs, sensibilidades raras o pedir tu dispositivo, escríbeles." },
  { test: /actualiza|update|nueva version|version de arg/i,
    reply: () => "Las actualizaciones llegan desde el repositorio del proyecto o por el canal oficial del creador (WhatsApp +52 1 33 2609 6546). Antes de actualizar, guarda tu config; los perfiles de ARGENTUM sobreviven a la actualización porque se guardan en SharedPreferences." },

  // ── Sensibilidad general ──────────────────────────────────
  { test: /sensibilidad|sens para|configuracion de mira|miras|punto rojo/i,
    reply: (q) => {
      const nq = norm(q);
      const found =
        FIRE_DEVICES.find((d) => nq.includes(norm(d.name))) ??
        FIRE_DEVICES.find((d) => d.name.split(" ").length > 1 && nq.includes(norm(d.name.split(" ").slice(0, 2).join(" ")))) ??
        null;
      const style: "agresivo" | "preciso" | "francotirador" | "equilibrado" =
        /agres|rush/.test(nq) ? "agresivo" : /franco|awm|sniper/.test(nq) ? "francotirador" : /precis/.test(nq) ? "preciso" : "equilibrado";
      if (found) return fmtSens(found.name, style) ?? "No pude ubicar ese modelo.";
      return [
        "Puedo darte las sensibilidades 0-200 de tu dispositivo. Escribe tu modelo, por ejemplo:",
        "· «sens para Redmi Note 12»",
        "· «sensibilidad para Xperia Z5»",
        "· «sens Pixel 7a agresiva»",
        "",
        "Si no está en la base (14 dispositivos, tier S→D), usa el Laboratorio del Lab Free Fire: calcula un perfil según tu chip y panel.",
      ].join("\n");
    } },
  { test: /boton de disparo|disparador|fire button|tamano del boton/i,
    reply: () => "Botón de disparo (sugerido 0-200, recomendado 30-50 según dispositivo):\n\n· Gama baja (2 GB, 60 Hz): 44-46 — más grande, más fácil tocar durante giros.\n· Gama media (4-6 GB, 60-90 Hz): 36-40.\n· Gama alta (8 GB+, 90-144 Hz): 30-34 — el panel responde rápido, no necesitas un botón enorme.\n\nActiva «tamaño fijo del botón», no el adaptativo. El dedo pulgar dominante: colócalo ligeramente arriba del borde derecho de la zona de pulgar." },
  { test: /gyro|giroscopio/i,
    reply: () => "Gyroscopio en Free Fire:\n\n· Si tu dispositivo tiene giro (casi todo gama media-alta), actívalo SOLO para punto rojo/4x: te permite correcciones finas sin arrastrar.\n· Empieza en sensibilidad baja-media; subirlo demasiado = temblores sin control.\n· Sin giro: compensa con «Restablecer vista» ON y mejoras en arrastre puro (sube General 5-10 puntos).\n\nEl laboratorio de ARGENTUM marca ✓ si tu dispositivo reporta giroscopio." },
  { test: /mira 4x|francotirador|awm|sniper|largo alcance/i,
    reply: () => "Configuración de largo alcance:\n\n· AWM: baja General para que el primer arrastre no se pase. Tier alto: 76-84 · tier bajo: 60-68.\n· Mira 4x para boinas y rectas: tier medio 116-128, tier alto 128-140.\n· REGLA DE ORO: dispara primero con el botón derecho, corrige con arrastre, no al revés.\n\nPrueba en entrenamiento: muñecos a 100 m, 3 tiros, del más grande al más chico." },

  // ── Controles ─────────────────────────────────────────────
  { test: /tres dedos|4 dedos|controles|hud|layout|disposicion/i,
    reply: () => "Controles recomendados por nivel:\n\n· 2 dedos: clásico, viable en 60 Hz. Botón disparo 36-44.\n· 3 dedos (pulgar izq + 2 pulgaras der): el estándar competitivo. Pulgar derecho a disparo, derecho índice a salto/agacharse.\n· 4 dedos (claw): máximo control en 90-144 Hz. Requiere HUD personalizado: DISPARO DERECHO siempre alcanzable sin dejar el stick de movimiento.\n\nEn todos: desactiva el botón de disparo a la izquierda, centra Gloo Wall abajo-centro, y agranda saltar + agacharse." },
  { test: /gloo|muro|granadas/i,
    reply: () => "Gloo Wall:\n\n· Colócalo con el botón derecho SIEMPRE — tu pulgar izquierdo nunca suelta el joystick.\n· Practica el «360 wall»: gira con el stick, no arrastrando; arrastra solo para apuntar al romper.\n· Si el juego no te responde el giro, baja la resolución global (720p en ARGENTUM → Modo Juego): menos píxeles = menos frames perdidos en giros rápidos." },

  // ── Rendimiento ───────────────────────────────────────────
  { test: /lag|laguea|tirones|frame drop|stutter|rendimiento|fps bajos/i,
    reply: () => "Plan anti-lag de ARGENTUM (en orden):\n\n1. Perfil Extremo antes de jugar (mata animaciones: 0.0 + CPU fija + refresco máximo).\n2. Modo Juego → botón «Matar procesos».\n3. Free Fire en ajustes Ultra/Max + 60 FPS (o 90/120 si tu panel lo permite — no se garantiza).\n4. Resolución global 720p (wm size) mientras juegas — el truco #1 para celulares viejos.\n5. WiFi 5 GHz o datos con buena señal; desactiva VPN.\n6. Cierra apps en segundo plano de forma manual si tu fabricante mata procesos agresivamente (Hola Samsung, hola Xiaomi).\n\nSi persiste: temperatura > 42°C = thermal throttling. Quita la funda, baja brillo." },
  { test: /resolucion|720p|wm size|bajar pixeles|hd/i,
    reply: () => "Bajar la resolución global (Reversible):\n\n· 720×1600: la opción #1 para FPS en gama baja — menos píxeles que pintar.\n· 900×2000: punto medio para gama media.\n· «wm size reset» o botón Reset en Modo Juego lo deja como estaba.\n\nIMPORTANTE: es global al panel, no por app. Mientras esté activo, TODO el sistema se ve más tosco (y más rápido). Al salir del juego, pulsa Reset.\n\nEn la app real esto corre vía root o shell ADB; en la demo web lo ves simulado." },
  { test: /shizuku|wireless|depuracion inalambrica|adb|sin root|no tengo root/i,
    reply: () => "Sin root, opciones reales:\n\n1. ADB por cable (PC): adb shell settings put global window_animation_scale 0.0 — permanente tras reinicio.\n2. ADB inalámbrico (Android 11+): Ajustes → Sistema → Opciones de desarrollador → Depuración inalámbrica → Emparejar con código. Luego: adb pair IP:PUERTO, adb connect IP:PUERTO.\n3. Shizuku: app puente gratuita; ARGENTUM la detecta y ejecuta comandos con permiso de shell sin root. https://shizuku.rikka.app\n\nMAX rendimiento sin root ≈ 80% del modo root. Suficiente para jugar suelto." },
  { test: /bateria|se calienta|temperatura|thermal|consumo/i,
    reply: () => "Calor y batería:\n\n· El perfil Extremo a tope sube temperatura ~8-12°C. Para sesiones largas usa Rendimiento, no Extremo.\n· Desactiva wifi_scan_always_enabled (ya lo hace el perfil) — radios quietas.\n· Brillantez al 50-60%: el panel es el mayor consumidor en juegos.\n· Funda fuera. Si pasa de 43°C, el SoC se protege solo y PIERDES más FPS que los que ganaste." },

  // ── Free Fire concreto ────────────────────────────────────
  { test: /free fire max|ff max|max o\b/i,
    reply: () => "Free Fire vs Free Fire MAX:\n\n· Mismo juego, mismo matchmaking, misma config. MAX = texturas 2K y efectos.\n· En gama baja: juega «Free Fire» normal, NO MAX — la RAM respira y los FPS suben.\n· En gama alta: MAX con filtros HD desactivados (los filtros cuestan más que el juego en sí).\n· Tu cuenta y configs son las mismas en ambas; no pierdes nada cambiando de cliente." },
  { test: /matchmaking|rango|diamante|heroico|subir rango/i,
    reply: () => "Notas rápidas de competitivo (esto no es un trainer, es lectura de juego):\n\n· Posición primero, kills después: el Zone supera al ego en Heroico.\n· Los boinas (headshots) deciden el 70% de los duelos parejos en FF; por eso la 4x precisa.\n· Escucha: auriculares con estéreo > altavoz. Los pasos delatan posiciones a través de la Hierba.\n· Comunique con ping, no con voz, si juegas solo." },
  { test: /arma|mp40|scar|vss|m82|m1887|escopeta/i,
    reply: () => "Meta de armas (filosofía):\n\n· CQB: MP40 y MP5 — combinadas con el perfil Rush Agresivo de ARGENTUM.\n· Mid-range: SCAR y UMP con mira 2x-4x.\n· Largo alcance: AWM (8 balas, cada tiro cuenta) o Kar98K.\n· Escopeta M1887: dominio total a menos de 5 m en casas.\n\nARGENTUM no modifica daño ni spread: solo hace que TU mando responda más rápido. La puntería la pones tú." },

  // ── ARGENTUM features ─────────────────────────────────────
  { test: /juego|game space|flotante|overlay/i,
    reply: () => "Game Space de ARGENTUM:\n\n· Flotante independiente del FPS counter.\n· Dentro: cambiar perfil (Equilibrado/Rendimiento/Extremo), matar procesos, refresco fijo y estado térmico.\n· Toque = abrir el juego; MANTENER PULSADO = configurar (resolución global, FPS objetivo estimado, perfil antes de abrir).\n· El FPS flotante es un segundo overlay aparte: solo muestra FPS reales del panel vía Choreographer.\n\nEn esta web los ves como simulador interactivo; en el APK son ventanas reales sobre cualquier juego." },
  { test: /error|bug|no funciona|falla|crash/i,
    reply: () => "Diagnóstico rápido:\n\n1. ¿Abriste desde ARGENTUM con perfil Extremo y se cerró? Vuelve a Equilibrado: algunos paneles con firmware viejo se desorientan con animaciones en 0.0.\n2. Registra el comando que falló (está en el REGISTRO del sistema) y envía captura + modelo al creador.\n3. Creador: wa.me/523326096546 · Admin DacenaModzX: wa.me/527443581230.\n\nEso SÍ ayuda: cada reporte mejora el motor de ajustes para todos." },
  { test: /wifi|datos|ping|latencia|net lag/i,
    reply: () => "Si el juego se CONGELA unos frames pero tu ping está bien: es thermal, no red.\n\nSi el ping salta a 300+:\n· Desactiva ahorro de datos del operador.\n· WiFi 5 GHz > 2.4 GHz por mucho.\n· Cierra Discord/Spotify/streams — roban ancho de banda y CPU.\n· El modo Avión NO ayuda online (obviamente)." },
  { test: /licenc|copyright|patomod|gratis|cuesta/i,
    reply: () => "ARGENTUM es propiedad de PatoModzX · Team ModzX — todos los derechos reservados. La distribución del APK original (sin modificar) es gratuita.\n\nEstá prohibido: re-empaquetar, cambiar nombres, re-firmar o vender «versiones mejoradas». Pide siempre el APK original al creador directamente." },
];

const FALLBACK = [
  "Eso no lo domino al 100%. Puedo ayudarte con:",
  "· «sens para Redmi Note 12» · «mi Xperia Z5 se laguea»",
  "· «WhatsApp pesa» · «batería corta» · «apps se cierran solas»",
  "· «Free Fire vs MAX» · «CODM» · «cómo activo adb inalámbrico»",
  "O escríbele al creador: wa.me/523326096546",
].join("\n");

export function askAria(question: string): string {
  const q = norm(question.trim());
  if (!q) return "Escribe algo y te respondo.";
  if (/^(hola|buenas|que tal|hey)\b/.test(q)) {
    return "¡Buenas! Soy AR-IA, la experta de ARGENTUM y Free Fire. Pídeme sensibilidades para tu dispositivo, consejos anti-lag o cómo usar Shizuku. ¿Con qué empezamos?";
  }
  for (const intent of INTENTS) {
    if (intent.test.test(q)) return intent.reply(q);
  }
  return FALLBACK;
}

export const ARIA_SUGGESTIONS = [
  "¿sens para mi Redmi Note 12?",
  "Mi celular se laguea en Free Fire",
  "WhatsApp pesa mucho",
  "Ahorro de batería",
  "Apps se cierran solas",
  "¿necesito root o Shizuku?",
  "Contacto del creador",
];
