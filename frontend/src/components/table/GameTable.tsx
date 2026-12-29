"use client";

import { useId, useRef, useState } from "react";
import { FlightLayer } from "@/animations/FlightLayer";
import { useTableMoves } from "@/animations/useTableMoves";
import type { Emotes } from "@/components/chat/EmoteBubble";
import { Panel } from "@/components/common/Panel";
import { useLook } from "@/hooks/useLook";
import { devPagesEnabled } from "@/components/dev/enabled";
import { useNow } from "@/hooks/useNow";
import { useScreenGuard } from "@/hooks/useScreenGuard";
import { cardText } from "@/lib/cards";
import { TABLES } from "@/lib/look";
import { seatPlaces } from "@/lib/seats";
import { useTableSounds } from "@/sound/useTableSounds";
import { useTickSound } from "@/sound/useTickSound";
import { prompt, type SlotAction } from "@/lib/slotActions";
import type { CommandPayload, CommandType, GameEvent, GameViewMessage } from "@/types/game";
import { ActionBar } from "./ActionBar";
import { EventLog } from "./EventLog";
import { LeftNotice } from "./LeftNotice";
import { Piles } from "./Piles";
import { Results } from "./Results";
import { ResultsScreen } from "./ResultsScreen";
import { SeatRow } from "./SeatRow";
import { TimeRing } from "./TimeRing";

interface Props {
  game: GameViewMessage;
  events: GameEvent[];
  me: string;
  isHost: boolean;
  clockOffsetMs: number;
  onCommand: (type: CommandType, payload?: CommandPayload) => void;
  /** Keep the results over this table only, when several tables share one window (the sandbox). */
  resultsInPlace?: boolean;
  /** Quick emotes floating over seats right now. */
  emotes?: Emotes;
}

/**
 * The table: piles, every hand, the turn buttons, reveals and scores. It shows what the server sent and sends
 * commands the server listed as allowed; it never decides a move (H3). Plain on purpose: Phase 3 restyles it.
 */
