import { act, render, screen } from "@testing-library/react";
import { Provider } from "react-redux";
import { describe, expect, it, vi } from "vitest";
import { api } from "@/services/api";
import { saveSession } from "@/services/session";
import { makeStore } from "@/store";
import { fakeSocketFactory } from "@/test/fakeSocket";
import { room } from "@/test/fixtures";
import { RoomPage } from "./RoomPage";

vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn() }) }));
vi.mock("next/link", () => ({
  default: ({ children, href }: { children: React.ReactNode; href: string }) => (
    <a href={href}>{children}</a>
  ),
}));

describe("a refusal belongs to its own room", () => {
  it("R-ROOM-05 the explanation for one room is not shown on another room's page", async () => {
    const fake = fakeSocketFactory();
    const store = makeStore({ socketFactory: fake.factory });
    saveSession({ code: "ABCDE", playerId: "p_1", token: "t" });
    vi.spyOn(api, "getRoom").mockResolvedValue(room(["Asha", "Ravi"]));
    await act(async () => {
      render(
        <Provider store={store}>
          <RoomPage code="ABCDE" />
        </Provider>,
      );
    });
    await act(async () => fake.last().callbacks.onRefused("INVALID_TOKEN"));
    expect(screen.getByRole("alert")).toHaveTextContent("seat in this room is gone");

    await act(async () => {
      render(
        <Provider store={store}>
          <RoomPage code="ZZZZZ" />
        </Provider>,
      );
    });

    expect(screen.getAllByRole("alert")).toHaveLength(1);
    expect(screen.getByRole("form", { name: "Join this room" })).toBeInTheDocument();
  });
});
