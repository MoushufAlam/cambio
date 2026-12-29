import type { GameEvent } from "@/types/game";

/** A collapsible list of the public events, kept for bug reports (CLAUDE.md section 7). */
export function EventLog({ events }: { events: GameEvent[] }) {
  return (
    <details className="rounded-xl bg-black/25 p-3 text-sm">
      <summary className="min-h-11 cursor-pointer content-center font-bold">
        Debug: public events ({events.length})
      </summary>
      <ol className="mt-2 max-h-48 overflow-auto font-mono text-xs">
        {events.map((e, i) => (
          <li key={i}>
            {e.type} {JSON.stringify(e.data)}
          </li>
        ))}
      </ol>
    </details>
  );
}
