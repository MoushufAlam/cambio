import { notFound } from "next/navigation";
import { devPagesEnabled } from "@/components/dev/enabled";
import { LogoIdeas } from "@/components/dev/LogoIdeas";

export default function LogosPage() {
  if (!devPagesEnabled()) notFound();
  return <LogoIdeas />;
}
