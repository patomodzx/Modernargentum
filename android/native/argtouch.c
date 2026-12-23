/*
 * argtouch — motor táctil de ARGENTUM.
 *
 * Se ejecuta con la identidad "shell" (Shizuku / ADB) o root. Lee la pantalla táctil real,
 * la reenvía a una pantalla virtual (uinput) aplicando sensibilidad X/Y dentro de una zona
 * e inyecta toques sintéticos para las macros.
 *
 * Seguridad (nunca dejar el teléfono sin táctil):
 *   - Si se cierra stdin (la app muere) → suelta la pantalla y sale.
 *   - Si no llega PING en --watchdog-ms → sale.
 *   - Modo prueba (--test-seconds): si no llega KEEP a tiempo → sale.
 *   - 5 dedos a la vez (configurable) → apagado de emergencia.
 *   - SIGTERM / SIGINT / SIGHUP → limpia y sale.
 *   - Al morir el proceso el kernel libera EVIOCGRAB automáticamente.
 *
 * Protocolo (una orden por línea en stdin):
 *   CFG sx sy ultra zx0 zy0 zx1 zy1 rotacion aspecto estabilidad
 *   REC 1|0                              (emite "T ms D|M|U dedo u v" con los toques reales)
 *   DOWN k u v | MOVE k u v | UP k      (toques sintéticos, k = 0..5, u/v 0..1 en pantalla)
 *   PING | KEEP | PAUSE | RESUME | QUIT
 * Salida: READY ..., ERR ..., BYE motivo
 */
#define _GNU_SOURCE
#include <errno.h>
#include <fcntl.h>
#include <math.h>
#include <poll.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ioctl.h>
#include <time.h>
#include <unistd.h>
#include <linux/input.h>
#include <linux/uinput.h>

#ifndef INPUT_PROP_DIRECT
#define INPUT_PROP_DIRECT 0x01
#endif
#ifndef ABS_MT_TOOL_Y
#define ABS_MT_TOOL_Y 0x3d
#endif

#define VIRT_NAME "ARGENTUM Virtual Touch"
#define MAX_SLOTS 32
#define SYN_SLOTS 6
#define MT_FIRST ABS_MT_SLOT
#define MT_COUNT (ABS_MT_TOOL_Y - ABS_MT_SLOT + 1)

#define LBITS (sizeof(long) * 8)
#define NLONGS(n) (((n) + LBITS - 1) / LBITS)
static int has_bit(const unsigned long *a, int b) { return (a[b / LBITS] >> (b % LBITS)) & 1UL; }

typedef struct {
    int active, out_id, is_new, ended, dirty, zone;
    int x, y, ox, oy;
    double u, v, ou, ov;
    unsigned changed;
    int attr[MT_COUNT];
} Slot;

typedef struct { int active, x, y; } Synth;

static Slot slots[MAX_SLOTS];
static Synth synth[SYN_SLOTS];
static struct input_absinfo abs_info[ABS_CNT];
static unsigned long abs_bits[NLONGS(ABS_CNT)];
static unsigned long key_bits[NLONGS(KEY_CNT)];
static unsigned long prop_bits[NLONGS(INPUT_PROP_CNT)];

static int src = -1, ufd = -1, grabbed = 0;
static int src_slots = 1, cur_slot = 0, next_id = 1, touching = 0, frame_dropped = 0;

static double sx = 1.0, sy = 1.0, ultra = 0.0, aspect = 0.45, steady = 0.0;
static double zx0 = 0.5, zy0 = 0.0, zx1 = 1.0, zy1 = 1.0;
static int rotation = 1, paused = 0;
static double last_frame_s = 0;
static int recording = 0;
static double rec_start = -1;

static struct input_event out[1024];
static int out_n = 0;

static volatile sig_atomic_t stop_flag = 0;
static const char *bye_reason = "quit";

static void on_signal(int s) { (void)s; stop_flag = 1; bye_reason = "signal"; }

static long long now_ms(void) {
    struct timespec t;
    clock_gettime(CLOCK_MONOTONIC, &t);
    return (long long)t.tv_sec * 1000 + t.tv_nsec / 1000000;
}

static void say(const char *line) { fputs(line, stdout); fputc('\n', stdout); fflush(stdout); }

