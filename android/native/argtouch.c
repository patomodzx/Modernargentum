/* ARGENTUM touch engine — proceso con permisos de shell (lo lanza Shizuku / ADB / root).
 * Toma la pantalla táctil, crea un dispositivo virtual y reenvía los toques con el movimiento escalado.
 * Seguridad: si el programa muere, el kernel suelta la pantalla solo; además se cierra si la app deja de enviar
 * latidos (archivo heartbeat) o si existe <config>.stop.
 * © PatoModzX · Team ModzX — Todos los derechos reservados. */
#define _GNU_SOURCE
#include <stdio.h>
#include <math.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <fcntl.h>
#include <errno.h>
#include <signal.h>
#include <poll.h>
#include <dirent.h>
#include <time.h>
#include <sys/ioctl.h>
#include <sys/stat.h>
#include <linux/input.h>
#include <linux/uinput.h>
#include "argtouch_core.h"

#define LONGBITS (8 * sizeof(unsigned long))
#define NBITS(x) ((((x) - 1) / LONGBITS) + 1)
static volatile sig_atomic_t g_stop = 0;
static void on_sig(int s) { (void)s; g_stop = 1; }
static const char *g_status = NULL;

static void status(const char *message) {
  if (!g_status) return;
  char next[320]; snprintf(next, sizeof next, "%s.next", g_status);
  FILE *f = fopen(next, "w"); if (!f) return;
  fputs(message, f); fputc('\n', f);
  if (!fclose(f)) rename(next, g_status);
}
static void acknowledge(const at_core *core) {
  char s[176];
  snprintf(s, sizeof s, "running rev=%lld enabled=%d pid=%d", core->cfg.revision, core->cfg.enabled, (int)getpid());
  status(s);
}
static int tb(int bit, const unsigned long *a) { return (a[bit / LONGBITS] >> (bit % LONGBITS)) & 1; }

static int find_touch(char *path, size_t plen, char *name, size_t nlen) {
  DIR *d = opendir("/dev/input"); if (!d) return -1;
  struct dirent *e; int best = -1, bestRange = 0; char bp[128] = "", bn[96] = "";
  while ((e = readdir(d))) {
    if (strncmp(e->d_name, "event", 5)) continue;
    char p[300]; snprintf(p, sizeof p, "/dev/input/%.200s", e->d_name);
    int fd = open(p, O_RDONLY); if (fd < 0) continue;
    unsigned long ev[NBITS(EV_MAX + 1)] = {0}, ab[NBITS(ABS_MAX + 1)] = {0}, pr[NBITS(INPUT_PROP_MAX + 1)] = {0};
    ioctl(fd, EVIOCGBIT(0, sizeof ev), ev);
    int ok = tb(EV_ABS, ev);
    if (ok) { ioctl(fd, EVIOCGBIT(EV_ABS, sizeof ab), ab); ok = tb(ABS_MT_POSITION_X, ab) && tb(ABS_MT_POSITION_Y, ab) && tb(ABS_MT_SLOT, ab); }
    if (ok) { if (ioctl(fd, EVIOCGPROP(sizeof pr), pr) >= 0 && !tb(INPUT_PROP_DIRECT, pr)) ok = 0; }
    if (ok) {
      struct input_absinfo ax; if (ioctl(fd, EVIOCGABS(ABS_MT_POSITION_X), &ax) == 0) {
        int range = ax.maximum - ax.minimum;
        if (range > bestRange) {
          char candidate[96] = "";
          struct input_absinfo slots;
          ioctl(fd, EVIOCGNAME(sizeof candidate), candidate);
          if (strcmp(candidate, "ARGENTUM Touch") != 0 && !ioctl(fd, EVIOCGABS(ABS_MT_SLOT), &slots) && slots.maximum < AT_MAX_SLOTS) {
            bestRange = range; best = 1; snprintf(bp, sizeof bp, "%.127s", p); snprintf(bn, sizeof bn, "%s", candidate);
          }
        }
      }
    }
    close(fd);
  }
  closedir(d);
  if (best < 0) return -1;
  snprintf(path, plen, "%s", bp); snprintf(name, nlen, "%s", bn); return 0;
}

static int open_uinput(void) {
  const char *c[] = {"/dev/uinput", "/dev/input/uinput", "/dev/misc/uinput", NULL};
  for (int i = 0; c[i]; i++) { int fd = open(c[i], O_WRONLY | O_NONBLOCK); if (fd >= 0) return fd; }
  return -1;
}

