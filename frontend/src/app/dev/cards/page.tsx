import { notFound } from "next/navigation";
import { CardsPreview } from "@/components/dev/CardsPreview";
import { devPagesEnabled } from "@/components/dev/enabled";

export default function CardsPage() {
  if (!devPagesEnabled()) notFound();
  return <CardsPreview />;
}