/* ---------- salida al dispositivo virtual ---------- */

static void push(int type, int code, int value) {
    if (out_n >= (int)(sizeof(out) / sizeof(out[0])) - 1) return;
    memset(&out[out_n], 0, sizeof(out[0]));
    out[out_n].type = (unsigned short)type;
    out[out_n].code = (unsigned short)code;
    out[out_n].value = value;
    out_n++;
}

static int contacts(void) {
    int n = 0, i;
    for (i = 0; i < src_slots; i++) if (slots[i].active) n++;
    for (i = 0; i < SYN_SLOTS; i++) if (synth[i].active) n++;
    return n;
}

static void flush_frame(void) {
    int now_touching = contacts() > 0;
    if (now_touching != touching) {
        touching = now_touching;
        push(EV_KEY, BTN_TOUCH, touching);
        if (has_bit(key_bits, BTN_TOOL_FINGER)) push(EV_KEY, BTN_TOOL_FINGER, touching);
    }
    if (out_n == 0) return;
    push(EV_SYN, SYN_REPORT, 0);
    if (write(ufd, out, out_n * sizeof(out[0])) < 0 && errno != EAGAIN) {
        bye_reason = "write-error";
        stop_flag = 1;
    }
    out_n = 0;
}

static int new_id(void) {
    int id = next_id++;
    if (next_id > 65000) next_id = 1;
    return id;
}

/* ---------- transformación de coordenadas ---------- */

static double clampd(double v, double lo, double hi) { return v < lo ? lo : (v > hi ? hi : v); }

static double axis_norm(int code, int value) {
    int range = abs_info[code].maximum - abs_info[code].minimum;
    if (range <= 0) return 0;
    return (double)(value - abs_info[code].minimum) / range;
}

static int axis_raw(int code, double n) {
    int range = abs_info[code].maximum - abs_info[code].minimum;
    return abs_info[code].minimum + (int)lround(clampd(n, 0, 1) * range);
}

/* rotacion = Surface.ROTATION_* (igual que InputReader de Android). */
static void to_display(int x, int y, double *u, double *v) {
    double rx = axis_norm(ABS_MT_POSITION_X, x), ry = axis_norm(ABS_MT_POSITION_Y, y);
    switch (rotation & 3) {
        case 0: *u = rx; *v = ry; break;
        case 1: *u = ry; *v = 1 - rx; break;
        case 2: *u = 1 - rx; *v = 1 - ry; break;
        default: *u = 1 - ry; *v = rx; break;
    }
}

static void to_raw(double u, double v, int *x, int *y) {
    double rx, ry;
    switch (rotation & 3) {
        case 0: rx = u; ry = v; break;
        case 1: rx = 1 - v; ry = u; break;
        case 2: rx = 1 - u; ry = 1 - v; break;
        default: rx = v; ry = 1 - u; break;
    }
    *x = axis_raw(ABS_MT_POSITION_X, rx);
    *y = axis_raw(ABS_MT_POSITION_Y, ry);
}

static double smoothstep(double e0, double e1, double x) {
    double t = clampd((x - e0) / (e1 - e0), 0, 1);
    return t * t * (3 - 2 * t);
}

/* Si la app no lee, se pierde la línea: el táctil nunca espera. */
static void record_event(double t, char kind, int finger, double u, double v) {
    struct pollfd p = {STDOUT_FILENO, POLLOUT, 0};
    char b[96];
    int n;
    if (!recording) return;
    if (rec_start < 0) rec_start = t;
    if (poll(&p, 1, 0) <= 0 || !(p.revents & POLLOUT)) return;
    n = snprintf(b, sizeof(b), "T %d %c %d %.4f %.4f\n", (int)((t - rec_start) * 1000), kind, finger, u, v);
    if (write(STDOUT_FILENO, b, (size_t)n) < 0) return;
}

/* ---------- procesado de un frame del táctil real ---------- */

static void emit_attrs(Slot *s) {
    int i;
    for (i = 0; i < MT_COUNT; i++) {
        int code = MT_FIRST + i;
        if (code == ABS_MT_SLOT || code == ABS_MT_TRACKING_ID || code == ABS_MT_POSITION_X || code == ABS_MT_POSITION_Y) continue;
        if ((s->changed >> i) & 1U) push(EV_ABS, code, s->attr[i]);
    }
}