static int make_virtual(int src, int *ufd) {
  int fd = open_uinput(); if (fd < 0) return -1;
  unsigned long ev[NBITS(EV_MAX + 1)] = {0}, ab[NBITS(ABS_MAX + 1)] = {0}, kb[NBITS(KEY_MAX + 1)] = {0};
  ioctl(src, EVIOCGBIT(0, sizeof ev), ev);
  ioctl(fd, UI_SET_EVBIT, EV_SYN); ioctl(fd, UI_SET_EVBIT, EV_ABS);
  if (tb(EV_KEY, ev)) { ioctl(fd, UI_SET_EVBIT, EV_KEY); ioctl(src, EVIOCGBIT(EV_KEY, sizeof kb), kb); for (int k = 0; k <= KEY_MAX; k++) if (tb(k, kb)) ioctl(fd, UI_SET_KEYBIT, k); }
  ioctl(src, EVIOCGBIT(EV_ABS, sizeof ab), ab);
  struct input_absinfo info[ABS_CNT]; memset(info, 0, sizeof info);
  for (int a = 0; a <= ABS_MAX; a++) if (tb(a, ab)) { ioctl(src, EVIOCGABS(a), &info[a]); ioctl(fd, UI_SET_ABSBIT, a); }
  ioctl(fd, UI_SET_PROPBIT, INPUT_PROP_DIRECT);
  struct uinput_setup us; memset(&us, 0, sizeof us);
  us.id.bustype = BUS_VIRTUAL; us.id.vendor = 0x1A5C; us.id.product = 0x0001; us.id.version = 1;
  snprintf(us.name, UINPUT_MAX_NAME_SIZE, "ARGENTUM Touch");
  if (ioctl(fd, UI_DEV_SETUP, &us) == 0) {
    for (int a = 0; a <= ABS_MAX; a++) if (tb(a, ab)) { struct uinput_abs_setup as; memset(&as, 0, sizeof as); as.code = a; as.absinfo = info[a]; ioctl(fd, UI_ABS_SETUP, &as); }
  } else {                                   /* núcleos antiguos: estructura clásica */
    struct uinput_user_dev ud; memset(&ud, 0, sizeof ud);
    snprintf(ud.name, UINPUT_MAX_NAME_SIZE, "ARGENTUM Touch"); ud.id = us.id;
    for (int a = 0; a <= ABS_MAX; a++) if (tb(a, ab)) { ud.absmin[a] = info[a].minimum; ud.absmax[a] = info[a].maximum; ud.absfuzz[a] = info[a].fuzz; ud.absflat[a] = info[a].flat; }
    if (write(fd, &ud, sizeof ud) != (ssize_t)sizeof ud) { close(fd); return -1; }
  }
  if (ioctl(fd, UI_DEV_CREATE) < 0) { close(fd); return -1; }
  *ufd = fd; return 0;
}

static int read_cfg(const char *path, at_cfg *c) {
  FILE *f = fopen(path, "r"); if (!f) return -1;
  char line[96]; at_cfg n = *c; double v; n.revision = 0;
  while (fgets(line, sizeof line, f)) {
    if (sscanf(line, "enabled=%lf", &v) == 1) n.enabled = v > 0.5;
    else if (sscanf(line, "mx=%lf", &v) == 1) n.mx = v;
    else if (sscanf(line, "my=%lf", &v) == 1) n.my = v;
    else if (sscanf(line, "rot=%lf", &v) == 1) n.rot = v >= 0 && v <= 3 ? (int)v : 0;
    else if (sscanf(line, "zx0=%lf", &v) == 1) n.zx0 = v;
    else if (sscanf(line, "zx1=%lf", &v) == 1) n.zx1 = v;
    else if (sscanf(line, "zy0=%lf", &v) == 1) n.zy0 = v;
    else if (sscanf(line, "zy1=%lf", &v) == 1) n.zy1 = v;
    else if (sscanf(line, "lift=%lf", &v) == 1) n.lift = v;
    else if (sscanf(line, "corner=%lf", &v) == 1) n.corner = v;
    else if (sscanf(line, "smooth=%lf", &v) == 1) n.smooth = v;
    else if (sscanf(line, "rate=%lf", &v) == 1) n.rate = v;
    else if (sscanf(line, "fx=%lf", &v) == 1) n.fx = v;
    else if (sscanf(line, "fy=%lf", &v) == 1) n.fy = v;
    else if (sscanf(line, "focus=%lf", &v) == 1) n.focus = v > .5;
    else if (sscanf(line, "curve=%lf", &v) == 1) n.curve = v >= 0 && v <= 3 ? (int)v : 0;
    else if (sscanf(line, "gesture=%lf", &v) == 1) n.gesture = v >= 0 && v <= 3 ? (int)v : 0;
    else if (sscanf(line, "revision=%lld", &n.revision) == 1) break;
  }
  fclose(f); if (n.revision <= 0) return -1; *c = n; return 0;
}

static double now_s(void) { struct timespec t; clock_gettime(CLOCK_MONOTONIC, &t); return t.tv_sec + t.tv_nsec / 1e9; }

static int write_out(int ufd, const at_ev *o, int n) {
  if (n <= 0) return 0;
  struct input_event buf[AT_MAX_OUT]; memset(buf, 0, sizeof buf);
  if (n > AT_MAX_OUT) n = AT_MAX_OUT;
  for (int i = 0; i < n; i++) { buf[i].type = o[i].type; buf[i].code = o[i].code; buf[i].value = o[i].value; }
  ssize_t w;
  do { w = write(ufd, buf, n * sizeof(struct input_event)); } while (w < 0 && errno == EINTR);
  return w == (ssize_t)(n * sizeof(struct input_event)) ? 0 : -1;
}

