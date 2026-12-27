import { expect, test, type BrowserContext, type Page } from "@playwright/test";

const VIEWPORT = { width: 1366, height: 900 };

/** Two separate browser profiles, like two people on two computers: they do not share saved seats. */
async function twoPlayers(browser: import("@playwright/test").Browser) {
  const hostContext = await browser.newContext({
    viewport: VIEWPORT,
    permissions: ["clipboard-read", "clipboard-write"],
  });
  const guestContext = await browser.newContext({ viewport: VIEWPORT });
  return {
    hostContext,
    guestContext,
    host: await hostContext.newPage(),
    guest: await guestContext.newPage(),
  };
}

async function createRoom(host: Page, name: string): Promise<string> {
  await host.goto("/");
  const form = host.getByRole("form", { name: "Create a room" });
  await form.getByLabel("Your name").fill(name);
  await form.getByRole("button", { name: "Create room" }).click();
  await expect(host.getByRole("status")).toContainText("Live", { timeout: 15_000 });
  return (await host.getByTestId("room-code").getAttribute("aria-label"))!;
}

async function joinByLink(guest: Page, code: string, name: string) {
  await guest.goto(`/room/${code}`);
  const form = guest.getByRole("form", { name: "Join this room" });
  await form.getByLabel("Your name").fill(name);
  await form.getByRole("button", { name: "Join room" }).click();
  await expect(guest.getByRole("status")).toContainText("Live", { timeout: 15_000 });
}

const players = (page: Page) => page.getByRole("list", { name: "Players" });

async function closeBoth(...contexts: BrowserContext[]) {
  for (const context of contexts) await context.close();
}