static void process_frame(double frame_s) {
    int i;
    double dt = last_frame_s > 0 ? frame_s - last_frame_s : 0.008;
    if (dt < 0.002) dt = 0.002;
    if (dt > 0.05) dt = 0.05;
    last_frame_s = frame_s;

    for (i = 0; i < src_slots; i++) {
        Slot *s = &slots[i];
        if (!s->dirty) continue;
        if (s->ended) {
            push(EV_ABS, ABS_MT_SLOT, i);
            push(EV_ABS, ABS_MT_TRACKING_ID, -1);
            s->active = 0;
            record_event(frame_s, 'U', i, s->u, s->v);
        }
        if (s->is_new) {
            double u, v;
            s->active = 1;
            s->out_id = new_id();
            to_display(s->x, s->y, &u, &v);
            s->u = s->ou = u;
            s->v = s->ov = v;
            s->zone = !paused && u >= zx0 && u <= zx1 && v >= zy0 && v <= zy1;
            s->ox = s->x;
            s->oy = s->y;
            record_event(frame_s, 'D', i, u, v);
            push(EV_ABS, ABS_MT_SLOT, i);
            push(EV_ABS, ABS_MT_TRACKING_ID, s->out_id);
            emit_attrs(s);
            push(EV_ABS, ABS_MT_POSITION_X, s->x);
            push(EV_ABS, ABS_MT_POSITION_Y, s->y);
        } else if (s->active && !s->ended) {
            double u, v;
            int nx = s->x, ny = s->y;
            to_display(s->x, s->y, &u, &v);
            if (s->zone) {
                double du = u - s->u, dv = v - s->v;
                double speed = hypot(du, dv * aspect) / dt; /* anchos de pantalla por segundo */
                double gain = 1.0 + ultra * smoothstep(0.15, 1.6, speed);
                /* Puntería estable: frena solo los movimientos pequeños y lentos. */
                gain *= 1.0 - 0.65 * steady * (1.0 - smoothstep(0.04, 0.40, speed));
                s->ou = clampd(s->ou + du * sx * gain, 0.001, 0.999);
                s->ov = clampd(s->ov + dv * sy * gain, 0.001, 0.999);
                to_raw(s->ou, s->ov, &nx, &ny);
            }
            if (u != s->u || v != s->v) record_event(frame_s, 'M', i, u, v);
            s->u = u;
            s->v = v;
            push(EV_ABS, ABS_MT_SLOT, i);
            emit_attrs(s);
            if (nx != s->ox) push(EV_ABS, ABS_MT_POSITION_X, nx);
            if (ny != s->oy) push(EV_ABS, ABS_MT_POSITION_Y, ny);
            s->ox = nx;
            s->oy = ny;
        }
        s->dirty = s->is_new = s->ended = 0;
        s->changed = 0;
    }
    flush_frame();
}

static void release_all(void) {
    int i;
    for (i = 0; i < src_slots; i++) if (slots[i].active) {
        push(EV_ABS, ABS_MT_SLOT, i);
        push(EV_ABS, ABS_MT_TRACKING_ID, -1);
        slots[i].active = 0;
    }
    for (i = 0; i < SYN_SLOTS; i++) if (synth[i].active) {
        push(EV_ABS, ABS_MT_SLOT, src_slots + i);
        push(EV_ABS, ABS_MT_TRACKING_ID, -1);
        synth[i].active = 0;
    }
    flush_frame();
}

static int kill_fingers = 5;

