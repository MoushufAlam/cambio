"use client";

import { useEffect, useId, useRef, useState } from "react";
import { EMOJI, EMOTES } from "@/lib/emotes";
import { useAppDispatch, useAppSelector } from "@/store/hooks";
import { chatToggled, draftChanged } from "@/store/chatSlice";
import { chatSent } from "@/store/socketMiddleware";
import type { Emote } from "@/types/chat";

/** R-CHAT-02, counted as the server counts: an emoji is one. */
const MAX = 200;

const ERROR_TEXT: Record<string, string> = {
  RATE_LIMITED: "Slow down: wait a few seconds, then send again.",
  VALIDATION_FAILED: `A message needs 1 to ${MAX} characters.`,
};

/**
 * Chat in the corner: closed it is one button with the number of unread messages; open it lies over the
 * page, so the table never moves. Messages are React text only, never HTML (R-CHAT-04).
 */
export function ChatPanel({ me }: { me: string }) {
  const dispatch = useAppDispatch();
  const { messages, open, unread, draft, error } = useAppSelector((s) => s.chat);
  const [picking, setPicking] = useState(false);
  const list = useRef<HTMLUListElement>(null);
  const titleId = useId();
  const length = [...draft].length;
  const tooLong = length > MAX;

  // Keep the newest message in sight.
  useEffect(() => {
    if (list.current) list.current.scrollTop = list.current.scrollHeight;
  }, [messages, open]);

  return (
    <div className="fixed right-3 bottom-3 z-[60] flex flex-col items-end gap-2">
      {open && (
        <section
          aria-labelledby={titleId}
          className="flex h-[min(28rem,70vh)] w-80 max-w-[calc(100vw-1.5rem)] flex-col gap-2 rounded-2xl border border-cream/20 bg-felt-900/95 p-3 shadow-card"
        >
          <h2 id={titleId} className="font-display text-lg font-semibold text-gold-300">
            Chat
          </h2>
          <ul
            ref={list}
            aria-label="Messages"
            aria-live="polite"
            className="min-h-0 flex-1 space-y-1 overflow-y-auto text-sm"
          >
            {messages.length === 0 && <li className="text-cream-200/70">No messages yet.</li>}
            {messages.map((m) => (
              <li key={m.id} className="wrap-anywhere">
                <b className={m.playerId === me ? "text-gold-300" : ""}>
                  <bdi>{m.name}</bdi>:
                </b>{" "}
                {m.emote ? (
                  <span role="img" aria-label={EMOTES[m.emote].label} className="text-xl">
                    {EMOTES[m.emote].picture}
                  </span>
                ) : (
                  <bdi>{m.text}</bdi>
                )}
              </li>
            ))}
          </ul>
          <div role="group" aria-label="Quick emotes" className="grid grid-cols-8">
            {(Object.keys(EMOTES) as Emote[]).map((emote) => (
              <button
                key={emote}
                type="button"
                aria-label={`Send emote: ${EMOTES[emote].label}`}
                title={EMOTES[emote].label}
                onClick={() => dispatch(chatSent({ emote }))}
                className="h-9 rounded-lg text-xl hover:bg-cream/15"
              >
                {EMOTES[emote].picture}
              </button>
            ))}
          </div>
          {picking && (
            <div
              role="group"
              aria-label="Emoji"
              className="grid max-h-24 shrink-0 grid-cols-8 overflow-y-auto"
            >
              {EMOJI.map((emoji) => (
                <button
                  key={emoji}
                  type="button"
                  onClick={() => dispatch(draftChanged(draft + emoji))}
                  className="h-8 rounded text-lg hover:bg-cream/15"
                >
                  {emoji}
                </button>
              ))}
            </div>
          )}
          {error && (
            <p role="alert" className="text-sm font-bold text-[#ffb4bc]">
              {ERROR_TEXT[error] ?? "Your message was not sent."}
            </p>
          )}
          {tooLong && (
            <p className="text-sm font-bold text-[#ffb4bc]">
              Too long: {length} of {MAX}.
            </p>
          )}
          <form
            className="flex gap-1"
            onSubmit={(e) => {
              e.preventDefault();
              if (draft.trim() && !tooLong) dispatch(chatSent({ text: draft }));
            }}
          >
            <button
              type="button"
              aria-label="Emoji"
              aria-expanded={picking}
              onClick={() => setPicking(!picking)}
              className="size-11 shrink-0 rounded-lg text-xl hover:bg-cream/15"
            >
              🙂
            </button>
            <input
              value={draft}
              onChange={(e) => dispatch(draftChanged(e.target.value))}
              aria-label="Message"
              placeholder="Say something"
              autoComplete="off"
              className="h-11 min-w-0 flex-1 rounded-lg bg-cream px-3 text-ink"
            />
            <button
              type="submit"
              disabled={!draft.trim() || tooLong}
              className="h-11 rounded-lg bg-gold-400 px-3 font-bold text-ink disabled:opacity-40"
            >
              Send
            </button>
          </form>
        </section>
      )}
      <button
        type="button"
        aria-expanded={open}
        onClick={() => dispatch(chatToggled())}
        className="flex h-11 items-center gap-2 rounded-full bg-gold-400 px-4 font-display font-semibold text-ink shadow-chunky"
      >
        {open ? "Close chat" : "Chat"}{" "}
        {!open && unread > 0 && (
          <span className="rounded-full bg-ruby px-2 text-sm text-white">
            {unread} <span className="sr-only">unread</span>
          </span>
        )}
      </button>
    </div>
  );
}