test.describe("R-ROOM-03 to R-ROOM-05: the live lobby with two real browser windows", () => {
  test("R-ROOM-03 the host creates a room, the guest joins by the invite link, and both see each other at once", async ({
    browser,
  }) => {
    const { hostContext, guestContext, host, guest } = await twoPlayers(browser);
    const code = await createRoom(host, "Asha");
    await expect(players(host)).toContainText("Asha");

    await host.getByRole("button", { name: "Copy invite link" }).click();
    const link = await host.evaluate(() => navigator.clipboard.readText());
    expect(link).toBe(`http://localhost:3000/room/${code}`);
    await guest.goto(link);
    await expect(guest.getByRole("form", { name: "Join this room" })).toBeVisible();
    await guest.getByLabel("Your name").fill("Ravi");
    await guest.getByRole("button", { name: "Join room" }).click();
    await expect(guest.getByRole("status")).toContainText("Live", { timeout: 15_000 });

    await expect(players(host)).toContainText("Ravi", { timeout: 3000 });
    await expect(players(guest)).toContainText("Asha");
    await expect(players(guest)).toContainText("Host");
    await expect(players(host).getByRole("listitem").filter({ hasText: "Ravi" })).toContainText(
      "Online",
    );
    await closeBoth(hostContext, guestContext);
  });

  test("R-ROOM-09 the host changes the rounds and the guest sees it without doing anything", async ({
    browser,
  }) => {
    const { hostContext, guestContext, host, guest } = await twoPlayers(browser);
    const code = await createRoom(host, "Asha");
    await joinByLink(guest, code, "Ravi");
    const rules = guest.getByRole("region", { name: "Game settings" });
    await expect(rules).toContainText("Rounds3");

    await host.getByLabel("Number of rounds").fill("6");
    await host.getByLabel("Turn timer, seconds (0 = off)").fill("0");
    await host.getByRole("button", { name: "Save settings" }).click();

    await expect(rules).toContainText("Rounds6", { timeout: 3000 });
    await expect(rules).toContainText("Turn timerOff");
    await expect(guest.getByRole("button", { name: "Save settings" })).toHaveCount(0);
    await closeBoth(hostContext, guestContext);
  });

  test("R-ROOM-04 a guest who closes the tab shows as offline to the host, and is online again after coming back", async ({
    browser,
  }) => {
    const { hostContext, guestContext, host, guest } = await twoPlayers(browser);
    const code = await createRoom(host, "Asha");
    await joinByLink(guest, code, "Ravi");
    const raviSeat = players(host).getByRole("listitem").filter({ hasText: "Ravi" });
    await expect(raviSeat).toContainText("Online");

    await guest.close();
    await expect(raviSeat).toContainText("Offline", { timeout: 8000 });
    await expect(players(host)).toContainText("Ravi");

    const back = await guestContext.newPage();
    await back.goto(`/room/${code}`);
    await expect(back.getByRole("status")).toContainText("Live", { timeout: 15_000 });
    await expect(raviSeat).toContainText("Online", { timeout: 5000 });
    await expect(players(back)).toContainText("You");
    await closeBoth(hostContext, guestContext);
  });

  test("R-ROOM-04 refreshing the page keeps my seat: no second join, same name, live again", async ({
    browser,
  }) => {
    const { hostContext, guestContext, host, guest } = await twoPlayers(browser);
    const code = await createRoom(host, "Asha");
    await joinByLink(guest, code, "Ravi");

    await guest.reload();

    await expect(guest.getByRole("status")).toContainText("Live", { timeout: 15_000 });
    await expect(players(guest).getByRole("listitem").filter({ hasText: "Ravi" })).toContainText(
      "You",
    );
    await expect(players(host).getByRole("listitem").filter({ hasText: "Ravi" })).toHaveCount(1);
    await closeBoth(hostContext, guestContext);
  });

  test("R-ROOM-01 the host cannot start alone, and can start with two players: both see the game start", async ({
    browser,
  }) => {
    const { hostContext, guestContext, host, guest } = await twoPlayers(browser);
    const code = await createRoom(host, "Asha");
    await expect(host.getByRole("button", { name: "Start game" })).toBeDisabled();
    await expect(host.getByText("Waiting for at least 2 players.")).toBeVisible();

    await joinByLink(guest, code, "Ravi");
    await expect(guest.getByRole("button", { name: "Start game" })).toHaveCount(0);
    await expect(guest.getByText(/Waiting for the host/)).toBeVisible();
    await expect(host.getByRole("button", { name: "Start game" })).toBeEnabled();
    await host.getByRole("button", { name: "Start game" }).click();

    // The table replaces the lobby for both players (step 2.6); the rules are hidden while a round runs.
    await expect(host.getByRole("region", { name: "Round 1" })).toBeVisible({ timeout: 5000 });
    await expect(guest.getByRole("region", { name: "Round 1" })).toBeVisible({ timeout: 5000 });
    await expect(host.getByLabel("Number of rounds")).toHaveCount(0);
    await closeBoth(hostContext, guestContext);
  });

  test("R-ROOM-05 when the host leaves, the guest becomes host and the leaver is back on the home page", async ({
    browser,
  }) => {
    const { hostContext, guestContext, host, guest } = await twoPlayers(browser);
    const code = await createRoom(host, "Asha");
    await joinByLink(guest, code, "Ravi");

    await host.getByRole("button", { name: "Leave room" }).click();

    await expect(host).toHaveURL("/");
    await expect(guest.getByRole("button", { name: "Start game" })).toBeVisible({ timeout: 5000 });
    await expect(players(guest)).not.toContainText("Asha");
    await expect(players(guest).getByRole("listitem").filter({ hasText: "Ravi" })).toContainText(
      "Host",
    );
    await host.goto(`/room/${code}`);
    await expect(host.getByRole("form", { name: "Join this room" })).toBeVisible();
    await closeBoth(hostContext, guestContext);
  });

  test("R-ROOM-03 a full room refuses the ninth person with a clear message", async ({
    browser,
  }) => {
    const { hostContext, guestContext, host, guest } = await twoPlayers(browser);
    const code = await createRoom(host, "Asha");
    for (let i = 2; i <= 8; i++) {
      await host.request.post(
        `http://localhost:${process.env.E2E_API_PORT ?? "8080"}/api/rooms/` + code + "/join",
        {
          data: { name: `Player${i}` },
        },
      );
    }
    await expect(players(host)).toContainText("Player8", { timeout: 3000 });

    await guest.goto(`/room/${code}`);
    const form = guest.getByRole("form", { name: "Join this room" });
    await form.getByLabel("Your name").fill("Late");
    await form.getByRole("button", { name: "Join room" }).click();

    await expect(form.getByRole("alert")).toContainText("full");
    await closeBoth(hostContext, guestContext);
  });
});