static void handle_event(const struct input_event *e) {
    if (e->type == EV_SYN && e->code == SYN_DROPPED) { frame_dropped = 1; return; }
    if (frame_dropped) {
        if (e->type == EV_SYN && e->code == SYN_REPORT) {
            int i;
            frame_dropped = 0;
            release_all();
            for (i = 0; i < src_slots; i++) { slots[i].dirty = slots[i].is_new = slots[i].ended = 0; slots[i].changed = 0; }
        }
        return;
    }
    if (e->type == EV_SYN && e->code == SYN_REPORT) {
        double t = (double)e->time.tv_sec + e->time.tv_usec / 1e6;
        int i, down = 0;
        process_frame(t);
        for (i = 0; i < src_slots; i++) if (slots[i].active) down++;
        if (kill_fingers > 0 && down >= kill_fingers) { bye_reason = "emergency"; stop_flag = 1; }
        return;
    }
    if (e->type == EV_KEY) {
        if (e->code != BTN_TOUCH && e->code != BTN_TOOL_FINGER && e->code != BTN_TOOL_DOUBLETAP
            && e->code != BTN_TOOL_TRIPLETAP && e->code != BTN_TOOL_QUADTAP && e->code != BTN_TOOL_QUINTTAP)
            push(EV_KEY, e->code, e->value);
        return;
    }
    if (e->type != EV_ABS) return;
    if (e->code == ABS_MT_SLOT) { cur_slot = e->value; return; }
    if (e->code < MT_FIRST || e->code > ABS_MT_TOOL_Y) return;
    if (cur_slot < 0 || cur_slot >= src_slots) return;
    {
        Slot *s = &slots[cur_slot];
        if (e->code == ABS_MT_TRACKING_ID) {
            if (e->value < 0) { if (s->active || s->is_new) { s->ended = s->active; s->is_new = 0; } }
            else { if (s->active) s->ended = 1; s->is_new = 1; }
        } else if (e->code == ABS_MT_POSITION_X) s->x = e->value;
        else if (e->code == ABS_MT_POSITION_Y) s->y = e->value;
        s->attr[e->code - MT_FIRST] = e->value;
        s->changed |= 1U << (e->code - MT_FIRST);
        s->dirty = 1;
    }
}

/* ---------- toques sintéticos (macros) ---------- */

static void synth_pos(double u, double v, int *x, int *y) {
    to_raw(clampd(u, 0.001, 0.999), clampd(v, 0.001, 0.999), x, y);
}

static void synth_down(int k, double u, double v) {
    int x, y;
    if (k < 0 || k >= SYN_SLOTS) return;
    if (synth[k].active) return;
    synth_pos(u, v, &x, &y);
    synth[k].active = 1;
    synth[k].x = x;
    synth[k].y = y;
    push(EV_ABS, ABS_MT_SLOT, src_slots + k);
    push(EV_ABS, ABS_MT_TRACKING_ID, new_id());
    push(EV_ABS, ABS_MT_POSITION_X, x);
    push(EV_ABS, ABS_MT_POSITION_Y, y);
    if (has_bit(abs_bits, ABS_MT_TOUCH_MAJOR)) push(EV_ABS, ABS_MT_TOUCH_MAJOR, abs_info[ABS_MT_TOUCH_MAJOR].maximum / 16 + 1);
    if (has_bit(abs_bits, ABS_MT_PRESSURE)) push(EV_ABS, ABS_MT_PRESSURE, abs_info[ABS_MT_PRESSURE].maximum / 3 + 1);
    flush_frame();
}

static void synth_move(int k, double u, double v) {
    int x, y;
    if (k < 0 || k >= SYN_SLOTS || !synth[k].active) return;
    synth_pos(u, v, &x, &y);
    push(EV_ABS, ABS_MT_SLOT, src_slots + k);
    if (x != synth[k].x) push(EV_ABS, ABS_MT_POSITION_X, x);
    if (y != synth[k].y) push(EV_ABS, ABS_MT_POSITION_Y, y);
    synth[k].x = x;
    synth[k].y = y;
    flush_frame();
}

static void synth_up(int k) {
    if (k < 0 || k >= SYN_SLOTS || !synth[k].active) return;
    synth[k].active = 0;
    push(EV_ABS, ABS_MT_SLOT, src_slots + k);
    push(EV_ABS, ABS_MT_TRACKING_ID, -1);
    flush_frame();
}

/* ---------- órdenes ---------- */

static long long last_ping = 0, test_deadline = 0;
static int kept = 0;

