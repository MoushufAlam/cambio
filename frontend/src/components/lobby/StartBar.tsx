import { Button } from "@/components/common/Button";

interface Props {
  isHost: boolean;
  players: number;
  started: boolean;
  onStart: () => void;
}

/** The host's Start button. It is only a hint that the game can start: the server decides. */
export function StartBar({ isHost, players, started, onStart }: Props) {
  if (started) {
    return (
      <p className="rounded-xl bg-black/25 px-4 py-3 text-center text-lg font-bold">
        The game has started. The table screen comes in the next step.
      </p>
    );
  }
  if (!isHost) {
    return <p className="text-cream-200">Waiting for the host to start the game…</p>;
  }
  const ready = players >= 2;
  return (
    <div className="flex flex-col items-center gap-2">
      <Button onClick={onStart} disabled={!ready} className="px-10 py-4 text-2xl">
        Start game
      </Button>
      {!ready && <p className="text-cream-200">Waiting for at least 2 players.</p>}
    </div>
  );
}
