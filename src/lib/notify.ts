import { randomUUID } from "node:crypto";
import { db } from "@/db";
import { notifications } from "@/db/schema";

export type NotifKind = "info" | "success" | "warning" | "ai";

export async function pushNotification(title: string, body: string, kind: NotifKind = "info") {
  try {
    await db.insert(notifications).values({ id: randomUUID(), title, body, kind });
  } catch (err) {
    console.error("pushNotification failed", err);
  }
}