static void command(char *line) {
    int k;
    double a, b;
    if (strncmp(line, "CFG ", 4) == 0) {
        double c[7];
        int rot;
        double asp = aspect, st = 0;
        int n = sscanf(line + 4, "%lf %lf %lf %lf %lf %lf %lf %d %lf %lf", &c[0], &c[1], &c[2], &c[3], &c[4], &c[5], &c[6], &rot, &asp, &st);
        if (n >= 8) {
            sx = clampd(c[0], 0.2, 5);
            sy = clampd(c[1], 0.2, 5);
            ultra = clampd(c[2], 0, 3);
            zx0 = clampd(c[3], 0, 1); zy0 = clampd(c[4], 0, 1);
            zx1 = clampd(c[5], 0, 1); zy1 = clampd(c[6], 0, 1);
            rotation = rot & 3;
            aspect = clampd(asp, 0.2, 5);
            steady = clampd(st, 0, 1);
            say("OK CFG");
        } else say("ERR cfg");
    } else if (sscanf(line, "DOWN %d %lf %lf", &k, &a, &b) == 3) synth_down(k, a, b);
    else if (sscanf(line, "MOVE %d %lf %lf", &k, &a, &b) == 3) synth_move(k, a, b);
    else if (sscanf(line, "UP %d", &k) == 1) synth_up(k);
    else if (strcmp(line, "REC 1") == 0) { recording = 1; rec_start = -1; }
    else if (strcmp(line, "REC 0") == 0) { recording = 0; say("OK REC"); }
    else if (strcmp(line, "PAUSE") == 0) { paused = 1; for (k = 0; k < src_slots; k++) slots[k].zone = 0; }
    else if (strcmp(line, "RESUME") == 0) paused = 0;
    else if (strcmp(line, "KEEP") == 0) { kept = 1; say("OK KEEP"); }
    else if (strcmp(line, "QUIT") == 0) { bye_reason = "quit"; stop_flag = 1; }
    last_ping = now_ms();
}

/* ---------- dispositivos ---------- */

static int probe(const char *path, int want_direct, char *name, size_t name_len) {
    unsigned long ev[NLONGS(EV_CNT)] = {0};
    int fd = open(path, O_RDONLY | O_NONBLOCK | O_CLOEXEC);
    if (fd < 0) return -1;
    memset(abs_bits, 0, sizeof(abs_bits));
    memset(prop_bits, 0, sizeof(prop_bits));
    name[0] = 0;
    ioctl(fd, EVIOCGNAME(name_len - 1), name);
    if (strcmp(name, VIRT_NAME) == 0
        || ioctl(fd, EVIOCGBIT(0, sizeof(ev)), ev) < 0 || !has_bit(ev, EV_ABS)
        || ioctl(fd, EVIOCGBIT(EV_ABS, sizeof(abs_bits)), abs_bits) < 0
        || !has_bit(abs_bits, ABS_MT_POSITION_X) || !has_bit(abs_bits, ABS_MT_POSITION_Y)
        || !has_bit(abs_bits, ABS_MT_SLOT)) {
        close(fd);
        return -1;
    }
    ioctl(fd, EVIOCGPROP(sizeof(prop_bits)), prop_bits);
    if (want_direct && !has_bit(prop_bits, INPUT_PROP_DIRECT)) { close(fd); return -1; }
    return fd;
}

static int find_touchscreen(const char *forced, char *path, size_t path_len, char *name, size_t name_len) {
    int pass, i, fd;
    if (forced) {
        snprintf(path, path_len, "%s", forced);
        return probe(path, 0, name, name_len);
    }
    for (pass = 0; pass < 2; pass++) {
        for (i = 0; i < 64; i++) {
            snprintf(path, path_len, "/dev/input/event%d", i);
            fd = probe(path, pass == 0, name, name_len);
            if (fd >= 0) return fd;
        }
    }
    return -1;
}

static int read_slot_values(int code, int *values) {
    struct { __u32 code; __s32 values[MAX_SLOTS]; } req;
    int i;
    memset(&req, 0, sizeof(req));
    req.code = (__u32)code;
    if (ioctl(src, EVIOCGMTSLOTS(sizeof(req)), &req) < 0) return -1;
    for (i = 0; i < src_slots; i++) values[i] = req.values[i];
    return 0;
}

