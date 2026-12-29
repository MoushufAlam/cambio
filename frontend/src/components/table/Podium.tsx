import { avatarColor, initials } from "@/lib/avatar";

export interface PodiumPlace {
  playerId: string;
  name: string;
  points: number;
  place: number;
  seat: number;
}

/**
 * The best three on steps, for the eye only: the table under it says the same in words, so names here are
 * drawn by the style sheet and screen readers skip it.
 */
export function Podium({ places }: { places: PodiumPlace[] }) {
  const top = places.slice(0, 3);
  // Second on the left, first in the middle, third on the right.
  const order = [top[1], top[0], top[2]].filter((p) => p !== undefined);
  return (
    <div aria-hidden="true" className="podium">
      {order.map((p) => (
        <div key={p.playerId} className="podium-spot" data-place={Math.min(p.place, 3)}>
          {p.place === 1 && (
            <svg viewBox="0 0 24 16" className="crown">
              <path d="M2 15 1 3l6 5 5-8 5 8 6-5-1 12z" fill="currentColor" />
            </svg>
          )}
          <span
            className="badge podium-face"
            data-initials={initials(p.name)}
            style={{ backgroundColor: avatarColor(p.seat) }}
          />
          <span className="podium-name" data-name={p.name} />
          <span className="podium-step" data-points={`${p.points} pts`} data-rank={p.place} />
        </div>
      ))}
    </div>
  );
}
