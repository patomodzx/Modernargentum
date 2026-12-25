/* ARGENTUM touch engine — núcleo puro (sin E/S): escala el movimiento de los dedos de una zona.
 * © PatoModzX · Team ModzX. Se prueba en el PC (test_core.c) y se enlaza en argtouch.c. */
#ifndef ARGTOUCH_CORE_H
#define ARGTOUCH_CORE_H
#include <stdint.h>
#include <linux/input.h>

#define AT_MAX_SLOTS 16
#define AT_MAX_OUT 512

typedef struct {
  double mx, my; int enabled, rot; double zx0, zx1, zy0, zy1;
  double lift, corner, smooth, rate;
  int curve, gesture, focus;
  double fx, fy;
  long long revision;
} at_cfg;  /* zona en fracciones de PANTALLA */

typedef struct {
  int active, boost, tid;
  int rx, ry, ox, oy;          /* crudo y salida */
  int touchMajor, pressure, widthMajor, touchMinor;
  int hasMajor, hasPressure, hasWidth, hasMinor;
  int outTid;
  double time_ms, vx, vy, fracx, fracy;
} at_slot;

typedef struct {
  at_cfg cfg;
  int minx, maxx, miny, maxy, maxTid;
  at_slot slots[AT_MAX_SLOTS];
  int nextTid;
  int rzx0, rzx1, rzy0, rzy1;  /* zona en coordenadas crudas */
  int cx, cy, slot;
  double time_ms;
} at_core;

typedef struct { uint16_t type, code; int32_t value; } at_ev;

void at_init(at_core *c, int minx, int maxx, int miny, int maxy, int maxTid);
void at_set_cfg(at_core *c, const at_cfg *cfg);
/* Procesa UN cuadro (eventos hasta SYN_REPORT incluido). Devuelve cuántos eventos escribió en out. */
int at_frame(at_core *c, const at_ev *in, int n, at_ev *out, int outmax);
/* Levanta todos los dedos virtuales de zona (al salir). */
int at_release(at_core *c, at_ev *out, int outmax);
#endif
