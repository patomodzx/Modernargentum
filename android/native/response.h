/* ARGENTUM 1.2 · PatoModzX / Team ModzX. Transformación de deltas, sin E/S. */
#ifndef ARG_RESPONSE_H
#define ARG_RESPONSE_H
#include <math.h>
#include "argtouch_core.h"

static inline double range(double x, double lo, double hi, double def) {
    return isfinite(x) ? fmin(hi, fmax(lo, x)) : def;
}

static inline int neutral(const at_cfg *cfg) {
    return cfg->mx == 1 && cfg->my == 1 && !cfg->lift && !cfg->corner &&
           !cfg->gesture && !cfg->curve && !cfg->smooth;
}

/* La matemática se mantiene alineada con src/lib/profile.ts:transform.
 * No se simulan muestras. El intervalo de referencia solo ajusta el EMA.
 * La elevación depende de Y en pantalla, no del signo del eje crudo. */
static inline void motion(at_core *c, at_slot *s, double rx, double ry) {
    const at_cfg *cfg = &c->cfg;
    const int r = cfg->rot;
    const double dx = r == 1 ? ry : r == 2 ? -rx : r == 3 ? -ry : rx;
    const double dy = r == 1 ? -rx : r == 2 ? -ry : r == 3 ? rx : ry;
    const double h = r & 1 ? c->maxx - c->minx : c->maxy - c->miny;
    const double elapsed = c->time_ms - s->time_ms;
    const double dt = range(elapsed > 0 ? elapsed : 4.0, .5, 40, 4);
    s->time_ms = c->time_ms;
    const double v = fmin(1., hypot(dx,dy) * 450 / (fmax(h, 1) * dt));
    const double tau = cfg->smooth * 1000 / cfg->rate;
    const double k = tau && dt < 39 ? 1 - exp(-dt/tau) : 1;
    const double curve[] = {1, .9 + .6*v*v, .62 + .42*v, .74 + .6*v};
    const double gesture[] = {1, 1 + .38*v, v > .65 ? 1.55 : .9, 1};
    const double ax = fabs(dx), ay = fabs(dy);
    const double corner = 1 + cfg->corner/100 * fmin(ax,ay)/fmax(1, fmax(ax,ay));
    const double gain = curve[cfg->curve] * gesture[cfg->gesture] * corner;
    const double gx = cfg->gesture == 3 ? .32 : (cfg->curve == 3 && ax < ay*.35 ? .65 : 1);
    const double gy = (dy < 0 ? 1 + cfg->lift/100 : 1) * (cfg->curve == 3 && ay < ax*.35 ? .65 : 1);
    s->vx += k * (dx * range(gain*cfg->mx*gx, .1, 8, 1) - s->vx);
    s->vy += k * (dy * range(gain*cfg->my*gy, .1, 8, 1) - s->vy);
    s->fracx += r == 1 ? -s->vy : r == 2 ? -s->vx : r == 3 ? s->vy : s->vx;
    s->fracy += r == 1 ? s->vx : r == 2 ? -s->vy : r == 3 ? -s->vx : s->vy;
    const int x = (int)lround(s->fracx), y = (int)lround(s->fracy);
    s->fracx -= x; s->fracy -= y;
    s->ox += x; s->oy += y;
}
#endif
