import { z } from 'zod';
import { performanceDefaults, powerSchema } from './performance.ts';

export const gameSchema = z.strictObject({
  name: z.string().trim().min(1).max(44).regex(/^[\p{L}\p{N} .:+_()'’!&—-]+$/u),
  pkg: z.string().max(142).regex(/^[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+$/),
});
export type Game = z.infer<typeof gameSchema>;
// A portable sandbox profile, not an application id to launch or detect.
export const general: Game = { name: 'Perfil general', pkg: 'argentum.profile.general' };
export const games: Game[] = [general];
export const catalog: Game[] = [
  { name: 'Brawl Stars', pkg: 'com.supercell.brawlstars' },
  { name: 'Call of Duty Mobile', pkg: 'com.activision.callofduty.shooter' },
  { name: 'Clash of Clans', pkg: 'com.supercell.clashofclans' },
  { name: 'Clash Royale', pkg: 'com.supercell.clashroyale' },
  { name: 'Genshin Impact', pkg: 'com.miHoYo.GenshinImpact' },
  { name: 'Minecraft', pkg: 'com.mojang.minecraftpe' },
  { name: 'Mobile Legends', pkg: 'com.mobile.legends' },
  { name: 'Pokémon GO', pkg: 'com.nianticlabs.pokemongo' },
  { name: 'PUBG Mobile', pkg: 'com.tencent.ig' },
  { name: 'Roblox', pkg: 'com.roblox.client' },
  { name: 'Stumble Guys', pkg: 'com.kitkagames.fallbuddies' },
  { name: 'Subway Surfers', pkg: 'com.kiloo.subwaysurf' },
  { name: 'Wild Rift', pkg: 'com.riotgames.wildrift' },
  { name: 'Free Fire', pkg: 'com.dts.freefireth' },
  { name: 'Free Fire MAX', pkg: 'com.dts.freefiremax' },
];
export function filterCatalog(query: string, source: Game[] = catalog) {
  const normalize = (v: string) => v.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().replace(/[^\p{L}\p{N}]/gu, '');
  const q = normalize(query);
  return source.filter(g => !q || normalize(g.name).includes(q) || normalize(g.pkg).includes(q) || normalize(g.name.split(/\s+/).map(w=>w[0]).join('')).startsWith(q));
}

export const rates = [240, 360, 480, 720] as const;
export const curves = ['Lineal 1:1', 'Rampa cinética', 'Precisión', 'Aim Vector'] as const;
export const gestures = ['Equilibrado', 'Quick Swipe', 'Snap Flick', 'Vertical Lock'] as const;
export const filters = ['Sin suavizar', 'Agresivo', 'Calmante', 'Equilibrado', 'Liso'] as const;
export const zones = ['Toda la pantalla', 'Derecha', 'Izquierda', 'Personalizada'] as const;
export const anchors = ['Apex', 'Mid', 'Center', 'Manual'] as const;
export const widths = ['Zona', 'Angosto', 'Medio', 'Ancho'] as const;
export const presetLabels = [
  ['Smooth Glide', 'Deslizamiento suave y estable'],
  ['Hybrid All-Rounder', 'Equilibrio entre control y velocidad'],
  ['Quick Flick Control', 'Barridos cortos y rápidos'],
  ['Precision Vertical', 'Mayor control al elevar la mira'],
] as const;

const point = z.number().finite().min(0).max(1);
const percent = z.number().int().min(0).max(100);
const axis = z.number().finite().min(0.5).max(8);
export const inputKey = z.string().regex(/^(?:[A-Z0-9]|Space|Shift|Enter|Tab|↑|→|↓|←|Ctrl|Alt)$/);
export const bindingSchema = z.strictObject({
  key: inputKey,
  label: z.string().trim().min(1).max(24).regex(/^[\p{L}\p{N} _.+()/-]+$/u),
  x: point, y: point,
});
export type Binding = z.infer<typeof bindingSchema>;
export const profileSchema = z.strictObject({
  enabled: z.boolean(), mx: axis, my: axis, linked: z.boolean(), locked: z.boolean(), lift: percent,
  curve: z.enum(curves), gesture: z.enum(gestures), corner: percent,
  rate: z.literal(rates), adaptive: z.boolean(), filter: z.enum(filters), thermal: z.boolean(),
  zone: z.enum(zones), zx0: point, zx1: point, zy0: point, zy1: point,
  focus: z.boolean(), anchor: z.enum(anchors), width: z.enum(widths), spread: percent, fx: point, fy: point,
  keys: z.array(bindingSchema).max(12),
  performance: powerSchema.default(performanceDefaults),
}).refine(p => !p.linked || p.mx === p.my, 'Los ejes vinculados deben coincidir')
  .refine(p => p.zx1 - p.zx0 >= 0.09999 && p.zy1 - p.zy0 >= 0.09999, 'La zona debe ocupar al menos el 10 % por eje')
  .refine(p => new Set(p.keys.map(k => k.key)).size === p.keys.length, 'Hay teclas repetidas');
export type Profile = z.infer<typeof profileSchema>;
export const portable = z.strictObject({ format: z.literal('argentum/1'), game: gameSchema, config: profileSchema });
export const stored = z.strictObject({ game: gameSchema, config: profileSchema, revision: z.number().int().nonnegative(), canRollback: z.boolean() });
export type Saved = z.infer<typeof stored>;
export const mutationSchema = z.discriminatedUnion('action', [
  z.strictObject({ action: z.literal('save'), game: gameSchema, config: profileSchema, revision: z.number().int().min(0).max(2147483646) }),
  z.strictObject({ action: z.literal('rollback'), game: gameSchema, revision: z.number().int().min(1).max(2147483646) }),
]);
export type Mutation = z.infer<typeof mutationSchema>;
export const defaultKeys: Binding[] = [
  { key: 'W', label: 'Avanzar', x: .18, y: .53 }, { key: 'A', label: 'Izquierda', x: .10, y: .68 },
  { key: 'S', label: 'Retroceder', x: .18, y: .68 }, { key: 'D', label: 'Derecha', x: .26, y: .68 },
  { key: 'F', label: 'Interactuar', x: .72, y: .53 }, { key: 'R', label: 'Recargar', x: .85, y: .35 },
  { key: 'Space', label: 'Saltar', x: .82, y: .73 },
];
export const presets: Partial<Profile>[] = [
  { mx: 1.15, my: 1.25, lift: 12, curve: curves[0], gesture: gestures[0], filter: filters[4], corner: 10 },
  { mx: 1.65, my: 2.1, lift: 40, curve: curves[1], gesture: gestures[0], filter: filters[3], corner: 25 },
  { mx: 2.65, my: 2.45, lift: 55, curve: curves[1], gesture: gestures[2], filter: filters[0], corner: 50 },
  { mx: 1.2, my: 2.35, lift: 70, curve: curves[2], gesture: gestures[3], filter: filters[2], corner: 0 },
];
export const baseline: Profile = {
  performance: performanceDefaults,
  enabled: false, mx: 1, my: 1, linked: false, locked: false, lift: 0,
  curve: curves[0], gesture: gestures[0], corner: 0, rate: 240, adaptive: false, filter: filters[0], thermal: true,
  zone: zones[1], zx0: .5, zx1: 1, zy0: 0, zy1: 1,
  focus: false, anchor: anchors[2], width: widths[0], spread: 50, fx: .5, fy: .5, keys: defaultKeys,
};
export const defaultProfile: Profile = { ...baseline, enabled: true, ...presets[1] };
export function fresh(game: Game): Saved {
  return { game, config: { ...defaultProfile }, revision: 0, canRollback: false };
}
export function selectedPreset(p: Profile) {
  return presets.findIndex(item => Object.entries(item).every(([key, value]) => p[key as keyof Profile] === value));
}
export function applyPreset(p: Profile, index: number): Profile {
  return { ...p, ...presets[index], linked: false, enabled: true };
}
export function limit(n: number, min = 0, max = 1) { return Math.min(max, Math.max(min, n)); }
export function suggestedRate(hz: number) {
  return hz < 75 ? 240 : hz < 105 ? 360 : hz < 132 ? 480 : 720;
}
export function region(p: Profile) {
  const [x0, x1, y0, y1] = p.zone === zones[1] ? [.5, 1, 0, 1] : p.zone === zones[2] ? [0, .5, 0, 1]
    : p.zone === zones[3] ? [p.zx0, p.zx1, p.zy0, p.zy1] : [0, 1, 0, 1];
  const scale = [1, .3, .55, .8][widths.indexOf(p.width)];
  const fx = p.focus && p.anchor === anchors[3] ? limit(p.fx, .12, .88) : .5;
  const fy = p.focus ? limit([.25, .37, .5, p.fy][anchors.indexOf(p.anchor)], .12, .88) : .5;
  const w = p.focus ? scale / 2 : .5;
  const h = p.focus ? .12 + .38 * p.spread / 100 : .5;
  return {
    x0: x0 + Math.max(0, fx - w) * (x1 - x0), x1: x0 + Math.min(1, fx + w) * (x1 - x0),
    y0: y0 + Math.max(0, fy - h) * (y1 - y0), y1: y0 + Math.min(1, fy + h) * (y1 - y0),
    x: x0 + fx * (x1 - x0), y: y0 + fy * (y1 - y0),
  };
}

// Same transfer function as android/native/argtouch_core.c. The rate is a
// filter time base, not a claim about the physical digitizer's sample rate.
export function transform(p: Profile, dx: number, dy: number, dt: number, height: number, hz: number, last: [number, number]) {
  if (!p.enabled) return [dx, dy] as const;
  dt = limit(dt, .5, 40);
  const v = limit(Math.hypot(dx, dy) * 450 / (Math.max(1, height) * dt));
  const rate = p.adaptive ? suggestedRate(hz) : p.rate;
  const tau = [0, 3.6, 1.8, 1, 2.6][filters.indexOf(p.filter)] * 1000 / rate;
  const k = tau && dt < 39 ? 1 - Math.exp(-dt / tau) : 1;
  const curve = [1, .9 + .6 * v * v, .62 + .42 * v, .74 + .6 * v][curves.indexOf(p.curve)];
  const gesture = [1, 1 + .38 * v, v > .65 ? 1.55 : .9, 1][gestures.indexOf(p.gesture)];
  const corner = 1 + (p.corner / 100) * Math.min(Math.abs(dx), Math.abs(dy)) / Math.max(1, Math.abs(dx), Math.abs(dy));
  const gain = curve * gesture * corner;
  const gx = p.gesture === gestures[3] ? .32 : p.curve === curves[3] && Math.abs(dx) < Math.abs(dy) * .35 ? .65 : 1;
  const gy = (dy < 0 ? 1 + p.lift / 100 : 1) * (p.curve === curves[3] && Math.abs(dy) < Math.abs(dx) * .35 ? .65 : 1);
  last[0] += k * (dx * limit(gain * p.mx * gx, .1, 8) - last[0]);
  last[1] += k * (dy * limit(gain * p.my * gy, .1, 8) - last[1]);
  return last;
}
