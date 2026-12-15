import { act, renderHook } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useConfirm } from "./useConfirm";

beforeEach(() => vi.useFakeTimers());
afterEach(() => vi.useRealTimers());

describe("useConfirm", () => {
  it("the first click only asks; the second click does it", () => {
    const action = vi.fn();
    const { result } = renderHook(() => useConfirm(action));

    act(() => result.current.click());
    expect(action).not.toHaveBeenCalled();
    expect(result.current.asking).toBe(true);

    act(() => result.current.click());
    expect(action).toHaveBeenCalledOnce();
    expect(result.current.asking).toBe(false);
  });

  it("if nobody clicks again it goes back to normal and the next click only asks again", () => {
    const action = vi.fn();
    const { result } = renderHook(() => useConfirm(action, 3000));
    act(() => result.current.click());

    act(() => vi.advanceTimersByTime(3100));
    expect(result.current.asking).toBe(false);

    act(() => result.current.click());
    expect(action).not.toHaveBeenCalled();
  });
});