export function GameTable({
  game,
  events,
  me,
  isHost,
  clockOffsetMs,
  onCommand,
  resultsInPlace,
  emotes,
}: Props) {
  const now = useNow(250) + clockOffsetMs;
  useTableSounds(game.view, game.events, me);
  const [pick, setPick] = useState<number | null>(null);
  // Which round's results the player has closed, to look at the table again.
  const [closed, setClosed] = useState("");
  const [pressed, setPressed] = useState<ReadonlySet<string>>(new Set());
  // Also kept in a ref: the second click of a double-click can arrive before React has re-rendered.
  const sent = useRef(new Set<string>());
  const roundId = useId();
  const view = game.view;
  const look = useLook();
  const felt = TABLES[look.table];
  const { root, flights, banner, done } = useTableMoves(game.view, game.events, look.movement);
  const places = seatPlaces(
    view.seats.length,
    view.seats.findIndex((s) => s.playerId === me),
  );
  const hasSides = places.some((p) => p.side === "left");
  const kingPick = view.phase === "AWAITING_POWER" ? pick : null;
  const name = (id: string) => game.names[id] ?? id;
  const live = view.reveals.filter((r) => r.expiresAtEpochMs > now);
  const secondsLeft = game.waitEndsAtEpochMs
    ? Math.max(0, Math.ceil((game.waitEndsAtEpochMs - now) / 1000))
    : null;
  useTickSound(view, me, secondsLeft);
  useScreenGuard(live.length > 0, () => onCommand("SCREEN_LEFT"));
  const urgent = secondsLeft !== null && secondsLeft <= 10;

  function act(action: SlotAction) {
    if (action.kind === "pick") {
      setPick(action.slot);
      return;
    }
    setPick(null);
    onCommand(action.type, action.payload);
  }

  function stack({ key, payload }: { key: string; payload: CommandPayload }) {
    if (sent.current.has(key)) return;
    sent.current.add(key);
    setPressed(new Set(sent.current));
    onCommand("STACK", payload);
  }

  const resultsKey = `${view.round}:${view.phase}`;
  const results = (
    <Results
      view={view}
      names={game.names}
      isHost={isHost}
      onNextRound={() => onCommand("NEXT_ROUND")}
    />
  );

  return (
    <div ref={root} className="relative flex w-full flex-col">
      <FlightLayer flights={flights} movement={look.movement} onDone={done} />
      <LeftNotice news={game.events} name={name} />
      {banner && (
        <p role="alert" className={`banner ${banner.about === "out" ? "banner-out" : ""}`}>
          {banner.about === "out"
            ? `${name(banner.playerId)} is out of cards!`
            : `${name(banner.playerId)} calls Cambio!`}
        </p>
      )}
      {view.lastRound && closed !== resultsKey && (
        <ResultsScreen
          key={resultsKey}
          announce={game.events.some((e) => e.type === "ROUND_SCORED")}
          fixed={!resultsInPlace}
          view={view}
          names={game.names}
          onClose={() => setClosed(resultsKey)}
        >
          {results}
        </ResultsScreen>
      )}
      <div className="@container flex w-full flex-col gap-4">
        <div
          className="table-grid table-top"
          // No menu on the cards: nothing to "save image" or inspect with one click.
          onContextMenu={(e) => e.preventDefault()}
          data-pattern={felt.pattern}
          style={
            {
              "--felt-from": felt.from,
              "--felt-to": felt.to,
              "--rim": felt.rim,
            } as React.CSSProperties
          }
        >
          <div
            className="table-centre self-center"
            style={{ "--col": hasSides ? "2" : "1 / -1" } as React.CSSProperties}
          >
            <section
              aria-labelledby={roundId}
              className="flex flex-col items-center gap-2 text-center"
            >
              <h2 id={roundId} className="font-display text-base font-semibold text-gold-300">
                Round {view.round}
              </h2>
              <p
                role="status"
                className="grid h-20 place-content-center @min-[60rem]:h-12 text-sm font-bold leading-snug"
              >
                <span>
                  {prompt(view, me, game.names, kingPick)}
                  {secondsLeft !== null && !view.stackWindow && view.phase !== "ROUND_OVER" && (
                    <span
                      data-testid="wait-seconds"
                      data-urgent={urgent || undefined}
                      className="countdown ml-2"
                    >
                      {secondsLeft} s
                    </span>
                  )}
                </span>
              </p>
              <Piles view={view} />
              {/* The ring and the buttons take turns in a box that keeps its height, so nothing jumps. */}
              <div className="flex h-24 flex-col items-center justify-center">
                {view.stackWindow && secondsLeft !== null && game.waitEndsAtEpochMs && (
                  <TimeRing
                    key={view.stackWindow.id}
                    msLeft={game.waitEndsAtEpochMs - now}
                    seconds={secondsLeft}
                    look={!view.stackWindow.stackable}
                  />
                )}
                <ActionBar view={view} onSend={(type) => onCommand(type)} />
              </div>
            </section>
          </div>

          <ul role="list" aria-label="Hands" className="contents">
            {view.seats.map((seat, i) => (
              <SeatRow
                key={seat.playerId}
                place={places[i]}
                colour={i}
                seat={seat}
                view={view}
                name={name(seat.playerId)}
                me={me}
                reveals={live}
                kingPick={kingPick}
                onAction={act}
                pressed={pressed}
                onStack={stack}
                emote={emotes?.[seat.playerId]}
              />
            ))}
          </ul>
        </div>

        {live.length > 0 && (
          <section aria-label="What you can see" className="sr-only">
            <h2 className="font-display text-xl">Remember this: it will be hidden again</h2>
            <ul>
              {live.map((r) => (
                <li key={`${r.ownerId}-${r.slot}`}>
                  {name(r.ownerId)}, slot {r.slot}: <b>{cardText(r.card)}</b> (
                  {Math.max(0, Math.ceil((r.expiresAtEpochMs - now) / 1000))} s)
                </li>
              ))}
            </ul>
          </section>
        )}

        <Panel title="Scores">
          {!view.lastRound && results}
          {view.lastRound && closed === resultsKey && (
            <div className="flex flex-col gap-3">
              <button
                type="button"
                className="self-center font-bold underline"
                onClick={() => setClosed("")}
              >
                Show results
              </button>
              {results}
            </div>
          )}
        </Panel>
        {/* For bug reports while developing; players never see it. */}
        {devPagesEnabled() && <EventLog events={events} />}
      </div>
    </div>
  );
}
