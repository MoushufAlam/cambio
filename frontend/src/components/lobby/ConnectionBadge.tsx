import type { RootState } from "@/store/rootReducer";

const LOOK: Record<RootState["connection"]["status"], { text: string; dot: string }> = {
  idle: { text: "Not connected", dot: "bg-cream/40" },
  connecting: { text: "Connecting…", dot: "bg-gold-400" },
  connected: { text: "Live", dot: "bg-felt-500" },
  reconnecting: { text: "Reconnecting…", dot: "bg-gold-400" },
  refused: { text: "Disconnected", dot: "bg-ruby" },
};

/** Tells the player whether the page is getting live updates. */
export function ConnectionBadge({ status }: { status: RootState["connection"]["status"] }) {
  const { text, dot } = LOOK[status];
  return (
    <span
      role="status"
      className="inline-flex items-center gap-2 rounded-full bg-black/25 px-3 py-1 text-sm font-bold text-cream-200"
    >
      <span aria-hidden="true" className={`size-2.5 rounded-full ${dot}`} />
      {text}
    </span>
  );
}
