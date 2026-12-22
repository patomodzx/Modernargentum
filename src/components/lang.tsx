"use client";

import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from "react";

const EN: Record<string, string> = {
  home: "Home", game: "Game", system: "System", modules: "Modules",
  hugo: "Hugo", watching: "Hugo is watching", monitor: "Live monitoring",
  edge: "Edge panel", swipe: "Swipe inward from the edge", optimize: "Optimize now",
  restore: "Restore", screenshot: "Screenshot", ping: "Ping", dnd: "Do Not Disturb",
  language: "Language", auto: "Auto (device)", close: "Close", fps: "FPS", low1: "1% low",
  jank: "Jank", temp: "Temp", games: "Games", play: "Play", test: "Test notification",
  status: "Status", applied: "Tweak applied", events: "Event log", start: "Start monitoring",
  stop: "Pause monitoring", languages: "15 languages", insights: "Hugo insights",
  edgeHint: "Drag the thin bar inward to open the game panel",
};

const DICTS: Record<string, Record<string, string>> = {
  en: EN,
  es: { home: "Inicio", game: "Juego", system: "Sistema", modules: "Módulos", hugo: "Hugo", watching: "Hugo está vigilando", monitor: "Vigilancia en vivo", edge: "Panel de borde", swipe: "Desliza hacia adentro desde el borde", optimize: "Optimizar ya", restore: "Restaurar", screenshot: "Captura", ping: "Ping", dnd: "No molestar", language: "Idioma", auto: "Automático (dispositivo)", close: "Cerrar", fps: "FPS", low1: "1% low", jank: "Tirones", temp: "Temp", games: "Juegos", play: "Jugar", test: "Notificación de prueba", status: "Estado", applied: "Mejora aplicada", events: "Bitácora de eventos", start: "Iniciar vigilancia", stop: "Pausar vigilancia", languages: "15 idiomas", insights: "Ideas de Hugo", edgeHint: "Arrastra la barrita del borde hacia adentro" },
  in: { watching: "Hugo memantau", monitor: "Pemantauan langsung", edge: "Panel tepi", swipe: "Geser dari tepi ke dalam", optimize: "Optimalkan sekarang", language: "Bahasa", auto: "Otomatis (perangkat)", dnd: "Jangan ganggu", jank: "Jank", games: "Game", play: "Mainkan", close: "Tutup", events: "Riwayat acara" },
  hi: { watching: "Hugo देख रहा है", monitor: "लाइव निगरानी", edge: "एज पैनल", swipe: "किनारे से अंदर स्वाइप करें", optimize: "अभी ऑप्टिमाइज़ करें", language: "भाषा", auto: "स्वतः (डिवाइस)", dnd: "परेशान न करें", jank: "झटके", games: "गेम", play: "खेलें", close: "बंद करें" },
  pt: { watching: "Hugo está monitorando", monitor: "Monitorização ao vivo", edge: "Painel de borda", swipe: "Deslize da borda para dentro", optimize: "Otimizar agora", language: "Idioma", auto: "Automático (dispositivo)", dnd: "Não perturbe", jank: "Travamentos", games: "Jogos", play: "Jogar", close: "Fechar" },
  fr: { watching: "Hugo surveille", monitor: "Suivi en direct", edge: "Panneau latéral", swipe: "Glissez du bord vers l'intérieur", optimize: "Optimiser", language: "Langue", auto: "Auto (appareil)", dnd: "Ne pas déranger", jank: "Saccades", games: "Jeux", play: "Jouer", close: "Fermer" },
  de: { watching: "Hugo überwacht", monitor: "Live-Überwachung", edge: "Rand-Panel", swipe: "Vom Rand nach innen wischen", optimize: "Jetzt optimieren", language: "Sprache", auto: "Auto (Gerät)", dnd: "Nicht stören", jank: "Ruckler", games: "Spiele", play: "Spielen", close: "Schließen" },
  ja: { watching: "Hugoが監視中", monitor: "リアルタイム監視", edge: "エッジパネル", swipe: "端から内側にスワイプ", optimize: "今すぐ最適化", language: "言語", auto: "自動（端末）", dnd: "おやすみモード", jank: "カクつき", games: "ゲーム", play: "プレイ", close: "閉じる" },
  ko: { watching: "Hugo가 감시 중", monitor: "실시간 모니터링", edge: "엣지 패널", swipe: "가장자리에서 안으로 스와이프", optimize: "지금 최적화", language: "언어", auto: "자동 (기기)", dnd: "방해 금지", jank: "끊김", games: "게임", play: "플레이", close: "닫기" },
  zh: { watching: "Hugo 正在监控", monitor: "实时监控", edge: "边缘面板", swipe: "从边缘向内滑动", optimize: "立即优化", language: "语言", auto: "自动（设备）", dnd: "勿扰", jank: "卡顿", games: "游戏", play: "开始游戏", close: "关闭" },
  ru: { watching: "Hugo следит", monitor: "Мониторинг в реальном времени", edge: "Боковая панель", swipe: "Свайп от края внутрь", optimize: "Оптимизировать", language: "Язык", auto: "Авто (устройство)", dnd: "Не беспокоить", jank: "Рывки", games: "Игры", play: "Играть", close: "Закрыть" },
  ar: { watching: "هيوغو يراقب", monitor: "مراقبة مباشرة", edge: "لوحة الحافة", swipe: "اسحب من الحافة للداخل", optimize: "تحسين الآن", language: "اللغة", auto: "تلقائي (الجهاز)", dnd: "عدم الإزعاج", jank: "التقطيع", games: "الألعاب", play: "العب", close: "إغلاق" },
  tr: { watching: "Hugo izliyor", monitor: "Canlı izleme", edge: "Kenar paneli", swipe: "Kenardan içe kaydırın", optimize: "Şimdi optimize et", language: "Dil", auto: "Otomatik (cihaz)", dnd: "Rahatsız etme", jank: "Takılma", games: "Oyunlar", play: "Oyna", close: "Kapat" },
  vi: { watching: "Hugo đang theo dõi", monitor: "Theo dõi trực tiếp", edge: "Bảng cạnh", swipe: "Vuốt từ cạnh vào trong", optimize: "Tối ưu ngay", language: "Ngôn ngữ", auto: "Tự động (thiết bị)", dnd: "Không làm phiền", jank: "Giật lag", games: "Game", play: "Chơi", close: "Đóng" },
  th: { watching: "Hugo กำลังดูแล", monitor: "เฝ้าดูแบบเรียลไทม์", edge: "แผงขอบจอ", swipe: "ปาดจากขอบเข้าด้านใน", optimize: "ปรับแต่งเดี๋ยวนี้", language: "ภาษา", auto: "อัตโนมัติ (อุปกรณ์)", dnd: "ห้ามรบกวน", jank: "กระตุก", games: "เกม", play: "เล่น", close: "ปิด" },
};

