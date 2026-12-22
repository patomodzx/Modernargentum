import { notFound } from "next/navigation";
import { GameConfigView } from "@/components/game-config-view";
import { getAi, getConfig, getGame, getRecentSessions, getSessionStats, toConfigData, toMemoryData, toSessionData } from "@/lib/data";

export const dynamic = "force-dynamic";

export default async function GameConfigPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const game = await getGame(id);
  if (!game) notFound();
  const [config, memory, stats, recent] = await Promise.all([getConfig(id), getAi(id), getSessionStats(id), getRecentSessions(id)]);
  return (
    <GameConfigView
      game={{ id: game.id, name: game.name, packageName: game.packageName, genre: game.genre, color: game.color, image: game.image, custom: game.custom }}
      config={toConfigData(config)}
      memory={memory ? toMemoryData(memory) : null}
      stats={stats}
      recent={recent.map(toSessionData)}
    />
  );
}
