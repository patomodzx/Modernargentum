import { AppShell } from "@/components/shell";
import { GameListView } from "@/components/game-list-view";
import { getGameList, toGameCards } from "@/lib/data";

export const dynamic = "force-dynamic";

export default async function GamePage({ searchParams }: { searchParams: Promise<{ q?: string; add?: string }> }) {
  const sp = await searchParams;
  const games = await getGameList();
  return <AppShell><GameListView games={toGameCards(games)} initialQ={sp.q ?? ""} openAdd={sp.add === "1"} /></AppShell>;
}
