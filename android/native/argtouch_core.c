#include "argtouch_core.h"
#include <string.h>
#include <math.h>
#include "response.h"

#define SYNR ((at_ev){EV_SYN, SYN_REPORT, 0})

static int clampi(int v, int lo, int hi) { return v < lo ? lo : (v > hi ? hi : v); }

/* punto de pantalla (fracciones 0..1) → crudo */
static void s2r(const at_core *c, double fx, double fy, double *rx, double *ry) {
  double W = c->maxx - c->minx, H = c->maxy - c->miny;
  switch (c->cfg.rot) {
    case 1: *rx = c->minx + (1.0 - fy) * W; *ry = c->miny + fx * H; break;          /* screen_x=raw_y, screen_y=W-raw_x */
    case 2: *rx = c->minx + (1.0 - fx) * W; *ry = c->miny + (1.0 - fy) * H; break;
    case 3: *rx = c->minx + fy * W; *ry = c->miny + (1.0 - fx) * H; break;          /* screen_x=H-raw_y, screen_y=raw_x */
    default: *rx = c->minx + fx * W; *ry = c->miny + fy * H;
  }
}

static void recompute_zone(at_core *c) {
  double ax, ay, bx, by;
  s2r(c, c->cfg.zx0, c->cfg.zy0, &ax, &ay);
  s2r(c, c->cfg.zx1, c->cfg.zy1, &bx, &by);
  int x0 = (int)fmin(ax, bx), x1 = (int)fmax(ax, bx), y0 = (int)fmin(ay, by), y1 = (int)fmax(ay, by);
  c->rzx0 = x0; c->rzx1 = x1; c->rzy0 = y0; c->rzy1 = y1;
  c->cx = (x0 + x1) / 2; c->cy = (y0 + y1) / 2;
  if (c->cfg.focus) {
    s2r(c, c->cfg.fx, c->cfg.fy, &ax, &ay);
    c->cx = clampi((int)ax, x0 + (x1-x0)/8, x1 - (x1-x0)/8);
    c->cy = clampi((int)ay, y0 + (y1-y0)/8, y1 - (y1-y0)/8);
  }
}

void at_init(at_core *c, int minx, int maxx, int miny, int maxy, int maxTid) {
  memset(c, 0, sizeof *c);
  c->minx = minx; c->maxx = maxx; c->miny = miny; c->maxy = maxy; c->maxTid = maxTid > 16 ? maxTid : 65535;
  c->nextTid = 2000;
  c->cfg = (at_cfg){.mx=1, .my=1, .zx0=.5, .zx1=1, .zy1=1, .rate=240};
  recompute_zone(c);
}

void at_set_cfg(at_core *c, const at_cfg *cfg) {
  c->cfg = *cfg;
  at_cfg *q = &c->cfg;
  q->mx = range(q->mx,.5,8,1); q->my = range(q->my,.5,8,1);
  q->rot = clampi(q->rot,0,3);
  q->curve = clampi(q->curve,0,3); q->gesture = clampi(q->gesture,0,3);
  q->lift = range(q->lift,0,100,0); q->corner = range(q->corner,0,100,0);
  q->smooth = range(q->smooth,0,4,0);
  if (q->rate != 240 && q->rate != 360 && q->rate != 480 && q->rate != 720) q->rate = 240;
  q->zx0 = range(q->zx0,0,1,.5); q->zx1 = range(q->zx1,0,1,1);
  q->zy0 = range(q->zy0,0,1,0); q->zy1 = range(q->zy1,0,1,1);
  if (q->zx1 < q->zx0 + .01 || q->zy1 < q->zy0 + .01) q->enabled = 0;
  q->fx = range(q->fx,0,1,.5); q->fy = range(q->fy,0,1,.5);
  if (!q->enabled || neutral(q)) {
    for (int j=0; j<AT_MAX_SLOTS; ++j) c->slots[j].boost = 0;
  }
  recompute_zone(c);
}

static int inzone(const at_core *c, int x, int y) { return x >= c->rzx0 && x <= c->rzx1 && y >= c->rzy0 && y <= c->rzy1; }

