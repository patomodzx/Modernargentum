import { AppShell } from "@/components/shell";
import { SystemView } from "@/components/system-view";
import { getDevice, getModulesState, toDeviceData } from "@/lib/data";

export const dynamic = "force-dynamic";

export default async function SystemPage() {
  const [device, modules] = await Promise.all([getDevice(), getModulesState()]);
  return (
    <AppShell>
      <SystemView device={toDeviceData(device)} modules={modules.map((m) => ({ id: m.id, enabled: m.enabled }))} />
    </AppShell>
  );
}
