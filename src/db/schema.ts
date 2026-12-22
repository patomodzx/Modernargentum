import {
  boolean,
  integer,
  jsonb,
  pgTable,
  real,
  text,
  timestamp,
} from "drizzle-orm/pg-core";

export const games = pgTable("games", {
  id: text("id").primaryKey(),
  name: text("name").notNull(),
  packageName: text("package_name").notNull(),
  genre: text("genre").notNull(),
  color: text("color").notNull().default("#7c3aed"),
  image: text("image"),
  custom: boolean("custom").notNull().default(false),
});

export const gameConfigs = pgTable("game_configs", {
  gameId: text("game_id").primaryKey(),
  fluidity: text("fluidity").notNull().default("off"),
  aiMode: text("ai_mode").notNull().default("off"),
  plugins: jsonb("plugins").$type<string[]>().notNull().default([]),
  dpi: integer("dpi").notNull().default(0),
  renderer: text("renderer").notNull().default("default"),
  fpsCap: integer("fps_cap").notNull().default(0),
  mode: text("mode").notNull().default("auto"),
  genreProfile: text("genre_profile").notNull().default("auto"),
  profilePack: jsonb("profile_pack").$type<string[]>().notNull().default([]),
  fixedRes: boolean("fixed_res").notNull().default(true),
  resScale: integer("res_scale").notNull().default(80),
  updatedAt: timestamp("updated_at").notNull().defaultNow(),
});

export const sessions = pgTable("sessions", {
  id: text("id").primaryKey(),
  gameId: text("game_id").notNull(),
  fluidity: text("fluidity").notNull(),
  aiMode: text("ai_mode").notNull(),
  tweak: text("tweak"),
  avgFps: real("avg_fps").notNull(),
  low1: real("low_1").notNull(),
  jank: integer("jank").notNull(),
  durationSec: integer("duration_sec").notNull(),
  score: integer("score").notNull().default(0),
  heat: real("heat").notNull().default(0),
  createdAt: timestamp("created_at").notNull().defaultNow(),
});

export const deviceState = pgTable("device_state", {
  id: text("id").primaryKey(),
  shizuku: text("shizuku").notNull().default("off"),
  shizukuAllowed: boolean("shizuku_allowed").notNull().default(false),
  adb: text("adb").notNull().default("off"),
  pairCode: text("pair_code"),
  profile: text("profile").notNull().default("custom"),
  autoDetect: boolean("auto_detect").notNull().default(true),
  tweaks: jsonb("tweaks").$type<Record<string, boolean>>().notNull().default({}),
  favorites: jsonb("favorites").$type<string[]>().notNull().default([]),
  updatedAt: timestamp("updated_at").notNull().defaultNow(),
});

export const modules = pgTable("modules", {
  id: text("id").primaryKey(),
  enabled: boolean("enabled").notNull().default(false),
});

export const notifications = pgTable("notifications", {
  id: text("id").primaryKey(),
  title: text("title").notNull(),
  body: text("body").notNull(),
  kind: text("kind").notNull().default("info"),
  read: boolean("read").notNull().default(false),
  createdAt: timestamp("created_at").notNull().defaultNow(),
});

export const aiMemory = pgTable("ai_memory", {
  gameId: text("game_id").primaryKey(),
  best: jsonb("best").$type<Record<string, string | number>>().notNull().default({}),
  bestScore: real("best_score").notNull().default(0),
  attempts: integer("attempts").notNull().default(0),
  note: text("note").notNull().default(""),
  updatedAt: timestamp("updated_at").notNull().defaultNow(),
});

export type GameConfig = typeof gameConfigs.$inferSelect;
export type DeviceState = typeof deviceState.$inferSelect;
export type AiMemory = typeof aiMemory.$inferSelect;
export type AppNotification = typeof notifications.$inferSelect;
export type ModuleState = typeof modules.$inferSelect;
export type SessionRow = typeof sessions.$inferSelect;
export type GameRow = typeof games.$inferSelect;

export const hugoState = pgTable("hugo_state", {
  id: text("id").primaryKey(),
  monitoring: boolean("monitoring").notNull().default(true),
  lastFps: real("last_fps").notNull().default(0),
  lastAction: text("last_action").notNull().default(""),
  updatedAt: timestamp("updated_at").notNull().defaultNow(),
});

export const hugoEvents = pgTable("hugo_events", {
  id: text("id").primaryKey(),
  kind: text("kind").notNull().default("tune"),
  title: text("title").notNull(),
  body: text("body").notNull(),
  createdAt: timestamp("created_at").notNull().defaultNow(),
});
