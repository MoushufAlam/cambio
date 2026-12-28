"use client";

import { useEffect, useRef, useState } from "react";
import { Button } from "@/components/common/Button";
import { Panel } from "@/components/common/Panel";
import { rankText } from "@/lib/cards";
import { sandboxApi, type SandboxHands, type SandboxRoom } from "@/services/sandboxApi";
import { CardPicker, RANKS } from "./CardPicker";
import { RealCards } from "./RealCards";
import { SandboxPlayer } from "./SandboxPlayer";

const emptyHand = () => ["", "", "", "", ""];

export interface Preset {
  hands: string[][];
  discardTop: string;
  drawPile: string[];
}

/** The test page: choose the cards, deal, then play every player from one screen with the timers frozen. */
export function Sandbox({ preset }: { preset?: Preset } = {}) {
  const [hands, setHands] = useState<string[][]>([emptyHand(), emptyHand()]);
  const [discardTop, setDiscardTop] = useState("");
  const [room, setRoom] = useState<SandboxRoom | null>(null);
  const [rank, setRank] = useState("KING");
  const [message, setMessage] = useState("");
  const [showAll, setShowAll] = useState(!!preset);
  const [real, setReal] = useState<SandboxHands>({});

  // A preset page deals at once, and only once (React mounts twice while developing).
  const dealt = useRef(false);
  useEffect(() => {
    if (!preset || dealt.current) return;
    dealt.current = true;
    sandboxApi
      .create(preset.hands, preset.discardTop, preset.drawPile)
      .then(setRoom)
      .catch((failure: Error) => setMessage(failure.message));
  }, [preset]);

  // While "show every card" is on, look again often: every move changes the hands.
  const code = room?.code;
  useEffect(() => {
    if (!code || !showAll) return;
    const look = () =>
      sandboxApi
        .cards(code)
        .then(setReal)
        .catch(() => undefined);
    void look();
    const timer = setInterval(look, 700);
    return () => clearInterval(timer);
  }, [code, showAll]);

  async function run(action: () => Promise<string>) {
    setMessage("");
    try {
      setMessage(await action());
    } catch (failure) {
      setMessage(failure instanceof Error ? failure.message : "Something went wrong");
    }
  }

  const deal = () =>
    run(async () => {
      setRoom(
        await sandboxApi.create(
          hands.map((hand) => hand.map((card) => card || null)),
          discardTop || null,
        ),
      );
      return "Dealt. Player 1 starts.";
    });

  const setCard = (player: number, slot: number, value: string) =>
    setHands(hands.map((h, p) => (p === player ? h.map((c, s) => (s === slot ? value : c)) : h)));

  if (!room) {
    return (
      <main className="mx-auto flex min-h-screen max-w-5xl flex-col gap-6 px-6 py-8">
        <h1 className="text-center font-display text-4xl">Cambio sandbox</h1>
        <p className="text-center text-cream-200">
          Pick the cards you want to test with, or leave them as &quot;any card&quot;. Nothing here
          times out.
        </p>
        <div className="flex flex-wrap items-start justify-center gap-4">
          {hands.map((hand, p) => (
            <Panel key={p} title={`Player ${p + 1}`}>
              <div className="flex flex-col gap-2">
                {hand.map((card, s) => (
                  <CardPicker
                    key={s}
                    label={`Player ${p + 1} slot ${s + 1}`}
                    value={card}
                    onChange={(value) => setCard(p, s, value)}
                  />
                ))}
              </div>
            </Panel>
          ))}
        </div>
        <div className="flex flex-wrap items-center justify-center gap-4">
          <CardPicker label="Top of the discard pile" value={discardTop} onChange={setDiscardTop} />
          {hands.length < 4 && (
            <Button look="secondary" onClick={() => setHands([...hands, emptyHand()])}>
              Add a player
            </Button>
          )}
          {hands.length > 2 && (
            <Button look="secondary" onClick={() => setHands(hands.slice(0, -1))}>
              Remove a player
            </Button>
          )}
        </div>
        <Button className="self-center px-10" onClick={deal}>
          Deal
        </Button>
        {message && (
          <p role="alert" className="text-center font-semibold text-[#ffb4bc]">
            {message}
          </p>
        )}
      </main>
    );
  }

  return (
    <main className="flex min-h-screen flex-col gap-4 px-4 py-4">
      <div className="sticky top-0 z-10 flex flex-wrap items-center justify-center gap-3 rounded-2xl bg-felt-800 p-3 shadow-card">
        <label className="flex items-center gap-2 text-sm font-bold">
          Next card drawn is a
          <select
            aria-label="Next card drawn"
            value={rank}
            onChange={(e) => setRank(e.target.value)}
            className="rounded-lg bg-cream px-2 py-1 text-ink"
          >
            {RANKS.map((r) => (
              <option key={r} value={r}>
                {rankText(r)}
              </option>
            ))}
          </select>
        </label>
        <Button
          className="px-3 py-1 text-base"
          onClick={() =>
            run(async () => {
              await sandboxApi.nextCard(room.code, rank);
              return `The next card drawn will be a ${rankText(rank)}.`;
            })
          }
        >
          Set it
        </Button>
        <Button
          look="light"
          className="px-3 py-1 text-base"
          onClick={() =>
            run(async () => {
              await sandboxApi.timeUp(room.code);
              return "Time's up.";
            })
          }
        >
          Time&apos;s up
        </Button>
        <Button look="secondary" className="px-3 py-1 text-base" onClick={() => setRoom(null)}>
          New deal
        </Button>
        <label className="flex items-center gap-2 text-sm font-bold">
          <input type="checkbox" checked={showAll} onChange={(e) => setShowAll(e.target.checked)} />
          Show every card
        </label>
        <p className="w-full text-center text-xs text-cream-200">
          Nothing expires by itself. &quot;Time&apos;s up&quot; ends the stack window (so the next
          player&apos;s turn starts) or the power that is waiting.
        </p>
        {message && (
          <p
            role="status"
            data-testid="sandbox-message"
            className="w-full text-center text-sm font-bold text-gold-300"
          >
            {message}
          </p>
        )}
      </div>
      <div className="flex flex-wrap items-start gap-4">
        {room.players.map((seat) => (
          <SandboxPlayer
            key={`${room.code}-${seat.playerId}`}
            code={room.code}
            seat={seat}
            peek={showAll ? <RealCards name={seat.name} hand={real[seat.playerId] ?? []} /> : null}
          />
        ))}
      </div>
    </main>
  );
}
