import { AppShell } from "@/components/shell";
import { ModulesView } from "@/components/modules-view";
import { getGameList, getModulesState, toGameCards } from "@/lib/data";

export const dynamic = "force-dynamic";

export default async function ModulesPage() {
  const [games, modules] = await Promise.all([getGameList(), getModulesState()]);
  return (
    <AppShell>
      <ModulesView games={toGameCards(games)} modules={modules.map((m) => ({ id: m.id, enabled: m.enabled }))} />
    </AppShell>
  );
}
