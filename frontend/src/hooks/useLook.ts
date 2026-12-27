"use client";

import { useSyncExternalStore } from "react";
import { DEFAULT_LOOK, readLook, subscribeLook } from "@/lib/look";

/** My look, updated everywhere on the page as soon as I change it. */
export const useLook = () => useSyncExternalStore(subscribeLook, readLook, () => DEFAULT_LOOK);
