"use client";

import { useState, type FormEvent } from "react";
import { errorText } from "@/lib/errorText";
import { api } from "@/services/api";
import { useEnterRoom } from "./useJoinedRoom";

export function JoinRoomForm() {
  const enterRoom = useEnterRoom();
  const [name, setName] = useState("");
  const [code, setCode] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      enterRoom(await api.joinRoom(code.trim().toUpperCase(), name));
    } catch (failure) {
      setError(errorText(failure));
      setBusy(false);
    }
  }

  return (
    <form
      onSubmit={submit}
      className="flex flex-col gap-3 rounded border p-4"
      aria-label="Join a room"
    >
      <h2 className="text-xl font-semibold">Join a room</h2>
      <label className="flex flex-col">
        Your name
        <input
          className="rounded border p-2"
          value={name}
          maxLength={20}
          onChange={(e) => setName(e.target.value)}
        />
      </label>
      <label className="flex flex-col">
        Room code
        <input
          className="rounded border p-2 uppercase"
          value={code}
          autoCapitalize="characters"
          autoComplete="off"
          onChange={(e) => setCode(e.target.value.replace(/\s/g, ""))}
        />
      </label>
      {error && (
        <p role="alert" className="text-red-700">
          {error}
        </p>
      )}
      <button className="rounded bg-blue-700 p-2 text-white disabled:opacity-50" disabled={busy}>
        Join room
      </button>
    </form>
  );
}
