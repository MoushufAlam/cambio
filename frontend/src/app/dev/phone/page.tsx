import { notFound } from "next/navigation";
import { devPagesEnabled } from "@/components/dev/enabled";
import { PhonePreview } from "@/components/dev/PhonePreview";

export default async function PhonePage({
  searchParams,
}: {
  searchParams: Promise<{ players?: string }>;
}) {
  if (!devPagesEnabled()) notFound();
  const { players } = await searchParams;
  return <PhonePreview players={Math.min(8, Math.max(2, Number(players) || 4))} />;
}
