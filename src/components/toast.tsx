"use client";

import { createContext, useCallback, useContext, useRef, useState, type ReactNode } from "react";

type Toast = { id: number; msg: string; kind: "info" | "success" | "warning" };

type Ctx = { push: (msg: string, kind?: Toast["kind"]) => void };

const ToastCtx = createContext<Ctx>({ push: () => {} });

export function useToast() {
  return useContext(ToastCtx);
}

export function ToastProvider({ children }: { children: ReactNode }) {
  const [items, setItems] = useState<Toast[]>([]);
  const idRef = useRef(0);

  const push = useCallback((msg: string, kind: Toast["kind"] = "info") => {
    const id = ++idRef.current;
    setItems((l) => [...l.slice(-2), { id, msg, kind }]);
    window.setTimeout(() => setItems((l) => l.filter((t) => t.id !== id)), 3200);
  }, []);

  const tone: Record<Toast["kind"], string> = {
    info: "border-white/10 bg-surface-2 text-ink",
    success: "border-ok/40 bg-[#0f2a22] text-ok",
    warning: "border-warn/40 bg-[#2a2210] text-warn",
  };

  return (
    <ToastCtx.Provider value={{ push }}>
      {children}
      <div className="pointer-events-none fixed inset-x-0 bottom-24 z-[70] flex flex-col items-center gap-2 px-4">
        {items.map((t) => (
          <div
            key={t.id}
            className={`animate-pop max-w-md rounded-2xl border px-4 py-3 text-center text-[14px] font-medium shadow-[0_12px_30px_rgba(0,0,0,0.45)] ${tone[t.kind]}`}
          >
            {t.msg}
          </div>
        ))}
      </div>
    </ToastCtx.Provider>
  );
}
