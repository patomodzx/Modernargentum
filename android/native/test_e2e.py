#!/usr/bin/env python3
"""Prueba de extremo a extremo del motor táctil en un kernel Linux real (requiere root).

Crea una pantalla táctil falsa (uinput), ejecuta argtouch contra ella y lee la pantalla
virtual que genera. Comprueba sensibilidad X/Y con rotación, zona, macros, BTN_TOUCH y
todas las protecciones (captura, emergencia, EOF, watchdog, modo prueba).

Uso:  <NDK>/x86_64-linux-android30-clang -static -O2 argtouch.c -o /tmp/argtouch-host -lm
      sudo python3 test_e2e.py /tmp/argtouch-host
"""
import fcntl, glob, os, select, stat, struct, subprocess, sys, time

EV_SYN, EV_KEY, EV_ABS = 0, 1, 3
SYN_REPORT, BTN_TOUCH, INPUT_PROP_DIRECT = 0, 0x14a, 1
SLOT, TOUCH_MAJOR, POS_X, POS_Y, TRACK, PRESSURE = 0x2f, 0x30, 0x35, 0x36, 0x39, 0x3a
UI_SET_EVBIT, UI_SET_KEYBIT, UI_SET_ABSBIT, UI_SET_PROPBIT = 0x40045564, 0x40045565, 0x40045567, 0x4004556e
UI_DEV_SETUP, UI_ABS_SETUP, UI_DEV_CREATE, UI_DEV_DESTROY = 0x405c5503, 0x401c5504, 0x5501, 0x5502
EVIOCGRAB = 0x40044590
EVENT = struct.Struct("llHHi")
FAKE = "ARGENTUM FakeTS"
VIRT = "ARGENTUM Virtual Touch"
W, H = 1079, 2399  # panel vertical 1080x2400
passed = 0


def check(cond, msg):
    global passed
    if not cond:
        raise AssertionError(msg)
    passed += 1
    print("  ✓", msg)


def make_fake():
    fd = os.open("/dev/uinput", os.O_WRONLY | os.O_NONBLOCK)
    for ev in (EV_SYN, EV_KEY, EV_ABS):
        fcntl.ioctl(fd, UI_SET_EVBIT, ev)
    fcntl.ioctl(fd, UI_SET_KEYBIT, BTN_TOUCH)
    fcntl.ioctl(fd, UI_SET_PROPBIT, INPUT_PROP_DIRECT)
    for code, mx in ((SLOT, 9), (TOUCH_MAJOR, 255), (POS_X, W), (POS_Y, H), (TRACK, 65535), (PRESSURE, 255)):
        fcntl.ioctl(fd, UI_SET_ABSBIT, code)
        fcntl.ioctl(fd, UI_ABS_SETUP, struct.pack("H2x6i", code, 0, 0, mx, 0, 0, 0))
    fcntl.ioctl(fd, UI_DEV_SETUP, struct.pack("4H80sI", 0x06, 0x1209, 0x0001, 1, FAKE.encode(), 0))
    fcntl.ioctl(fd, UI_DEV_CREATE)
    return fd


def node_for(name, timeout=5):
    end = time.time() + timeout
    while time.time() < end:
        for sysdir in glob.glob("/sys/class/input/event*"):
            try:
                if open(sysdir + "/device/name").read().strip() == name:
                    path = "/dev/input/" + os.path.basename(sysdir)
                    if not os.path.exists(path):
                        major, minor = map(int, open(sysdir + "/dev").read().split(":"))
                        os.makedirs("/dev/input", exist_ok=True)
                        os.mknod(path, 0o660 | stat.S_IFCHR, os.makedev(major, minor))
                    return path
            except OSError:
                pass
        time.sleep(0.05)
    raise RuntimeError("no aparece el dispositivo " + name)


class Fake:
    def __init__(self):
        self.fd = make_fake()
        self.path = node_for(FAKE)
        self.tid = 100

    def send(self, *events):
        data = b"".join(EVENT.pack(0, 0, t, c, v) for t, c, v in events)
        os.write(self.fd, data + EVENT.pack(0, 0, EV_SYN, SYN_REPORT, 0))
        time.sleep(0.012)

    def down(self, slot, x, y):
        self.tid += 1
        self.send((EV_ABS, SLOT, slot), (EV_ABS, TRACK, self.tid), (EV_ABS, POS_X, x), (EV_ABS, POS_Y, y),
                  (EV_ABS, TOUCH_MAJOR, 12), (EV_ABS, PRESSURE, 60), (EV_KEY, BTN_TOUCH, 1))

    def move(self, slot, x=None, y=None):
        ev = [(EV_ABS, SLOT, slot)]
        if x is not None:
            ev.append((EV_ABS, POS_X, x))
        if y is not None:
            ev.append((EV_ABS, POS_Y, y))
        self.send(*ev)

    def up(self, slot):
        self.send((EV_ABS, SLOT, slot), (EV_ABS, TRACK, -1))


