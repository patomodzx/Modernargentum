import { useEffect, useState } from "react";
import { Battery, Moon, Wifi } from "lucide-react";

export function StatusBar() {
  const [time, setTime] = useState("");
  useEffect(() => {
    const tick = () => {
      const d = new Date();
      setTime(`${d.getHours()}:${String(d.getMinutes()).padStart(2, "0")}`);
    };
    tick();
    const id = setInterval(tick, 10000);
    return () => clearInterval(id);
  }, []);

  return (
    <div className="flex items-center justify-between px-5 pt-3.5 text-[12px] font-600 text-zinc-300">
      <span className="tnum">{time}</span>
      <div className="flex items-center gap-2 text-zinc-400">
        <Moon size={12} />
        <Wifi size={13} />
        <span className="flex items-center gap-1">
          <Battery size={15} />
          <span className="tnum text-[11px]">31</span>
        </span>
      </div>
    </div>
  );
}