int main(int argc, char **argv) {
  if (argc < 3) { fprintf(stderr, "uso: argtouch <config> <heartbeat> [status]\n"); return 2; }
  const char *conf = argv[1], *hb = argv[2]; g_status = argc > 3 ? argv[3] : NULL;
  char stopf[256]; snprintf(stopf, sizeof stopf, "%s.stop", conf);
  signal(SIGTERM, on_sig); signal(SIGINT, on_sig); signal(SIGHUP, on_sig); signal(SIGPIPE, SIG_IGN);
  umask(0077);

  char path[128], name[96] = "";
  if (find_touch(path, sizeof path, name, sizeof name) < 0) { status("error: no encontré la pantalla táctil (¿permiso de shell?)"); return 3; }
  int src = open(path, O_RDONLY | O_NONBLOCK); if (src < 0) { status("error: no pude abrir la pantalla táctil"); return 3; }
  struct input_absinfo ax, ay, at; memset(&at, 0, sizeof at);
  if (ioctl(src, EVIOCGABS(ABS_MT_POSITION_X), &ax) || ioctl(src, EVIOCGABS(ABS_MT_POSITION_Y), &ay)
      || ax.maximum <= ax.minimum || ay.maximum <= ay.minimum) {
    status("error: digitalizador sin coordenadas válidas"); close(src); return 3;
  }
  ioctl(src, EVIOCGABS(ABS_MT_TRACKING_ID), &at);
  at_core core; at_init(&core, ax.minimum, ax.maximum, ay.minimum, ay.maximum, at.maximum);
  at_cfg cfg = core.cfg;
  if (read_cfg(conf, &cfg)) { status("error: configuración incompleta"); close(src); return 3; }
  at_set_cfg(&core, &cfg);

  int ufd = -1;
  if (make_virtual(src, &ufd) < 0) { status("error: no pude crear el dispositivo virtual (¿/dev/uinput sin permiso?)"); close(src); return 4; }
  usleep(300000);
  if (ioctl(src, EVIOCGRAB, 1) < 0) { status("error: no pude tomar la pantalla táctil"); ioctl(ufd, UI_DEV_DESTROY); close(ufd); close(src); return 5; }
  acknowledge(&core);
  const char *fault = NULL;
  at_ev frame[256], out[AT_MAX_OUT]; int fn = 0; time_t cfgm = 0; long cfgn = -1; double lastCheck = 0;
  struct pollfd pf = {src, POLLIN, 0};
  while (!g_stop) {
    int pr = poll(&pf, 1, 100);
    double t = now_s();
    if (t - lastCheck > 0.1) {
      lastCheck = t; struct stat st;
      if (stat(conf, &st) == 0 && (st.st_mtime != cfgm || st.st_mtim.tv_nsec != cfgn)) { cfgm = st.st_mtime; cfgn = st.st_mtim.tv_nsec; cfg = core.cfg;
        if (read_cfg(conf, &cfg)) { fault = "error: configuración rechazada"; break; }
        if (cfg.revision != core.cfg.revision) { at_set_cfg(&core, &cfg); acknowledge(&core); }
      }
      if (access(stopf, F_OK) == 0) break;
      if (stat(hb, &st) != 0 || time(NULL) - st.st_mtime > 12) break;
    }
    if (pr < 0 && errno != EINTR) { fault = "error: desconexión del panel"; break; }
    if (pr <= 0) continue;
    if (pf.revents & (POLLERR | POLLHUP | POLLNVAL)) break;
    struct input_event ev[64]; ssize_t r;
    r = 0;
    while (!g_stop && (r = read(src, ev, sizeof ev)) > 0) {
      int k = (int)(r / sizeof(struct input_event));
      for (int i = 0; i < k; i++) {
        if ((ev[i].type == EV_SYN && ev[i].code == SYN_DROPPED) || fn >= 255) {
          fault = "error: se perdió la sincronización táctil"; g_stop = 1; break;
        }
        frame[fn++] = (at_ev){ev[i].type, ev[i].code, ev[i].value};
        if (ev[i].type == EV_SYN && ev[i].code == SYN_REPORT) {
          core.time_ms = ev[i].time.tv_sec * 1000.0 + ev[i].time.tv_usec / 1000.0;
          int n = at_frame(&core, frame, fn, out, AT_MAX_OUT);
          if (write_out(ufd, out, n)) { fault = "error: escritura táctil interrumpida"; g_stop = 1; break; }
          fn = 0;
        }
      }
    }
    if (r < 0 && errno != EAGAIN && errno != EINTR) break;
  }
  int n = at_release(&core, out, AT_MAX_OUT); write_out(ufd, out, n);
  ioctl(src, EVIOCGRAB, 0); ioctl(ufd, UI_DEV_DESTROY); close(ufd); close(src);
  status(fault ? fault : "stopped");
  return fault ? 6 : 0;
}
