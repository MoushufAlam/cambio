import { expect, test, type Browser, type Page } from "@playwright/test";

const VIEWPORT = { width: 1366, height: 900 };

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

async function twoPlayers(browser: Browser) {
  const hostContext = await browser.newContext({ viewport: VIEWPORT });
  const guestContext = await browser.newContext({ viewport: VIEWPORT });
  return {
    hostContext,
    guestContext,
    host: await hostContext.newPage(),
    guest: await guestContext.newPage(),
  };
}

test.describe("R-ROOM-10 and R-ROOM-04: removing people, locking the room, and coming back after a drop", () => {
  test("R-ROOM-10 the host removes a guest with two clicks and the guest is told", async ({
    browser,
  }) => {
    const { hostContext, guestContext, host, guest } = await twoPlayers(browser);
    const code = await createRoom(host, "Asha");
    await joinByLink(guest, code, "Ravi");
    await expect(host.getByRole("list", { name: "Players" })).toContainText("Ravi");
    await expect(guest.getByRole("button", { name: /^Remove/ })).toHaveCount(0);

    await host.getByRole("button", { name: "Remove Ravi" }).click();
    await expect(host.getByRole("list", { name: "Players" })).toContainText("Ravi");
    await host.getByRole("button", { name: "Really remove Ravi" }).click();

    await expect(host.getByRole("list", { name: "Players" })).not.toContainText("Ravi", {
      timeout: 5000,
    });
    // Which of the two intended messages shows depends on whether the removal notice or the refused
    // reconnect arrives first, so it differs between a fast local network and the internet (D-056).
    await expect(
      guest
        .getByRole("alert")
        .filter({ hasText: /no longer in this room|seat in this room is gone/ }),
    ).toBeVisible({
      timeout: 5000,
    });
    await expect(guest.getByRole("list", { name: "Players" })).toHaveCount(0);
    await hostContext.close();
    await guestContext.close();
  });

  test("R-ROOM-10 a locked room refuses a newcomer and opens again when unlocked", async ({
    browser,
  }) => {
    const { hostContext, guestContext, host, guest } = await twoPlayers(browser);
    const code = await createRoom(host, "Asha");
    await host.getByRole("button", { name: "Lock room" }).click();
    await expect(host.getByRole("button", { name: "Unlock room" })).toBeVisible();

    await guest.goto(`/room/${code}`);
    const form = guest.getByRole("form", { name: "Join this room" });
    await form.getByLabel("Your name").fill("Ravi");
    await form.getByRole("button", { name: "Join room" }).click();
    await expect(guest.getByText(/host has locked this room/i)).toBeVisible();

    await host.getByRole("button", { name: "Unlock room" }).click();
    await form.getByRole("button", { name: "Join room" }).click();
    await expect(guest.getByRole("status")).toContainText("Live", { timeout: 15_000 });
    await hostContext.close();
    await guestContext.close();
  });

  test("R-ROOM-04 a guest whose window closes mid-game gets a visible countdown, the host adds time, and coming back clears it", async ({
    browser,
  }) => {
    const { hostContext, guestContext, host, guest } = await twoPlayers(browser);
    const code = await createRoom(host, "Asha");
    await joinByLink(guest, code, "Ravi");
    await host.getByRole("button", { name: "Start game" }).click();
    await expect(host.getByRole("region", { name: "At the table" })).toBeVisible({
      timeout: 10_000,
    });

    // Ravi's connection drops without leaving (the browser goes offline).
    await guestContext.setOffline(true);
    await guest.close();
    const warning = host.getByRole("status").filter({ hasText: "lost their connection" });
    await expect(warning).toBeVisible({ timeout: 15_000 });
    await expect(warning).toContainText(/\b([1-5]?\d|60) s\b/);

    await warning.getByRole("button", { name: "Give 60 s more" }).click();
    await expect(warning).toContainText(/\b(6\d|1[01]\d|120) s\b/, { timeout: 5000 });

    // Ravi comes back in a fresh tab of the same browser profile (saved seat).
    await guestContext.setOffline(false);
    const back = await guestContext.newPage();
    await back.goto(`/room/${code}`);
    await expect(back.getByRole("status").first()).toContainText("Live", { timeout: 15_000 });
    await expect(host.getByText("lost their connection")).toHaveCount(0, { timeout: 10_000 });
    await hostContext.close();
    await guestContext.close();
  });
});
