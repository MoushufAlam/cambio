"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState, useSyncExternalStore } from "react";
import { ChatPanel } from "@/components/chat/ChatPanel";
import { FullScreenButton } from "@/components/common/FullScreenButton";
import { Logo } from "@/components/common/Logo";
import { commandErrorText, errorText } from "@/lib/errorText";
import { api } from "@/services/api";
import { clearSession, loadSession } from "@/services/session";
import { useAppDispatch, useAppSelector } from "@/store/hooks";
import { errorDismissed } from "@/store/gameSlice";
import { roomInfoReceived, sessionEnded, sessionStarted } from "@/store/roomSlice";
import { commandSent, connectRequested, disconnectRequested } from "@/store/socketMiddleware";
import { ConnectionBadge } from "./ConnectionBadge";
import { Panel } from "@/components/common/Panel";
import { LookPicker } from "@/components/card/LookPicker";
import { SoundButton } from "@/sound/SoundButton";
import { GameTable } from "@/components/table/GameTable";
import { Results } from "@/components/table/Results";
import { ResultsScreen } from "@/components/table/ResultsScreen";
import { GamePanel } from "./GamePanel";
import { LeaveButton } from "./LeaveButton";
import { LockBar } from "./LockBar";
import { InviteBar } from "./InviteBar";
import { JoinInline } from "./JoinInline";
import { PlayersTable } from "./PlayersTable";
import { SettingsPanel } from "./SettingsPanel";
import { StartBar } from "./StartBar";

const REFUSAL_TEXT: Record<string, string> = {
  REMOVED: "You are no longer in this room.",
  INVALID_TOKEN: "Your seat in this room is gone.",
  ROOM_NOT_FOUND: "This room does not exist any more.",
  NOT_ALLOWED: "You cannot be in this room.",
};

