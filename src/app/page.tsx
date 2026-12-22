import { AppShell } from "@/components/shell";
import { HomeView } from "@/components/home-view";
import { getDevice, getGameList, getNotifications, toDeviceData, toGameCards, toNotifData } from "@/lib/data";

export const dynamic = "force-dynamic";

export default async function HomePage() {
  const [device, games, notifs] = await Promise.all([getDevice(), getGameList(), getNotifications()]);
  return (
    <AppShell>
      <HomeView games={toGameCards(games)} device={toDeviceData(device)} notifs={notifs.map(toNotifData)} />
    </AppShell>
  );
}
