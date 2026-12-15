"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";

/** The room code on tiles, with a way to copy the code or a link that opens straight into this room. */
export function InviteBar({ code }: { code: string }) {
  return (
    <section aria-label="Invite code" className="rise flex flex-col items-center gap-3">
      <p className="text-lg font-bold text-cream-200">Room code: share it with your friends</p>
      <div className="flex items-center gap-2" data-testid="room-code" aria-label={code}>
        {[...code].map((letter, i) => (
          <span
            key={i}
            aria-hidden="true"
            className="grid size-16 place-items-center rounded-xl bg-cream font-display text-5xl font-bold text-ink shadow-card sm:size-20 sm:text-6xl"
          >
            {letter}
          </span>
        ))}
      </div>
      <div className="flex gap-3">
        <CopyButton label="Copy code" done="Code copied!" text={() => code} />
        <CopyButton
          label="Copy invite link"
          done="Link copied!"
          text={() => `${window.location.origin}/room/${code}`}
        />
      </div>
    </section>
  );
}

function CopyButton({ label, done, text }: { label: string; done: string; text: () => string }) {
  const [copied, setCopied] = useState(false);
  async function copy() {
    try {
      await navigator.clipboard.writeText(text());
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      // Some browsers refuse; the code is on screen anyway.
    }
  }
  return (
    <Button look="secondary" onClick={copy} type="button" className="text-base">
      {copied ? done : label}
    </Button>
  );
}
