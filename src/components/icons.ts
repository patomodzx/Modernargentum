import {
  Activity,
  Battery,
  BellOff,
  Brain,
  Cpu,
  Crosshair,
  Gauge,
  Hand,
  Layers,
  Monitor,
  Scan,
  Sun,
  Thermometer,
  Volume2,
  Wifi,
  Zap,
  type LucideIcon,
} from "lucide-react";

export const ICONS: Record<string, LucideIcon> = {
  zap: Zap,
  cpu: Cpu,
  hand: Hand,
  wifi: Wifi,
  thermometer: Thermometer,
  volume: Volume2,
  gauge: Gauge,
  activity: Activity,
  layers: Layers,
  monitor: Monitor,
  scan: Scan,
  sun: Sun,
  crosshair: Crosshair,
  "bell-off": BellOff,
  battery: Battery,
  brain: Brain,
};

export function IconFor(name: string): LucideIcon {
  return ICONS[name] ?? Activity;
}