export const LOCALES: { code: string; label: string }[] = [
  { code: "auto", label: "Auto (device)" }, { code: "es", label: "Español" }, { code: "en", label: "English" },
  { code: "in", label: "Bahasa Indonesia" }, { code: "hi", label: "हिन्दी" }, { code: "pt", label: "Português" },
  { code: "fr", label: "Français" }, { code: "de", label: "Deutsch" }, { code: "ja", label: "日本語" },
  { code: "ko", label: "한국어" }, { code: "zh", label: "中文" }, { code: "ru", label: "Русский" },
  { code: "ar", label: "العربية" }, { code: "tr", label: "Türkçe" }, { code: "vi", label: "Tiếng Việt" },
  { code: "th", label: "ไทย" },
];

function detect(): string {
  if (typeof navigator === "undefined") return "en";
  const langs = navigator.languages?.length ? navigator.languages : [navigator.language];
  for (const raw of langs) {
    const l = String(raw || "").toLowerCase().split("-")[0];
    const code = l === "id" ? "in" : l;
    if (DICTS[code]) return code;
  }
  return "en";
}

type Ctx = { lang: string; resolved: string; t: (k: string) => string; setLang: (v: string) => void };
const LangCtx = createContext<Ctx>({ lang: "auto", resolved: "en", t: (k) => EN[k] ?? k, setLang: () => {} });

export function useLang() { return useContext(LangCtx); }

export function LangProvider({ children }: { children: ReactNode }) {
  const [lang, setLangState] = useState("auto");
  const [resolved, setResolved] = useState("en");
  useEffect(() => {
    const saved = localStorage.getItem("argentum_lang") ?? "auto";
    setLangState(saved);
    setResolved(saved === "auto" ? detect() : saved);
  }, []);
  const setLang = (v: string) => {
    localStorage.setItem("argentum_lang", v);
    setLangState(v);
    setResolved(v === "auto" ? detect() : v);
  };
  const value = useMemo(
    () => ({ lang, resolved, setLang, t: (k: string) => DICTS[resolved]?.[k] ?? EN[k] ?? k }),
    [lang, resolved],
  );
  return <LangCtx.Provider value={value}>{children}</LangCtx.Provider>;
}
