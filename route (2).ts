import { randomUUID } from 'node:crypto';
import { NextRequest, NextResponse } from 'next/server';
import { and, desc, eq, sql } from 'drizzle-orm';
import { z } from 'zod';
import { db } from '@/db';
import { profiles as table } from '@/db/schema';
import { defaultProfile, gameSchema, general, mutationSchema, type Saved } from '@/lib/profile';

export const dynamic = 'force-dynamic';
const cookie = 'argentum_device';
function getDevice(req: NextRequest) {
  const value = req.cookies.get(cookie)?.value;
  return z.uuidv4().safeParse(value).data;
}
function present(row: typeof table.$inferSelect): Saved {
  return { game: { name: row.name, pkg: row.pkg }, revision: row.revision, config: row.config, canRollback: row.canRollback };
}
const failure = (status: number, error: string) => NextResponse.json({ error }, { status });

export async function GET(req: NextRequest) {
  const id = getDevice(req) || randomUUID();
  try {
    const rows = await db.select().from(table).where(eq(table.device, id)).orderBy(desc(table.updatedAt));
    const response = NextResponse.json(rows.map(present), { headers: { 'Cache-Control': 'private, no-store' } });
    const secure = req.nextUrl.protocol === 'https:' || req.headers.get('x-forwarded-proto') === 'https';
    response.cookies.set(cookie, id, { maxAge: 31536000, httpOnly: true, secure, path: '/api/profiles', sameSite: secure ? 'none' : 'lax', partitioned: secure });
    return response;
  } catch { return failure(503, 'No se pudieron leer los perfiles.'); }
}

export async function POST(req: NextRequest) {
  const id = getDevice(req);
  if (!id) return failure(401, 'No hay sesión de perfiles. Habilita las cookies.');
  if (!req.headers.get('content-type')?.startsWith('application/json') || Number(req.headers.get('content-length')) > 32768) return failure(400, 'Formato no válido.');
  const parsed = mutationSchema.safeParse(await req.json().catch(() => null));
  if (!parsed.success) return failure(422, 'Valores o formato no válidos.');
  const action = parsed.data;
  const { revision, game: { pkg, name } } = action;
  if (pkg === general.pkg && name !== general.name) return failure(422, 'No se puede sustituir el perfil general.');
  const where = and(eq(table.device, id), eq(table.pkg, pkg), eq(table.revision, revision));
  try {
    // Revision comparison and the current/previous swap happen within the same SQL write.
    let rows: (typeof table.$inferSelect)[];
    if (action.action === 'rollback') {
      rows = await db.update(table).set({ config: sql`${table.previous}`, previous: sql`${table.config}`,
        revision: revision + 1, updatedAt: new Date(), canRollback: false,
      }).where(and(where, eq(table.canRollback, true))).returning();
    } else if (revision === 0) {
      rows = await db.transaction(async tx => {
        const count = await tx.$count(table, eq(table.device, id));
        if (count >= 48) return [];
        return tx.insert(table).values({ device: id, pkg, name, config: action.config, previous: defaultProfile }).onConflictDoNothing().returning();
      });
    } else {
      rows = await db.update(table).set({ previous: sql`${table.config}`, config: action.config,
        revision: revision + 1, updatedAt: new Date(), canRollback: true,
      }).where(where).returning();
    }
    if (!rows[0]) return failure(409, 'Versión desactualizada o límite de perfiles. Recarga para sincronizar.');
    return NextResponse.json(present(rows[0]));
  } catch { return failure(503, 'No se pudo guardar el perfil.'); }
}

export async function DELETE(req: NextRequest) {
  const id = getDevice(req);
  if (!id) return failure(401, 'La sesión expiró.');
  if (!req.headers.get('content-type')?.startsWith('application/json')) return failure(400, 'Formato no válido.');
  const match = z.strictObject({ pkg: gameSchema.shape.pkg, revision: z.number().int().positive() }).safeParse(await req.json().catch(() => null));
  if (!match.success || match.data.pkg === general.pkg) return failure(422, 'Ese perfil no se puede eliminar.');
  try {
    const { pkg, revision } = match.data;
    const deleted = await db.delete(table).where(and(eq(table.device, id), eq(table.pkg, pkg), eq(table.revision, revision))).returning({ pkg:table.pkg });
    return deleted.length ? NextResponse.json({ ok:true }) : failure(409, 'Este perfil ha cambiado. Recarga antes de eliminarlo.');
  } catch { return failure(503, 'No se pudo quitar el perfil.'); }
}
