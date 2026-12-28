import { notFound } from "next/navigation";
import { devPagesEnabled } from "@/components/dev/enabled";
import { PowersSandbox } from "@/components/dev/PowersSandbox";

export default function PowersPage() {
  if (!devPagesEnabled()) notFound();
  return <PowersSandbox />;
}
