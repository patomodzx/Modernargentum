import { db } from "@/db";
import { modules } from "@/db/schema";
import { MODULES } from "@/lib/catalog";
import { getModulesState } from "@/lib/data";

export const dynamic = "force-dynamic";

export async function GET() {
  const list = await getModulesState();
  return Response.json({ ok: true, modules: list });
}

export async function POST(req: Request) {
  const body = await req.json().catch(() => ({}) as Record<string, unknown>);
  const id = String(body.id ?? "");
  if (!MODULES.some((m) => m.id === id)) {
    return Response.json({ ok: false, error: "Módulo desconocido" }, { status: 400 });
  }
  const enabled = Boolean(body.enabled);
  await db.insert(modules).values({ id, enabled }).onConflictDoUpdate({ target: modules.id, set: { enabled } });
  const list = await getModulesState();
  return Response.json({ ok: true, modules: list });
}