static int put(at_ev *out, int n, int max, uint16_t t, uint16_t code, int32_t v) {
  if (n < max) { out[n].type = t; out[n].code = code; out[n].value = v; }
  return n + 1;
}

/* emite posición de un dedo virtual (con los ejes extra que conocemos) */
static int emit_pos(at_core *c, at_slot *s, int idx, int x, int y, at_ev *out, int n, int max) {
  n = put(out, n, max, EV_ABS, ABS_MT_SLOT, idx);
  n = put(out, n, max, EV_ABS, ABS_MT_POSITION_X, x);
  n = put(out, n, max, EV_ABS, ABS_MT_POSITION_Y, y);
  (void)c; (void)s;
  return n;
}

int at_frame(at_core *c, const at_ev *in, int n, at_ev *out, int outmax) {
  int cur = c->slot, o = 0, i;
  int start[AT_MAX_SLOTS] = {0}, hasx[AT_MAX_SLOTS] = {0}, hasy[AT_MAX_SLOTS] = {0}, nrx[AT_MAX_SLOTS] = {0}, nry[AT_MAX_SLOTS] = {0}, moved[AT_MAX_SLOTS] = {0};


  /* pasada 1: qué cambió */
  for (i = 0; i < n; i++) {
    if (in[i].type != EV_ABS) continue;
    int v = in[i].value;
    switch (in[i].code) {
      case ABS_MT_SLOT: cur = clampi(v, 0, AT_MAX_SLOTS - 1); break;
      case ABS_MT_TRACKING_ID:
        if (v >= 0) { c->slots[cur].active = 1; c->slots[cur].tid = v; c->slots[cur].boost = 0; start[cur] = 1; }
        else { c->slots[cur].active = 0; }
        break;
      case ABS_MT_POSITION_X: nrx[cur] = v; hasx[cur] = 1; break;
      case ABS_MT_POSITION_Y: nry[cur] = v; hasy[cur] = 1; break;
      case ABS_MT_TOUCH_MAJOR: c->slots[cur].touchMajor = v; c->slots[cur].hasMajor = 1; break;
      case ABS_MT_PRESSURE: c->slots[cur].pressure = v; c->slots[cur].hasPressure = 1; break;
      case ABS_MT_WIDTH_MAJOR: c->slots[cur].widthMajor = v; c->slots[cur].hasWidth = 1; break;
      case ABS_MT_TOUCH_MINOR: c->slots[cur].touchMinor = v; c->slots[cur].hasMinor = 1; break;
    }
  }
  /* decidir y acumular */
  for (i = 0; i < AT_MAX_SLOTS; i++) {
    at_slot *s = &c->slots[i];
    if (start[i]) {
      int px = hasx[i] ? nrx[i] : s->rx, py = hasy[i] ? nry[i] : s->ry;
      s->rx = px; s->ry = py; s->ox = px; s->oy = py; s->outTid = s->tid;
      s->boost = c->cfg.enabled && !neutral(&c->cfg) && inzone(c, px, py);
      s->time_ms = c->time_ms;
      s->fracx = s->fracy = s->vx = s->vy = 0;
      continue;
    }
    if (s->active && s->boost && (hasx[i] || hasy[i])) {
      motion(c, s, hasx[i] ? (double)nrx[i] - s->rx : 0, hasy[i] ? (double)nry[i] - s->ry : 0);
      moved[i] = 1;
    }
    if (hasx[i]) s->rx = nrx[i];
    if (hasy[i]) s->ry = nry[i];
  }
  /* Linux MT-B conserva el slot hasta que llegue otro ABS_MT_SLOT. */
  cur = c->slot;
  for (i = 0; i < n; i++) {
    const at_ev *e = &in[i];
    if (e->type == EV_SYN && e->code == SYN_REPORT) {
      int k, emitted = cur;
      for (k = 0; k < AT_MAX_SLOTS; k++) {
        at_slot *s = &c->slots[k];
        if (!(s->active && s->boost && moved[k])) continue;
        emitted = k;
        int mw = (c->rzx1 - c->rzx0) * 6 / 100, mh = (c->rzy1 - c->rzy0) * 6 / 100;   /* margen 6 % */
        int ix0 = c->rzx0 + mw, ix1 = c->rzx1 - mw, iy0 = c->rzy0 + mh, iy1 = c->rzy1 - mh;
        int guard = 0;
        while ((s->ox < ix0 || s->ox > ix1 || s->oy < iy0 || s->oy > iy1) && guard++ < 48 && o + (AT_MAX_SLOTS-k)*3 + 22 < outmax) {
          int bx = clampi(s->ox, ix0, ix1), by = clampi(s->oy, iy0, iy1);
          int remx = s->ox - bx, remy = s->oy - by;
          o = emit_pos(c, s, k, bx, by, out, o, outmax); o = put(out, o, outmax, EV_SYN, SYN_REPORT, 0);
          o = put(out, o, outmax, EV_ABS, ABS_MT_SLOT, k); o = put(out, o, outmax, EV_ABS, ABS_MT_TRACKING_ID, -1); o = put(out, o, outmax, EV_SYN, SYN_REPORT, 0);
          s->outTid = c->nextTid; c->nextTid = (c->nextTid + 1) % c->maxTid; if (c->nextTid < 2000) c->nextTid = 2000;
          o = put(out, o, outmax, EV_ABS, ABS_MT_SLOT, k); o = put(out, o, outmax, EV_ABS, ABS_MT_TRACKING_ID, s->outTid);
          if (s->hasMajor) o = put(out, o, outmax, EV_ABS, ABS_MT_TOUCH_MAJOR, s->touchMajor);
          if (s->hasPressure) o = put(out, o, outmax, EV_ABS, ABS_MT_PRESSURE, s->pressure);
          if (s->hasWidth) o = put(out, o, outmax, EV_ABS, ABS_MT_WIDTH_MAJOR, s->widthMajor);
          if (s->hasMinor) o = put(out, o, outmax, EV_ABS, ABS_MT_TOUCH_MINOR, s->touchMinor);
          s->ox = c->cx + remx; s->oy = c->cy + remy;
          o = emit_pos(c, s, k, c->cx, c->cy, out, o, outmax); o = put(out, o, outmax, EV_SYN, SYN_REPORT, 0);
        }
        s->ox = clampi(s->ox, ix0, ix1); s->oy = clampi(s->oy, iy0, iy1);
        o = emit_pos(c, s, k, s->ox, s->oy, out, o, outmax);
      }
      if (emitted != cur) o = put(out, o, outmax, EV_ABS, ABS_MT_SLOT, cur);
      c->slot = cur;
      o = put(out, o, outmax, EV_SYN, SYN_REPORT, 0);
      continue;
    }
    if (e->type == EV_ABS) {
      if (e->code == ABS_MT_SLOT) cur = clampi(e->value, 0, AT_MAX_SLOTS - 1);
      at_slot *s = &c->slots[cur];
      if ((e->code == ABS_MT_POSITION_X || e->code == ABS_MT_POSITION_Y) && s->active && s->boost && !start[cur]) continue; /* lo sustituimos */
      if (e->code == ABS_MT_TRACKING_ID && e->value < 0) { s->boost = 0; }
    }
    o = put(out, o, outmax, e->type, e->code, e->value);
  }
  return o > outmax ? outmax : o;
}

int at_release(at_core *c, at_ev *out, int outmax) {
  int o = 0, k;
  for (k = 0; k < AT_MAX_SLOTS; k++) {
    if (c->slots[k].active) {
      o = put(out, o, outmax, EV_ABS, ABS_MT_SLOT, k); o = put(out, o, outmax, EV_ABS, ABS_MT_TRACKING_ID, -1);
      c->slots[k].active = 0; c->slots[k].boost = 0;
    }
  }
  if (o) o = put(out, o, outmax, EV_SYN, SYN_REPORT, 0);
  return o > outmax ? outmax : o;
}
