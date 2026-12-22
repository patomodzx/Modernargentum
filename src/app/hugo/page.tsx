import { AppShell } from "@/components/shell";
import { HugoView } from "@/components/hugo-view";

export const metadata = { title: "Hugo · ARGENTUM" };

export default function HugoPage() {
  return <AppShell><HugoView /></AppShell>;
}