class Reader:
    """Reconstruye el estado de la pantalla virtual como lo vería Android."""

    def __init__(self, path):
        self.fd = os.open(path, os.O_RDONLY | os.O_NONBLOCK)
        self.slot = 0
        self.slots = {}
        self.btn = 0

    def pump(self, wait=0.08):
        end = time.time() + wait
        while True:
            left = end - time.time()
            if left <= 0:
                break
            if not select.select([self.fd], [], [], left)[0]:
                continue
            data = os.read(self.fd, EVENT.size * 128)
            for i in range(0, len(data), EVENT.size):
                _, _, t, c, v = EVENT.unpack_from(data, i)
                if t == EV_KEY and c == BTN_TOUCH:
                    self.btn = v
                elif t == EV_ABS and c == SLOT:
                    self.slot = v
                elif t == EV_ABS:
                    s = self.slots.setdefault(self.slot, {"id": -1})
                    s[{TRACK: "id", POS_X: "x", POS_Y: "y", PRESSURE: "p", TOUCH_MAJOR: "tm"}.get(c, c)] = v

    def s(self, n):
        return self.slots.get(n, {"id": -1})


class Engine:
    def __init__(self, binary, dev, *extra):
        self.p = subprocess.Popen([binary, "--dev", dev] + list(extra), stdin=subprocess.PIPE,
                                  stdout=subprocess.PIPE, text=True, bufsize=1)
        self.buf = ""

    def line(self, timeout=6):
        end = time.time() + timeout
        while "\n" not in self.buf:
            if not select.select([self.p.stdout], [], [], max(0, end - time.time()))[0]:
                raise AssertionError("el motor no respondió")
            data = os.read(self.p.stdout.fileno(), 4096).decode()
            if not data:
                return ""
            self.buf += data
        out, self.buf = self.buf.split("\n", 1)
        return out.strip()

    def send(self, cmd):
        self.p.stdin.write(cmd + "\n")
        self.p.stdin.flush()
        time.sleep(0.015)

    def wait_bye(self, timeout=8):
        end = time.time() + timeout
        while time.time() < end:
            out = self.line(end - time.time())
            if out.startswith("BYE") or not out:
                self.p.wait(timeout=3)
                return out
        raise AssertionError("sin BYE")


def grabbed_by_other(path):
    fd = os.open(path, os.O_RDONLY)
    try:
        fcntl.ioctl(fd, EVIOCGRAB, 1)
        fcntl.ioctl(fd, EVIOCGRAB, 0)
        return False
    except OSError:
        return True
    finally:
        os.close(fd)


def near(a, b, tol=2):
    return abs(a - b) <= tol


