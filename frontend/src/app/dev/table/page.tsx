import { notFound } from "next/navigation";
import { devPagesEnabled } from "@/components/dev/enabled";
import { TablePreview } from "@/components/dev/TablePreview";

export default async function TablePage({
  searchParams,
}: {
  searchParams: Promise<{ players?: string }>;
}) {
  if (!devPagesEnabled()) notFound();
  const { players } = await searchParams;
  const count = Math.min(8, Math.max(2, Number(players) || 4));
  return <TablePreview players={count} />;
}
