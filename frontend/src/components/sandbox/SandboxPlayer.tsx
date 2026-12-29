"use client";

import { useEffect, useState } from "react";
import { Provider } from "react-redux";
import { GameTable } from "@/components/table/GameTable";
import { commandErrorText } from "@/lib/errorText";
import { makeStore } from "@/store";
import { errorDismissed } from "@/store/gameSlice";
import { useAppDispatch, useAppSelector } from "@/store/hooks";
import { commandSent, connectRequested, disconnectRequested } from "@/store/socketMiddleware";
import type { SandboxSeat } from "@/services/sandboxApi";

/**
 * One player's screen inside the sandbox. It has its own store and its own socket, so it receives exactly
 * what that player would receive in a real game.
 */
export function SandboxPlayer({
  code,
  seat,
  peek,
}: {
  code: string;
  seat: SandboxSeat;
  peek?: React.ReactNode;
}) {
  const [store] = useState(makeStore);
  return (
    <Provider store={store}>
      <PlayerTable code={code} seat={seat} peek={peek} />
    </Provider>
  );
}

function PlayerTable({
  code,
  seat,
  peek,
}: {
  code: string;
  seat: SandboxSeat;
  peek?: React.ReactNode;
}) {
  const dispatch = useAppDispatch();
  const game = useAppSelector((s) => s.game.view);
  const events = useAppSelector((s) => s.game.events);
  const clockOffsetMs = useAppSelector((s) => s.game.clockOffsetMs);
  const error = useAppSelector((s) => s.game.lastError);

  useEffect(() => {
    dispatch(connectRequested({ code, token: seat.token }));
    return () => {
      dispatch(disconnectRequested());
    };
  }, [dispatch, code, seat.token]);

  return (
    <section
      aria-label={seat.name}
      className="min-w-0 flex-1 basis-96 rounded-3xl bg-black/25 p-3 ring-2 ring-gold-400/40"
    >
      <h2 className="mb-2 text-center font-display text-2xl text-gold-300">
        {seat.name}&apos;s screen
      </h2>
      {peek}
      {error && (
        <p
          role="alert"
          className="mb-2 flex items-center justify-between gap-2 rounded-lg bg-ruby/20 px-3 py-1 text-sm"
        >
          {commandErrorText(error.code)}
          <button className="underline" onClick={() => dispatch(errorDismissed())}>
            Dismiss
          </button>
        </p>
      )}
      {game ? (
        <GameTable
          resultsInPlace
          game={game}
          events={events}
          me={seat.playerId}
          isHost={seat.name === "Player 1"}
          clockOffsetMs={clockOffsetMs}
          onCommand={(type, payload) => dispatch(commandSent({ type, payload }))}
        />
      ) : (
        <p className="text-center text-cream-200">Connecting…</p>
      )}
    </section>
  );
}