/** The room before the game: live, over the socket. Everything it shows comes from the store. */
export function RoomPage({ code }: { code: string }) {
  const dispatch = useAppDispatch();
  const router = useRouter();
  const session = useAppSelector((s) => s.room.session);
  const info = useAppSelector((s) => s.room.info);
  const status = useAppSelector((s) => s.connection.status);
  const refusalOf = useAppSelector((s) => s.connection.refusal);
  const refusal = refusalOf?.room === code ? refusalOf.reason : null;
  const lastError = useAppSelector((s) => s.game.lastError);
  const game = useAppSelector((s) => s.game.view);
  const events = useAppSelector((s) => s.game.events);
  const clockOffsetMs = useAppSelector((s) => s.game.clockOffsetMs);
  const emotes = useAppSelector((s) => s.chat.emotes);
  const [loadError, setLoadError] = useState("");
  const [leaving, setLeaving] = useState(false);
  const [closedGame, setClosedGame] = useState(0);

  // Whether this browser holds a seat in this room. Nothing else changes it while the page is open.
  const stored = useSyncExternalStore(
    () => () => {},
    () => (loadSession(code) ? "yes" : "no"),
    () => "unknown",
  );

  useEffect(() => {
    if (stored !== "yes") return;
    const mine = loadSession(code);
    if (!mine) return;
    dispatch(sessionStarted(mine));
    dispatch(connectRequested({ code, token: mine.token }));
    api
      .getRoom(code)
      .then((room) => dispatch(roomInfoReceived(room)))
      .catch((failure) => setLoadError(errorText(failure)));
    return () => {
      dispatch(disconnectRequested());
    };
  }, [stored, code, dispatch]);

  // R-ROOM-11: the page changes by itself when the server announces the new host.
  function makeHost(playerId: string) {
    if (!session) return;
    api
      .makeHost(code, session.token, playerId)
      .catch((failure) => setLoadError(errorText(failure)));
  }

  async function leave() {
    if (!session) return;
    setLeaving(true);
    try {
      await api.leaveRoom(code, session.token);
    } catch {
      // The seat may already be gone; leaving the page is what matters.
    }
    clearSession(code);
    dispatch(disconnectRequested());
    dispatch(sessionEnded());
    router.push("/");
  }

  const header = (
    <header className="flex w-full items-center justify-between gap-4">
      <Link href="/" className="text-3xl" aria-label="Cambio, back to the home page">
        <Logo />
      </Link>
      {stored === "yes" && !refusal && (
        <div className="flex items-center gap-3">
          <ConnectionBadge status={status} />
          <SoundButton />
          <LookPicker />
          <FullScreenButton />
          <LeaveButton
            started={!!info && info.state !== "LOBBY"}
            disabled={leaving}
            onLeave={leave}
          />
        </div>
      )}
    </header>
  );

  if (stored === "unknown") return <main className="min-h-screen" aria-busy="true" />;

  let body;
  if (refusal) {
    body = (
      <section className="flex flex-col items-center gap-4 text-center">
        <p role="alert" className="font-display text-3xl">
          {REFUSAL_TEXT[refusal] ?? "You cannot be in this room."}
        </p>
        <Link
          href="/"
          className="rounded-xl bg-gold-400 px-5 py-3 font-display text-lg font-semibold text-ink shadow-chunky"
        >
          Back to the home page
        </Link>
      </section>
    );
  } else if (stored === "no") {
    body = <JoinInline code={code} />;
  } else {
    const me = session?.playerId ?? null;
    const isHost = !!info && info.hostId === me;
    const started = !!info && info.state !== "LOBBY";
    const playing = started && !!game;
    body = (
      <>
        {!playing && <InviteBar code={code} />}
        {loadError && (
          <p role="alert" className="rounded-lg bg-ruby/20 px-4 py-2 font-semibold text-[#ffb4bc]">
            {loadError}
          </p>
        )}
        {info && (
          <>
            {!playing && (
              <>
                <section
                  aria-label="Table"
                  className="rise w-full"
                  style={{ animationDelay: "0.1s" }}
                >
                  <PlayersTable
                    room={info}
                    me={me}
                    emotes={emotes}
                    onMakeHost={isHost ? makeHost : undefined}
                    onRemove={
                      isHost
                        ? (playerId) =>
                            dispatch(
                              commandSent({
                                type: "HOST_REMOVE",
                                payload: { targetPlayerId: playerId },
                              }),
                            )
                        : undefined
                    }
                  />
                </section>
                {!started && game?.view.standings && closedGame !== game.view.version && (
                  <ResultsScreen
                    key={game.view.round}
                    announce={game.events.some((e) => e.type === "ROUND_SCORED")}
                    fixed
                    view={game.view}
                    names={game.names}
                    onClose={() => setClosedGame(game.view.version)}
                  >
                    <Results
                      view={game.view}
                      names={game.names}
                      isHost={false}
                      onNextRound={() => {}}
                    />
                  </ResultsScreen>
                )}
                {!started && game?.view.standings && closedGame === game.view.version && (
                  <div className="w-full max-w-3xl">
                    <Panel title="Last game">
                      <Results
                        view={game.view}
                        names={game.names}
                        isHost={false}
                        onNextRound={() => {}}
                      />
                    </Panel>
                  </div>
                )}
                <p className="max-w-xl text-center text-sm text-cream-200">
                  Fair play: cards hide if you switch away while one is showing, and the table is
                  told. A web page cannot stop screenshots or a phone camera, so play kindly.
                </p>
                <LockBar room={info} isHost={isHost} token={session?.token ?? ""} />
                <StartBar
                  isHost={isHost}
                  players={info.players.length}
                  started={started}
                  onStart={() => dispatch(commandSent({ type: "START_GAME" }))}
                />
              </>
            )}
            {playing && game && me && (
              <GameTable
                game={game}
                events={events}
                me={me}
                isHost={isHost}
                clockOffsetMs={clockOffsetMs}
                emotes={emotes}
                onCommand={(type, payload) => dispatch(commandSent({ type, payload }))}
              />
            )}
            {lastError && (
              <p
                role="alert"
                className="flex items-center gap-3 rounded-lg bg-ruby/20 px-4 py-2 font-semibold text-[#ffb4bc]"
              >
                {commandErrorText(lastError.code)}
                <button className="underline" onClick={() => dispatch(errorDismissed())}>
                  Dismiss
                </button>
              </p>
            )}
            {started && (
              <div className="w-full max-w-3xl">
                <GamePanel
                  game={game}
                  me={me}
                  isHost={isHost}
                  clockOffsetMs={clockOffsetMs}
                  onMakeHost={makeHost}
                  onStepAway={() => dispatch(commandSent({ type: "STEP_AWAY" }))}
                  onBack={() => dispatch(commandSent({ type: "I_AM_BACK" }))}
                  onGiveTime={(playerId) =>
                    dispatch(
                      commandSent({
                        type: "HOST_GIVE_TIME",
                        payload: { targetPlayerId: playerId },
                      }),
                    )
                  }
                  onRemove={(playerId) =>
                    dispatch(
                      commandSent({ type: "HOST_REMOVE", payload: { targetPlayerId: playerId } }),
                    )
                  }
                />
              </div>
            )}
            {(!playing || game?.view.phase === "ROUND_OVER") && (
              <div className="w-full max-w-3xl">
                <SettingsPanel room={info} isHost={isHost} token={session?.token ?? ""} />
              </div>
            )}
          </>
        )}
      </>
    );
  }

  return (
    <main className="mx-auto flex min-h-screen w-full max-w-6xl flex-col items-center gap-6 px-6 py-8">
      {header}
      {body}
      {/* Room at the end of the page, so the chat button never covers the last thing on it. */}
      {stored === "yes" && !refusal && session && (
        <>
          <div aria-hidden="true" className="h-8 shrink-0" />
          <ChatPanel me={session.playerId} />
        </>
      )}
    </main>
  );
}