def main(binary):
    fake = Fake()
    print("Pantalla falsa:", fake.path)

    print("1) Arranque y captura")
    eng = Engine(binary, fake.path, "--watchdog-ms", "20000")
    ready = eng.line()
    check(ready.startswith("READY"), "arranca y responde READY: " + ready)
    check(grabbed_by_other(fake.path), "la pantalla real queda capturada (EVIOCGRAB)")
    virt = Reader(node_for(VIRT))

    # Juego en horizontal (ROTATION_90): u = y/H, v = 1 - x/W. Zona = mitad derecha.
    eng.send("CFG 2.0 1.5 0.0 0.5 0 1 1 1 0.45")
    check(eng.line() == "OK CFG", "acepta configuración")

    print("2) Sensibilidad X (horizontal en juego) ×2 dentro de la zona")
    fake.down(0, 540, 1800)
    virt.pump()
    check(virt.s(0)["id"] >= 0 and virt.s(0)["x"] == 540 and virt.s(0)["y"] == 1800, "el toque nace donde tocas el dedo")
    check(virt.s(0).get("p") == 60 and virt.s(0).get("tm") == 12, "conserva presión y tamaño del toque")
    check(virt.btn == 1, "BTN_TOUCH activo")
    fake.move(0, y=1850)
    fake.move(0, y=1900)
    virt.pump()
    check(near(virt.s(0)["y"], 2000), f"100 px reales → 200 px virtuales (y={virt.s(0)['y']})")

    print("3) Sensibilidad Y (vertical en juego) ×1.5")
    fake.move(0, x=640)
    virt.pump()
    check(near(virt.s(0)["x"], 690), f"100 px reales → 150 px virtuales (x={virt.s(0)['x']})")
    fake.up(0)
    virt.pump()
    check(virt.s(0)["id"] == -1 and virt.btn == 0, "levantar el dedo libera el toque")

    print("4) Fuera de la zona (joystick izquierdo) no se modifica")
    fake.down(1, 300, 500)
    fake.move(1, x=380, y=620)
    virt.pump()
    check((virt.s(1)["x"], virt.s(1)["y"]) == (380, 620), "mitad izquierda 1:1")

    print("5) Macro: toque sintético simultáneo en otro slot")
    eng.send("DOWN 0 0.9 0.5")
    virt.pump()
    syn = virt.s(10)
    check(syn["id"] >= 0 and near(syn["x"], 540, 2) and near(syn["y"], 2159, 2), f"inyecta en (u=.9,v=.5) → ({syn.get('x')},{syn.get('y')})")
    check(virt.s(1)["id"] >= 0, "el dedo real sigue activo durante la macro")
    eng.send("MOVE 0 0.6 0.5")
    virt.pump()
    check(near(virt.s(10)["y"], 1439), "deslizar la macro mueve su toque")
    fake.up(1)
    virt.pump()
    check(virt.btn == 1, "BTN_TOUCH sigue activo mientras dura la macro")
    eng.send("UP 0")
    virt.pump()
    check(virt.s(10)["id"] == -1 and virt.btn == 0, "al terminar todo queda liberado")

    print("6) Modo ultra: deslizar rápido amplifica más que lento")
    eng.send("CFG 1.0 1.0 2.0 0.5 0 1 1 1 0.45")
    eng.line()
    fake.down(2, 540, 1300)
    for y in (1302, 1304, 1306, 1308, 1310):
        time.sleep(0.05)
        fake.move(2, y=y)
    virt.pump()
    slow = virt.s(2)["y"] - 1300
    fake.up(2)
    fake.down(2, 540, 1300)
    for y in (1420, 1540):
        fake.move(2, y=y)
    virt.pump()
    fast = virt.s(2)["y"] - 1300
    fake.up(2)
    check(slow == 10, f"movimiento lento 1:1 (+{slow}px)")
    check(fast > 240 * 1.5, f"giro rápido amplificado (+{fast}px de 240 reales)")

    print("6b) Puntería estable: frena lo lento, no lo rápido")
    eng.send("CFG 1.0 1.0 0 0.5 0 1 1 1 0.45 1.0")
    eng.line()
    fake.down(2, 540, 1300)
    for y in range(1302, 1342, 2):
        time.sleep(0.05)
        fake.move(2, y=y)
    virt.pump()
    slow = virt.s(2)["y"] - 1300
    fake.up(2)
    fake.down(2, 540, 1300)
    for y in (1420, 1540):
        fake.move(2, y=y)
    virt.pump()
    fast = virt.s(2)["y"] - 1300
    fake.up(2)
    check(8 <= slow <= 26, f"lento: 40 px reales → {slow} px")
    check(fast >= 236, f"rápido sin freno: 240 px reales → {fast} px")

    print("6c) Grabación de combos")
    eng.send("REC 1")
    fake.down(0, 540, 1200)
    fake.move(0, y=1320)
    fake.down(1, 200, 400)
    fake.up(1)
    fake.up(0)
    eng.send("REC 0")
    rows = []
    while True:
        ln = eng.line()
        if ln == "OK REC":
            break
        rows.append(ln.split())
    check([r[2] + r[3] for r in rows] == ["D0", "M0", "D1", "U1", "U0"], "registra dos dedos en orden")
    check(abs(float(rows[0][4]) - 0.5) < 0.01 and abs(float(rows[1][4]) - 0.55) < 0.01, "coordenadas en pantalla")
    check(rows[0][1] == "0" and int(rows[-1][1]) > 20, "tiempos relativos al primer toque")

    print("7) Apagado de emergencia con 5 dedos")
    for i in range(5):
        fake.down(i, 100 + i * 150, 400)
    check(eng.wait_bye() == "BYE emergency", "5 dedos apagan el motor")
    time.sleep(0.2)
    check(not grabbed_by_other(fake.path), "la pantalla real queda libre")
    for i in range(5):
        fake.up(i)

    print("8) Si la app muere (stdin cerrado)")
    eng = Engine(binary, fake.path)
    eng.line()
    eng.p.stdin.close()
    check(eng.wait_bye() == "BYE eof", "sale solo y suelta la pantalla")
    check(not grabbed_by_other(fake.path), "pantalla libre tras EOF")

    print("9) Watchdog sin PING")
    eng = Engine(binary, fake.path, "--watchdog-ms", "900")
    eng.line()
    t0 = time.time()
    check(eng.wait_bye() == "BYE watchdog", f"se apaga sin latido ({time.time() - t0:.1f}s)")

    print("10) Modo prueba con reversión automática")
    eng = Engine(binary, fake.path, "--test-seconds", "1")
    eng.line()
    check(eng.wait_bye() == "BYE test-expired", "sin confirmar, se revierte solo")
    eng = Engine(binary, fake.path, "--test-seconds", "1")
    eng.line()
    eng.send("KEEP")
    eng.line()
    time.sleep(1.4)
    check(eng.p.poll() is None, "con KEEP se mantiene activo")
    eng.send("QUIT")
    check(eng.wait_bye() == "BYE quit", "QUIT apaga limpio")

    print("11) No captura con un dedo apoyado")
    fake.down(0, 500, 500)
    eng = Engine(binary, fake.path)
    time.sleep(0.9)
    check(eng.p.poll() is None and not grabbed_by_other(fake.path), "espera a que levantes el dedo")
    fake.up(0)
    check(eng.line().startswith("READY"), "captura al levantarlo")
    eng.send("QUIT")
    eng.wait_bye()

    fcntl.ioctl(fake.fd, UI_DEV_DESTROY)
    print(f"\nTODO OK · {passed} comprobaciones superadas")


if __name__ == "__main__":
    main(sys.argv[1])
