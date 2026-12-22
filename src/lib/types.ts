import type { AiMemory, AppNotification, DeviceState, GameConfig, SessionRow } from "@/db/schema";

export type GameConfigData = Omit<GameConfig, "updatedAt"> & { updatedAt: string };
export type DeviceData = Omit<DeviceState, "updatedAt"> & { updatedAt: string };
export type NotifData = Omit<AppNotification, "createdAt"> & { createdAt: string };
export type MemoryData = Omit<AiMemory, "updatedAt"> & { updatedAt: string };
export type SessionData = Omit<SessionRow, "createdAt"> & { createdAt: string };
export type ModuleData = { id: string; enabled: boolean };
export type StatsData = { avgFps: number; low1: number; jank: number; count: number } | null;

export type GameCardData = {
  id: string;
  name: string;
  packageName: string;
  genre: string;
  color: string;
  image: string | null;
  custom: boolean;
  config: GameConfigData | null;
  stats: { avg: number; n: number } | null;
  memory: MemoryData | null;
};

export type GameMeta = { id: string; name: string; packageName: string; genre: string; color: string; image: string | null; custom: boolean };
