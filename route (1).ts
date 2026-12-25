import { db } from '@/db';
import { hugoDaily } from '@/db/schema';
import { answer, available } from '@/lib/assistant-server';
import { lt, sql } from 'drizzle-orm';

export const dynamic = 'force-dynamic';

export async function GET() { return available(); }

async function reserve() {
  const limit = Number(process.env.HUGO_DAILY_LIMIT || 200);
  const cap = Number.isSafeInteger(limit) && limit > 0 ? Math.min(limit, 5000) : 200;
  const day = new Date().toISOString().slice(0,10);
  const claimed = await db.insert(hugoDaily).values({day, requests:1}).onConflictDoUpdate({
    target:hugoDaily.day, set:{ requests:sql`${hugoDaily.requests} + 1` }, setWhere:lt(hugoDaily.requests,cap),
  }).returning({day:hugoDaily.day});
  return claimed.length > 0;
}
export async function POST(req: Request) { return answer(req,reserve); }
