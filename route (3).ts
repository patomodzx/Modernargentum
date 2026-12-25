// Lightweight same-origin round-trip measurement. Does not ping third parties or query the database.
export const dynamic = 'force-dynamic';
export function GET() { return new Response(null, { status:204, headers:{ 'Cache-Control':'no-store' } }); }
