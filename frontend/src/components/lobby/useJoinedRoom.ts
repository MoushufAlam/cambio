"use client";

import { useRouter } from "next/navigation";
import { saveSession } from "@/services/session";
import { sessionStarted } from "@/store/roomSlice";
import { useAppDispatch } from "@/store/hooks";
import type { RoomAccess } from "@/types/api";

/** After creating or joining: remember who I am and go to the room's page. */
export function useEnterRoom() {
  const dispatch = useAppDispatch();
  const router = useRouter();
  return (access: RoomAccess) => {
    saveSession(access);
    dispatch(sessionStarted(access));
    router.push(`/room/${access.code}`);
  };
}
