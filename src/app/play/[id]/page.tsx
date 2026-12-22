import { PlayView } from "@/components/play-view";

export default async function PlayPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <PlayView gameId={id} />;
}
