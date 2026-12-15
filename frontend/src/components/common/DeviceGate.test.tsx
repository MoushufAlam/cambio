import { act, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { DeviceGate } from "./DeviceGate";

function setScreen(width: number, height: number, coarse: boolean) {
  Object.defineProperty(window, "innerWidth", { value: width, configurable: true });
  Object.defineProperty(window, "innerHeight", { value: height, configurable: true });
  vi.stubGlobal(
    "matchMedia",
    vi.fn().mockImplementation(() => ({
      matches: coarse,
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
    })),
  );
}

afterEach(() => vi.unstubAllGlobals());

describe("R-ROOM-07 DeviceGate", () => {
  it("R-ROOM-07 shows the block message on a phone and hides the page", () => {
    setScreen(390, 844, true);
    render(
      <DeviceGate>
        <p>the game</p>
      </DeviceGate>,
    );

    expect(screen.getByTestId("device-block")).toHaveTextContent("bigger screen");
    expect(screen.queryByText("the game")).not.toBeInTheDocument();
  });

  it("R-ROOM-07 shows the page on a laptop", () => {
    setScreen(1366, 768, false);
    render(
      <DeviceGate>
        <p>the game</p>
      </DeviceGate>,
    );

    expect(screen.getByText("the game")).toBeInTheDocument();
    expect(screen.queryByTestId("device-block")).not.toBeInTheDocument();
  });

  it("R-ROOM-07 reacts when the window is made narrower and wider again", () => {
    setScreen(1366, 768, false);
    render(
      <DeviceGate>
        <p>the game</p>
      </DeviceGate>,
    );

    act(() => {
      setScreen(600, 768, false);
      window.dispatchEvent(new Event("resize"));
    });
    expect(screen.getByTestId("device-block")).toBeInTheDocument();

    act(() => {
      setScreen(1000, 768, false);
      window.dispatchEvent(new Event("resize"));
    });
    expect(screen.getByText("the game")).toBeInTheDocument();
  });
});