static int create_virtual(void) {
    struct uinput_setup setup;
    unsigned long ev[NLONGS(EV_CNT)] = {0};
    int code;

    ufd = open("/dev/uinput", O_WRONLY | O_NONBLOCK | O_CLOEXEC);
    if (ufd < 0) return -1;
    ioctl(src, EVIOCGBIT(0, sizeof(ev)), ev);
    memset(key_bits, 0, sizeof(key_bits));
    ioctl(src, EVIOCGBIT(EV_KEY, sizeof(key_bits)), key_bits);

    if (ioctl(ufd, UI_SET_EVBIT, EV_SYN) < 0 || ioctl(ufd, UI_SET_EVBIT, EV_ABS) < 0
        || ioctl(ufd, UI_SET_EVBIT, EV_KEY) < 0) return -1;
    for (code = 0; code < KEY_CNT; code++)
        if (has_bit(key_bits, code)) ioctl(ufd, UI_SET_KEYBIT, code);
    ioctl(ufd, UI_SET_KEYBIT, BTN_TOUCH);
    for (code = 0; code < INPUT_PROP_CNT; code++)
        if (has_bit(prop_bits, code)) ioctl(ufd, UI_SET_PROPBIT, code);

    for (code = MT_FIRST; code <= ABS_MT_TOOL_Y; code++) {
        struct uinput_abs_setup a;
        if (!has_bit(abs_bits, code) && code != ABS_MT_TRACKING_ID) continue;
        memset(&a, 0, sizeof(a));
        a.code = (__u16)code;
        a.absinfo = abs_info[code];
        a.absinfo.value = 0;
        if (code == ABS_MT_SLOT) { a.absinfo.minimum = 0; a.absinfo.maximum = src_slots + SYN_SLOTS - 1; }
        if (code == ABS_MT_TRACKING_ID) { a.absinfo.minimum = 0; a.absinfo.maximum = 65535; }
        ioctl(ufd, UI_SET_ABSBIT, code);
        if (ioctl(ufd, UI_ABS_SETUP, &a) < 0) return -1;
    }

    memset(&setup, 0, sizeof(setup));
    setup.id.bustype = BUS_VIRTUAL;
    setup.id.vendor = 0x1209;
    setup.id.product = 0xA7A7;
    setup.id.version = 1;
    snprintf(setup.name, sizeof(setup.name), "%s", VIRT_NAME);
    if (ioctl(ufd, UI_DEV_SETUP, &setup) < 0) return -1;
    if (ioctl(ufd, UI_DEV_CREATE) < 0) return -1;
    return 0;
}

static void cleanup(void) {
    if (ufd >= 0) release_all();
    if (grabbed) { ioctl(src, EVIOCGRAB, 0); grabbed = 0; }
    if (ufd >= 0) { ioctl(ufd, UI_DEV_DESTROY); close(ufd); ufd = -1; }
    if (src >= 0) { close(src); src = -1; }
}

