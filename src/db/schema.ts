import { boolean, integer, jsonb, pgTable, primaryKey, timestamp, uuid, varchar } from 'drizzle-orm/pg-core';
import type { Profile } from '@/lib/profile';

export const profiles = pgTable('touch_profiles', {
  device: uuid('device').notNull(),
  pkg: varchar('pkg', { length: 142 }).notNull(),
  name: varchar('name', { length: 44 }).notNull(),
  revision: integer('revision').notNull().default(1),
  config: jsonb('config').$type<Profile>().notNull(),
  previous: jsonb('previous').$type<Profile>().notNull(),
  canRollback: boolean('can_rollback').notNull().default(true),
  updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
}, t => [primaryKey({ columns: [t.device, t.pkg] })]);
// One counter per UTC date; no messages, identifiers, or network addresses.
export const hugoDaily = pgTable('hugo_daily', {
  day: varchar('day', { length: 10 }).primaryKey(),
  requests: integer('requests').notNull().default(0),
});
