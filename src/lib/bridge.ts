/**
 * Puente nativo ARGENTUM (Android WebView).
 * Cuando la app corre dentro de la APK, window.Argentum existe y
 * los comandos se ejecutan de verdad vía Shizuku. En web, se simulan.
 */

export interface ArgentumBridge {
  exec: (cmd: string) => string;
  isReady: () => boolean;
  connectionMode: () => string;
  requestShizuku: () => void;
  openShizuku: () => void;
  openDevOptions: () => void;
  startPairing: () => void;
  reconnectAdb: () => void;
  applyFeature: (id: string, enabled: boolean) => string;
  installedGames: () => string; // JSON: ["com.dts.freefireth", ...]
  launchPackage: (pkg: string) => boolean;
  restoreDisplay: () => string;
  deviceInfo(): string; // JSON: {gpu, model, android, cores, ram, res, hz}
  startBubble: () => void;
  record: () => void;
  screenshot: () => void;
}

declare global {
  interface Window {
    Argentum?: ArgentumBridge;
  }
}

export const native = {
  available: typeof window !== "undefined" && !!window.Argentum,

  exec(cmd: string): string {
    try {
      return window.Argentum?.exec(cmd) ?? "";
    } catch {
      return "";
    }
  },

  isReady(): boolean {
    try {
      return window.Argentum?.isReady() ?? false;
    } catch {
      return false;
    }
  },

  requestShizuku() {
    try {
      window.Argentum?.requestShizuku();
    } catch {
      /* noop */
    }
  },

  connectionMode(): string {
    try { return window.Argentum?.connectionMode() ?? ""; } catch { return ""; }
  },

  openShizuku() {
    try {
      window.Argentum?.openShizuku();
    } catch {
      /* noop */
    }
  },

  openDevOptions() {
    try {
      window.Argentum?.openDevOptions();
    } catch {
      /* noop */
    }
  },

  startPairing() {
    try { window.Argentum?.startPairing(); } catch { /* noop */ }
  },

  reconnectAdb() {
    try { window.Argentum?.reconnectAdb(); } catch { /* noop */ }
  },

  applyFeature(id: string, enabled: boolean): string {
    try { return window.Argentum?.applyFeature(id, enabled) ?? "ERR: puente no disponible"; } catch { return "ERR: no se pudo ejecutar"; }
  },

  launchPackage(pkg: string): boolean {
    try { return window.Argentum?.launchPackage(pkg) ?? false; } catch { return false; }
  },

  restoreDisplay(): string {
    try { return window.Argentum?.restoreDisplay() ?? ""; } catch { return ""; }
  },

  installedGames(): string[] {
    try {
      const raw = window.Argentum?.installedGames() ?? "[]";
      const arr = JSON.parse(raw);
      return Array.isArray(arr) ? arr : [];
    } catch {
      return [];
    }
  },

  deviceInfo(): { gpu: string; model: string; android: string; cores: number; ram: string; res?: string; hz?: number } | null {
    try {
      const raw = window.Argentum?.deviceInfo();
      if (!raw) return null;
      return JSON.parse(raw);
    } catch {
      return null;
    }
  },

  startBubble() {
    try {
      window.Argentum?.startBubble();
    } catch {
      /* noop */
    }
  },

  record() {
    try {
      window.Argentum?.record();
    } catch {
      /* noop */
    }
  },

  screenshot() {
    try {
      window.Argentum?.screenshot();
    } catch {
      /* noop */
    }
  },
};
