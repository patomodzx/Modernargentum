/* Pruebas del núcleo en el PC: gcc -O1 -o test_core test_core.c argtouch_core.c -lm && ./test_core */
#include "argtouch_core.h"
#include <stdio.h>
#include <string.h>
#include <stdlib.h>
#include <math.h>
static int fails = 0;
#define CHECK(name, cond) do { int ok_ = (cond); printf("%s  %s\n", ok_ ? "PASS" : "FAIL", name); if (!ok_) fails++; } while (0)
typedef struct { at_ev e[64]; int n; } fr;
static void E(fr *f, int t, int c, int v) { f->e[f->n++] = (at_ev){t, c, v}; }
static int find(const at_ev *o, int n, int code, int from) { for (int i = from; i < n; i++) if (o[i].type == EV_ABS && o[i].code == code) return i; return -1; }
static int count(const at_ev *o, int n, int code, int val) { int k = 0; for (int i = 0; i < n; i++) if (o[i].type == EV_ABS && o[i].code == code && o[i].value == val) k++; return k; }

int main(void) {
  at_core c; static at_ev out[AT_MAX_OUT]; int n;
  at_cfg cfg = {6.0, 6.0, 1, 0, 0.5, 1.0, 0.0, 1.0};

  /* 1) toque en la zona derecha: el movimiento se multiplica por 6 */
  at_init(&c, 0, 1079, 0, 2399, 65535); at_set_cfg(&c, &cfg);
  fr f = {0}; E(&f, EV_ABS, ABS_MT_SLOT, 0); E(&f, EV_ABS, ABS_MT_TRACKING_ID, 77); E(&f, EV_ABS, ABS_MT_POSITION_X, 800); E(&f, EV_ABS, ABS_MT_POSITION_Y, 1200); E(&f, EV_SYN, SYN_REPORT, 0);
  n = at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  int ix = find(out, n, ABS_MT_POSITION_X, 0);
  CHECK("toque nuevo en la zona sale en su posición original", ix >= 0 && out[ix].value == 800 && c.slots[0].boost == 1);
  f.n = 0; E(&f, EV_ABS, ABS_MT_POSITION_X, 810); E(&f, EV_SYN, SYN_REPORT, 0);
  n = at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  ix = find(out, n, ABS_MT_POSITION_X, 0);
  CHECK("mover 10 px con x6 produce +60 px (860)", ix >= 0 && out[ix].value == 860);
  CHECK("el eje Y sin cambios no se inventa un movimiento", find(out, n, ABS_MT_POSITION_Y, 0) >= 0 && out[find(out, n, ABS_MT_POSITION_Y, 0)].value == 1200);

  /* 2) joystick fuera de zona: se deja pasar IGUAL */
  f.n = 0; E(&f, EV_ABS, ABS_MT_SLOT, 1); E(&f, EV_ABS, ABS_MT_TRACKING_ID, 78); E(&f, EV_ABS, ABS_MT_POSITION_X, 200); E(&f, EV_ABS, ABS_MT_POSITION_Y, 1500); E(&f, EV_SYN, SYN_REPORT, 0);
  n = at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  CHECK("dedo fuera de la zona (joystick) no se marca", c.slots[1].boost == 0);
  f.n = 0; E(&f, EV_ABS, ABS_MT_SLOT, 1); E(&f, EV_ABS, ABS_MT_POSITION_X, 240); E(&f, EV_SYN, SYN_REPORT, 0);
  n = at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  ix = find(out, n, ABS_MT_POSITION_X, 0);
  CHECK("el joystick pasa 1:1 (240)", ix >= 0 && out[ix].value == 240);

  /* 3) movimiento enorme: se reancla (levanta y vuelve a tocar) y queda dentro de la zona */
  f.n = 0; E(&f, EV_ABS, ABS_MT_SLOT, 0); E(&f, EV_ABS, ABS_MT_POSITION_X, 910); E(&f, EV_SYN, SYN_REPORT, 0);   /* +100 crudo = +600 */
  n = at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  CHECK("al salirse del borde se levanta el dedo virtual", count(out, n, ABS_MT_TRACKING_ID, -1) >= 1);
  int tid_ok = 0; for (int i = 0; i < n; i++) if (out[i].type == EV_ABS && out[i].code == ABS_MT_TRACKING_ID && out[i].value >= 2000) tid_ok = 1;
  CHECK("...y se vuelve a tocar con un identificador nuevo", tid_ok);
  int lastx = -1; for (int i = 0; i < n; i++) if (out[i].type == EV_ABS && out[i].code == ABS_MT_POSITION_X) lastx = out[i].value;
  CHECK("la posición final queda dentro de la zona (540..1079)", lastx >= 540 && lastx <= 1079);

  /* 4) horizontal (rot=1): X pantalla = Y crudo */
  at_init(&c, 0, 1079, 0, 2399, 65535); cfg = (at_cfg){6.0, 2.0, 1, 1, 0.5, 1.0, 0.0, 1.0}; at_set_cfg(&c, &cfg);
  f.n = 0; E(&f, EV_ABS, ABS_MT_SLOT, 0); E(&f, EV_ABS, ABS_MT_TRACKING_ID, 5); E(&f, EV_ABS, ABS_MT_POSITION_X, 500); E(&f, EV_ABS, ABS_MT_POSITION_Y, 2000); E(&f, EV_SYN, SYN_REPORT, 0);
  n = at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  CHECK("en horizontal, la mitad derecha de la pantalla es la parte alta del eje Y crudo", c.slots[0].boost == 1);
  f.n = 0; E(&f, EV_ABS, ABS_MT_POSITION_Y, 2005); E(&f, EV_ABS, ABS_MT_POSITION_X, 504); E(&f, EV_SYN, SYN_REPORT, 0);
  n = at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  int iy = find(out, n, ABS_MT_POSITION_Y, 0); ix = find(out, n, ABS_MT_POSITION_X, 0);
  CHECK("horizontal: +5 crudo en Y usa el multiplicador X de pantalla (x6 → +30)", iy >= 0 && out[iy].value == 2030);
  CHECK("horizontal: +4 crudo en X usa el multiplicador Y de pantalla (x2 → +8)", ix >= 0 && out[ix].value == 508);
  f.n = 0; E(&f, EV_ABS, ABS_MT_POSITION_X, 300); E(&f, EV_ABS, ABS_MT_POSITION_Y, 600); E(&f, EV_SYN, SYN_REPORT, 0);
  /* (toque que empezó en zona sigue en zona aunque el crudo se mueva) */
  n = at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  CHECK("un dedo de la zona sigue escalado hasta que se levanta", c.slots[0].boost == 1);

  /* 5) motor apagado: todo pasa igual */
  at_init(&c, 0, 1079, 0, 2399, 65535); cfg = (at_cfg){50.0, 50.0, 0, 0, 0.5, 1.0, 0.0, 1.0}; at_set_cfg(&c, &cfg);
  f.n = 0; E(&f, EV_ABS, ABS_MT_SLOT, 0); E(&f, EV_ABS, ABS_MT_TRACKING_ID, 9); E(&f, EV_ABS, ABS_MT_POSITION_X, 900); E(&f, EV_ABS, ABS_MT_POSITION_Y, 900); E(&f, EV_SYN, SYN_REPORT, 0);
  at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  f.n = 0; E(&f, EV_ABS, ABS_MT_POSITION_X, 950); E(&f, EV_SYN, SYN_REPORT, 0);
  n = at_frame(&c, f.e, f.n, out, AT_MAX_OUT); ix = find(out, n, ABS_MT_POSITION_X, 0);
  CHECK("desactivado: 950 sale como 950", ix >= 0 && out[ix].value == 950);

  /* 6) límites compartidos por todas las interfaces */
  at_init(&c, 0, 1079, 0, 2399, 65535); cfg = (at_cfg){250.0, 0.001, 1, 0, 0.0, 1.0, 0.0, 1.0}; at_set_cfg(&c, &cfg);
  CHECK("el multiplicador se limita a 8 y a 0.5", c.cfg.mx == 8 && c.cfg.my == 0.5);
  f.n = 0; E(&f, EV_ABS, ABS_MT_SLOT, 0); E(&f, EV_ABS, ABS_MT_TRACKING_ID, 3); E(&f, EV_ABS, ABS_MT_POSITION_X, 540); E(&f, EV_ABS, ABS_MT_POSITION_Y, 1200); E(&f, EV_SYN, SYN_REPORT, 0);
  at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  f.n = 0; E(&f, EV_ABS, ABS_MT_POSITION_X, 1040); E(&f, EV_SYN, SYN_REPORT, 0);   /* +500 × 8 = +4000 */
  n = at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  int okb = 1; for (int i = 0; i < n; i++) if (out[i].type == EV_ABS && out[i].code == ABS_MT_POSITION_X && (out[i].value < 0 || out[i].value > 1079)) okb = 0;
  CHECK("x8 con un movimiento grande nunca sale de la pantalla", okb && n < AT_MAX_OUT);

  /* 7) release */
  n = at_release(&c, out, AT_MAX_OUT);
  CHECK("al salir se levantan los dedos activos", count(out, n, ABS_MT_TRACKING_ID, -1) >= 1);
  /* 8) deltas pequeños, protocolo MT-B sin repetir el slot y doble eje. */
  at_init(&c, 0, 1080, 0, 2400, 65535);
  cfg = (at_cfg){.enabled=1,.mx=1.25,.my=.5,.zx1=1,.zy1=1,.lift=100};
  at_set_cfg(&c, &cfg);
  f.n = 0; E(&f, EV_ABS, ABS_MT_SLOT, 2); E(&f, EV_ABS, ABS_MT_TRACKING_ID, 10);
  E(&f, EV_ABS, ABS_MT_POSITION_X, 540); E(&f, EV_ABS, ABS_MT_POSITION_Y, 1200); E(&f, EV_SYN, SYN_REPORT, 0);
  at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  for (int i=1; i<=20; ++i) {
    f.n=0; E(&f, EV_ABS, ABS_MT_POSITION_X, 540+i); E(&f, EV_ABS, ABS_MT_POSITION_Y, 1200+i); E(&f, EV_SYN, SYN_REPORT, 0);
    c.time_ms += 4; at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  }
  CHECK("20 deltas de 1 a 1.25x se acumulan en 25", c.slots[2].ox == 565);
  CHECK("20 deltas de 1 a 0.5x se acumulan en 10", c.slots[2].oy == 1210);
  CHECK("slot 2 no se convierte en el dedo 0", c.slot == 2 && !c.slots[0].active);
  f.n=0; E(&f, EV_ABS, ABS_MT_POSITION_Y, 1200); E(&f, EV_SYN, SYN_REPORT, 0);
  at_frame(&c, f.e, f.n, out, AT_MAX_OUT);
  CHECK("la elevación solo actúa al subir", c.slots[2].oy == 1190);
  cfg.rot=3; cfg.mx=1.5; cfg.my=2; cfg.focus=1; cfg.fx=.75; cfg.fy=.25; at_set_cfg(&c,&cfg);
  CHECK("ancla girada rot=3", c.cx==270 && c.cy==600);
  f.n=0; E(&f, EV_ABS, ABS_MT_POSITION_X,550); E(&f,EV_ABS,ABS_MT_POSITION_Y,1190); E(&f,EV_SYN,SYN_REPORT,0);
  at_frame(&c,f.e,f.n,out,AT_MAX_OUT);
  CHECK("rot=3 elevar Y no invierte el signo", c.slots[2].ox == 525 && c.slots[2].oy == 1175);
  cfg.rot=1; cfg.lift=50; at_set_cfg(&c,&cfg);
  f.n=0; E(&f, EV_ABS, ABS_MT_POSITION_X,560); E(&f,EV_SYN,SYN_REPORT,0); at_frame(&c,f.e,f.n,out,AT_MAX_OUT);
  CHECK("rot=1 elevar Y amplifica X cruda positiva", c.slots[2].ox == 555);
  cfg.enabled=0; at_set_cfg(&c,&cfg);
  CHECK("cooldown detiene la ganancia inmediatamente", !c.slots[2].boost);
  cfg=(at_cfg){.enabled=1,.mx=NAN,.my=INFINITY,.zx1=1,.zy1=1,.smooth=20,.gesture=11,.curve=-2,.rate=17}; at_set_cfg(&c,&cfg);
  CHECK("configuración no finita e índices inválidos", c.cfg.mx == 1 && c.cfg.my == 1 && c.cfg.gesture == 3 && c.cfg.curve == 0 && c.cfg.rate == 240);
  cfg=(at_cfg){.enabled=1,.mx=1,.my=1,.zx1=1,.zy1=1}; at_set_cfg(&c,&cfg);
  f.n=0; E(&f,EV_ABS,ABS_MT_SLOT,3); E(&f,EV_ABS,ABS_MT_TRACKING_ID,11); E(&f,EV_ABS,ABS_MT_POSITION_X,1); E(&f,EV_ABS,ABS_MT_POSITION_Y,2); E(&f,EV_SYN,SYN_REPORT,0);
  at_frame(&c,f.e,f.n,out,AT_MAX_OUT);
  CHECK("línea nativa incluso en los bordes", !c.slots[3].boost);
  cfg.zx0=.9; cfg.zx1=.1; at_set_cfg(&c,&cfg);
  CHECK("partición invertida desactiva el motor", !c.cfg.enabled);
  printf(fails ? "\n%d prueba(s) fallaron\n" : "\nTodas las pruebas del motor táctil pasaron.\n", fails);
  return fails ? 1 : 0;
}
