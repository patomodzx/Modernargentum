import { AppShell } from "@/components/shell";
import { PairingView } from "@/components/pairing-view";
import { getDevice, toDeviceData } from "@/lib/data";

export const dynamic = "force-dynamic";

export default async function PairingPage() {
  const device = await getDevice();
  return (
    <AppShell>
      <PairingView device={toDeviceData(device)} />
    </AppShell>
  );
}