int main(int argc, char **argv) {
    const char *forced = NULL;
    char path[64], name[128], line[256], msg[320];
    int only_probe = 0, watchdog = 8000, test_seconds = 0, i, len = 0;
    int v[MAX_SLOTS], ids[MAX_SLOTS];
    struct sigaction sa;

    for (i = 1; i < argc; i++) {
        if (!strcmp(argv[i], "--version")) { say("argtouch 2"); return 0; }
        else if (!strcmp(argv[i], "--probe")) only_probe = 1;
        else if (!strcmp(argv[i], "--dev") && i + 1 < argc) forced = argv[++i];
        else if (!strcmp(argv[i], "--watchdog-ms") && i + 1 < argc) watchdog = atoi(argv[++i]);
        else if (!strcmp(argv[i], "--test-seconds") && i + 1 < argc) test_seconds = atoi(argv[++i]);
        else if (!strcmp(argv[i], "--kill-fingers") && i + 1 < argc) kill_fingers = atoi(argv[++i]);
    }

    memset(&sa, 0, sizeof(sa));
    sa.sa_handler = on_signal;
    sigaction(SIGTERM, &sa, NULL);
    sigaction(SIGINT, &sa, NULL);
    sigaction(SIGHUP, &sa, NULL);
    signal(SIGPIPE, SIG_IGN);

    src = find_touchscreen(forced, path, sizeof(path), name, sizeof(name));
    if (src < 0) {
        say(errno == EACCES ? "ERR sin permiso para /dev/input (se necesita Shizuku, ADB o root)"
                            : "ERR no se encontro una pantalla tactil compatible");
        return 2;
    }
    for (i = MT_FIRST; i <= ABS_MT_TOOL_Y; i++)
        if (has_bit(abs_bits, i)) ioctl(src, EVIOCGABS(i), &abs_info[i]);
    src_slots = abs_info[ABS_MT_SLOT].maximum + 1;
    if (src_slots < 1) src_slots = 1;
    if (src_slots > MAX_SLOTS - SYN_SLOTS) src_slots = MAX_SLOTS - SYN_SLOTS;

    if (only_probe) {
        snprintf(msg, sizeof(msg), "DEVICE %s %d %d %d \"%s\"", path, abs_info[ABS_MT_POSITION_X].maximum,
                 abs_info[ABS_MT_POSITION_Y].maximum, src_slots, name);
        say(msg);
        close(src);
        return 0;
    }

    if (create_virtual() < 0) {
        snprintf(msg, sizeof(msg), "ERR uinput no disponible: %s", strerror(errno));
        say(msg);
        cleanup();
        return 3;
    }
    usleep(250 * 1000); /* deja que InputReader registre la pantalla virtual */

    /* No capturar con un dedo apoyado: el sistema se quedaría con un toque "pegado". */
    {
        long long limit = now_ms() + 10000;
        for (;;) {
            int busy = 0;
            if (read_slot_values(ABS_MT_TRACKING_ID, ids) == 0)
                for (i = 0; i < src_slots; i++) if (ids[i] >= 0) busy = 1;
            if (!busy) break;
            if (now_ms() > limit || stop_flag) { say("ERR levanta los dedos para activar"); cleanup(); return 4; }
            usleep(30 * 1000);
        }
    }
    if (ioctl(src, EVIOCGRAB, 1) < 0) {
        snprintf(msg, sizeof(msg), "ERR no se pudo capturar la pantalla (%s)", strerror(errno));
        say(msg);
        cleanup();
        return 5;
    }
    grabbed = 1;
    {
        struct input_event drain[64];
        while (read(src, drain, sizeof(drain)) > 0) { }
    }
    if (read_slot_values(ABS_MT_POSITION_X, v) == 0) for (i = 0; i < src_slots; i++) slots[i].x = v[i];
    if (read_slot_values(ABS_MT_POSITION_Y, v) == 0) for (i = 0; i < src_slots; i++) slots[i].y = v[i];
    {
        struct input_absinfo cur;
        if (ioctl(src, EVIOCGABS(ABS_MT_SLOT), &cur) == 0) cur_slot = cur.value;
    }

    snprintf(msg, sizeof(msg), "READY %s %d %d %d \"%s\"", path, abs_info[ABS_MT_POSITION_X].maximum,
             abs_info[ABS_MT_POSITION_Y].maximum, src_slots, name);
    say(msg);

    last_ping = now_ms();
    if (test_seconds > 0) test_deadline = last_ping + test_seconds * 1000LL;

    while (!stop_flag) {
        struct pollfd fds[2] = {{src, POLLIN, 0}, {STDIN_FILENO, POLLIN, 0}};
        int r = poll(fds, 2, 100);
        long long now = now_ms();
        if (r < 0 && errno != EINTR) { bye_reason = "poll-error"; break; }
        if (watchdog > 0 && now - last_ping > watchdog) { bye_reason = "watchdog"; break; }
        if (test_deadline && !kept && now > test_deadline) { bye_reason = "test-expired"; break; }
        if (r <= 0) continue;
        if (fds[0].revents & POLLIN) {
            struct input_event ev[64];
            ssize_t n = read(src, ev, sizeof(ev));
            if (n > 0) for (i = 0; i < (int)(n / sizeof(ev[0])) && !stop_flag; i++) handle_event(&ev[i]);
        }
        if (fds[0].revents & (POLLERR | POLLHUP)) { bye_reason = "device-lost"; break; }
        if (fds[1].revents & (POLLIN | POLLHUP)) {
            char buf[512];
            ssize_t n = read(STDIN_FILENO, buf, sizeof(buf));
            if (n <= 0) { bye_reason = "eof"; break; }
            for (i = 0; i < n && !stop_flag; i++) {
                if (buf[i] == '\n') { line[len] = 0; command(line); len = 0; }
                else if (len < (int)sizeof(line) - 1) line[len++] = buf[i];
            }
        }
    }

    cleanup();
    snprintf(msg, sizeof(msg), "BYE %s", bye_reason);
    say(msg);
    return 0;
}
