import { notFound } from "next/navigation";
import { AnimationsPreview } from "@/components/dev/AnimationsPreview";
import { devPagesEnabled } from "@/components/dev/enabled";

export default function AnimationsPage() {
  if (!devPagesEnabled()) notFound();
  return <AnimationsPreview />;
}
