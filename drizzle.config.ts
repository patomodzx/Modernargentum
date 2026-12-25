import 'dotenv/config';
import { defineConfig } from 'drizzle-kit';

const url = process.env.DATABASE_URL;
if (!url) throw new Error('Configura DATABASE_URL antes de preparar los perfiles.');
export default defineConfig({ dialect: 'postgresql', schema: './src/db/schema.ts', dbCredentials: { url } });
