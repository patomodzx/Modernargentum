"use client";

import { useEffect, useState } from "react";
import { Bell, CheckCheck, Sparkles } from "lucide-react";
import { Badge, Sheet } from "./ui";
import type { NotifData } from "@/lib/types";

const kindLabel: Record<string, string> = { info: "Info", success: "OK", warning: "Aviso", ai: "IA" };
const kindTone: Record<string, "accent" | "ok" | "warn" | "muted"> = { info: "muted", success: "ok", warning: "warn", ai: "accent" };

export function NotificationBell({ initial }: { initial: NotifData[] }) {
  const [items, setItems] = useState<NotifData[]>(initial);
  const [open, setOpen] = useState(false);

  useEffect(() => {
    const load = async () => {
      try {
        const r = await fetch("/api/notifications", { cache: "no-store" });
        const j = await r.json();
        if (Array.isArray(j?.notifications)) setItems(j.notifications);
      } catch {
        /* ignore */
      }
    };
    void load();
    window.addEventListener("ma:refresh", load);
    window.addEventListener("focus", load);
    const id = window.setInterval(load, 8000);
    return () => {
      window.removeEventListener("ma:refresh", load);
      window.removeEventListener("focus", load);
      window.clearInterval(id);
    };
  }, []);

  const unread = items.filter((i) => !i.read).length;

  const markRead = async () => {
    await fetch("/api/notifications", { method: "DELETE" });
    setItems((l) => l.map((i) => ({ ...i, read: true })));
  };

  return (
    <>
      <button
        type="button"
        onClick={() => setOpen(true)}
        aria-label="Notificaciones"
        className="pressable relative grid h-12 w-12 shrink-0 place-items-center rounded-full bg-surface-2 text-ink hover:bg-surface-3"
      >
        <Bell size={20} />
        {unread > 0 && (
          <span className="tabular absolute -right-0.5 -top-0.5 grid h-5 min-w-5 place-items-center rounded-full bg-accent px-1 text-[11px] font-bold text-white">
            {unread}
          </span>
        )}
      </button>
      <Sheet open={open} onClose={() => setOpen(false)} title="Notificaciones">
        {items.length === 0 ? (
          <div className="rounded-2xl bg-black/25 p-6 text-center">
            <Sparkles className="mx-auto mb-2 text-accent-soft" size={22} />
            <p className="text-[15px] text-ink-2">Todavía no hay avisos. Conecta Shizuku o juega una partida medida.</p>
          </div>
        ) : (
          <ul className="flex flex-col gap-2">
            {items.map((n) => (
              <li key={n.id} className={`animate-rise rounded-2xl p-3 ${n.read ? "bg-black/20" : "bg-surface-2"}`}>
                <div className="flex items-center justify-between gap-2">
                  <p className="text-[15px] font-semibold">{n.title}</p>
                  <Badge tone={kindTone[n.kind] ?? "muted"}>{kindLabel[n.kind] ?? "Info"}</Badge>
                </div>
                <p className="mt-1 text-[13px] text-ink-2">{n.body}</p>
                <p className="mt-1 text-[11px] text-ink-3">{new Date(n.createdAt).toLocaleString("es")}</p>
              </li>
            ))}
          </ul>
        )}
        {unread > 0 && (
          <button
            type="button"
            onClick={markRead}
            className="mt-3 flex w-full items-center justify-center gap-2 rounded-full bg-surface-3 py-3 text-[14px] font-semibold text-ink hover:bg-accent-faint"
          >
            <CheckCheck size={16} /> Marcar todas como leídas
          </button>
        )}
      </Sheet>
    </>
  );
}
