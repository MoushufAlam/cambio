"use client";

import { EmoteBubble, type Emotes } from "@/components/chat/EmoteBubble";
import { avatarColor, initials } from "@/lib/avatar";
import { useConfirm } from "@/hooks/useConfirm";
import { useLook } from "@/hooks/useLook";
import { TABLES } from "@/lib/look";
import type { PlayerInfo, RoomInfo } from "@/types/api";

interface Props {
  room: RoomInfo;
  me: string | null;
  /** Only given to the host: removes somebody else from the room (R-ROOM-10). */
  onRemove?: (playerId: string) => void;
  /** Only given to the host: hands the host role to somebody else (R-ROOM-11). */
  onMakeHost?: (playerId: string) => void;
  /** Quick emotes floating over seats right now. */
  emotes?: Emotes;
}

/** Who is at the table: avatar, name, host and you badges, and whether each person is online right now. */
export function PlayersTable({ room, me, onRemove, onMakeHost, emotes }: Props) {
  const empty = Math.max(0, room.capacity - room.players.length);
  const felt = TABLES[useLook().table];
  return (
    // The same table I picked for the game (D-061), in the round shape of the waiting room.
    <div
      className="table-top table-oval mx-auto w-full max-w-3xl"
      data-pattern={felt.pattern}
      style={
        { "--felt-from": felt.from, "--felt-to": felt.to, "--rim": felt.rim } as React.CSSProperties
      }
    >
      <p className="mb-5 text-center font-display text-2xl text-gold-300">
        {room.players.length} of {room.capacity} at the table
      </p>
      <ul aria-label="Players" className="flex flex-wrap items-start justify-center gap-4">
        {room.players.map((p, i) => (
          <Seat
            key={p.playerId}
            player={p}
            seat={i}
            emote={emotes?.[p.playerId]}
            isMe={p.playerId === me}
            onRemove={onRemove && p.playerId !== me ? () => onRemove(p.playerId) : undefined}
            onMakeHost={onMakeHost && p.playerId !== me ? () => onMakeHost(p.playerId) : undefined}
          />
        ))}
        {Array.from({ length: empty }, (_, i) => (
          <li key={`empty-${i}`} aria-hidden="true" className="w-24">
            <div className="mx-auto grid size-16 place-items-center rounded-full border-2 border-dashed border-cream/30 text-cream/30">
              +
            </div>
          </li>
        ))}
      </ul>
    </div>
  );
}

function Seat({
  player,
  seat,
  isMe,
  onRemove,
  onMakeHost,
  emote,
}: {
  emote?: Emotes[string];
  player: PlayerInfo;
  seat: number;
  isMe: boolean;
  onRemove?: () => void;
  onMakeHost?: () => void;
}) {
  return (
    <li className="relative flex w-24 flex-col items-center gap-1 text-center">
      <EmoteBubble shown={emote} />
      <span
        aria-hidden="true"
        className="relative grid size-16 place-items-center rounded-full font-display text-2xl font-bold text-ink shadow-card ring-4 ring-cream/80"
        style={{ backgroundColor: avatarColor(seat) }}
      >
        {initials(player.name)}
        <span
          aria-hidden="true"
          className={`absolute -right-1 -bottom-1 size-5 rounded-full ring-4 ring-felt-700 ${player.connected ? "bg-[#3ddc84]" : "bg-[#8a8f8c]"}`}
        />
      </span>
      <span className="max-w-full truncate font-bold">{player.name}</span>
      <span className="flex flex-wrap justify-center gap-1 text-xs font-bold">
        {player.host && <span className="rounded-full bg-gold-400 px-2 py-0.5 text-ink">Host</span>}
        {isMe && <span className="rounded-full bg-cream px-2 py-0.5 text-ink">You</span>}
        <span
          className={`rounded-full px-2 py-0.5 ${player.connected ? "bg-felt-500 text-white" : "bg-black/30 text-cream-200"}`}
        >
          {player.connected ? "Online" : "Offline"}
        </span>
      </span>
      {onMakeHost && <MakeHostButton name={player.name} onConfirm={onMakeHost} />}
      {onRemove && <RemoveButton name={player.name} onConfirm={onRemove} />}
    </li>
  );
}

/** Two clicks, so a mis-click cannot hand the room over by accident (R-ROOM-11). */
export function MakeHostButton({ name, onConfirm }: { name: string; onConfirm: () => void }) {
  const { asking, click } = useConfirm(onConfirm);
  return (
    <button
      type="button"
      onClick={click}
      aria-label={asking ? `Really make ${name} host` : `Make ${name} host`}
      className={`min-h-11 min-w-11 rounded-full px-3 text-xs font-bold ${asking ? "bg-gold-400 text-ink" : "bg-black/30 text-cream-200 hover:bg-gold-400/60"}`}
    >
      {asking ? "Sure?" : "Make host"}
    </button>
  );
}

/** Two clicks, so a mis-click cannot throw a friend out. */
export function RemoveButton({ name, onConfirm }: { name: string; onConfirm: () => void }) {
  const { asking, click } = useConfirm(onConfirm);
  return (
    <button
      type="button"
      onClick={click}
      aria-label={asking ? `Really remove ${name}` : `Remove ${name}`}
      className={`min-h-11 min-w-11 rounded-full px-3 text-xs font-bold ${asking ? "bg-ruby text-white" : "bg-black/30 text-cream-200 hover:bg-ruby/60"}`}
    >
      {asking ? "Sure?" : "Remove"}
    </button>
  );
}
