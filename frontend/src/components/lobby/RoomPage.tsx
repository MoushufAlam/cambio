"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState, useSyncExternalStore } from "react";
import { Button } from "@/components/common/Button";
import { Logo } from "@/components/common/Logo";
import { commandErrorText, errorText } from "@/lib/errorText";
import { api } from "@/services/api";
import { clearSession, loadSession } from "@/services/session";
import { useAppDispatch, useAppSelector } from "@/store/hooks";
import { errorDismissed } from "@/store/gameSlice";
import { roomInfoReceived, sessionEnded, sessionStarted } from "@/store/roomSlice";
import { commandSent, connectRequested, disconnectRequested } from "@/store/socketMiddleware";
import { ConnectionBadge } from "./ConnectionBadge";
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
  const [loadError, setLoadError] = useState("");
  const [leaving, setLeaving] = useState(false);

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
      {stored === "yes" && <ConnectionBadge status={status} />}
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
    body = (
      <>
        <InviteBar code={code} />
        {loadError && (
          <p role="alert" className="rounded-lg bg-ruby/20 px-4 py-2 font-semibold text-[#ffb4bc]">
            {loadError}
          </p>
        )}
        {info && (
          <>
            <section aria-label="Table" className="rise w-full" style={{ animationDelay: "0.1s" }}>
              <PlayersTable room={info} me={me} />
            </section>
            <StartBar
              isHost={isHost}
              players={info.players.length}
              started={started}
              onStart={() => dispatch(commandSent({ type: "START_GAME" }))}
            />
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
            <div className="w-full max-w-3xl">
              <SettingsPanel room={info} isHost={isHost} token={session?.token ?? ""} />
            </div>
            <Button look="ghost" onClick={leave} disabled={leaving}>
              Leave room
            </Button>
          </>
        )}
      </>
    );
  }

  return (
    <main className="mx-auto flex min-h-screen max-w-4xl flex-col items-center gap-8 px-6 py-8">
      {header}
      {body}
    </main>
  );
}
