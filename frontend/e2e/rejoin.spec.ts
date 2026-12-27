import { expect, test, type Browser, type Page } from "@playwright/test";

// B-0006: a host who closes the tab must be able to come back, and a host who never comes back must not
// leave the room stuck. The browser keeps the seat; the home page offers the way back.

const VIEWPORT = { width: 1366, height: 900 };

async function newPlayer(browser: Browser) {
  const context = await browser.newContext({ viewport: VIEWPORT });
  return { context, page: await context.newPage() };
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

test.describe("B-0006 coming back to a room", () => {
  test("R-ROOM-04 R-ROOM-10 the host locks the room, closes the tab, and gets back in from the home page", async ({
    browser,
  }) => {
    const { context, page: host } = await newPlayer(browser);
    const code = await createRoom(host, "Asha");
    await host.getByRole("button", { name: "Lock room" }).click();
    await expect(host.getByRole("button", { name: "Unlock room" })).toBeVisible();

    await host.close();
    const back = await context.newPage();
    await back.goto("/");
    await back.getByRole("link", { name: `Back to room ${code}` }).click();

    await expect(back.getByRole("status")).toContainText("Live", { timeout: 15_000 });
    await expect(back.getByRole("button", { name: "Unlock room" })).toBeVisible();
    await expect(back.getByRole("list", { name: "Players" })).toContainText("Host");
    await context.close();
  });

  test("R-ROOM-04 typing the room code on the home page also gets the host back in, even though the room is locked", async ({
    browser,
  }) => {
    const { context, page: host } = await newPlayer(browser);
    const code = await createRoom(host, "Asha");
    await host.getByRole("button", { name: "Lock room" }).click();
    await expect(host.getByRole("button", { name: "Unlock room" })).toBeVisible();
    await host.close();

    const back = await context.newPage();
    await back.goto("/");
    const form = back.getByRole("form", { name: "Join a room" });
    await form.getByLabel("Room code").fill(code);
    await form.getByRole("button", { name: "Join room" }).click();

    await expect(back.getByRole("status")).toContainText("Live", { timeout: 15_000 });
    await expect(back.getByRole("button", { name: "Unlock room" })).toBeVisible();
    await context.close();
  });

  test("R-ROOM-05 a host who closes the tab and stays away hands the room to a guest, who can start; the host returns as a normal player", async ({
    browser,
  }) => {
    test.setTimeout(120_000);
    const hostSide = await newPlayer(browser);
    const guestSide = await newPlayer(browser);
    const host = hostSide.page;
    const guest = guestSide.page;
    const code = await createRoom(host, "Asha");
    await host.getByLabel("Time to come back after a disconnect, seconds (30 to 600)").fill("30");
    await host.getByRole("button", { name: "Save settings" }).click();
    await joinByLink(guest, code, "Ravi");
    await expect(guest.getByRole("button", { name: "Start game" })).toHaveCount(0);

    await host.close();

    // After the 30 seconds the guest becomes host and can start.
    await expect(guest.getByRole("button", { name: "Start game" })).toBeVisible({
      timeout: 60_000,
    });
    await expect(
      guest
        .getByRole("list", { name: "Players" })
        .getByRole("listitem")
        .filter({ hasText: "Ravi" }),
    ).toContainText("Host");

    // The old host comes back: still in the room, no longer host.
    const back = await hostSide.context.newPage();
    await back.goto("/");
    await back.getByRole("link", { name: `Back to room ${code}` }).click();
    await expect(back.getByRole("status")).toContainText("Live", { timeout: 15_000 });
    await expect(back.getByRole("button", { name: "Start game" })).toHaveCount(0);
    await expect(
      back.getByRole("list", { name: "Players" }).getByRole("listitem").filter({ hasText: "Asha" }),
    ).toContainText("You");
    await expect(back.getByRole("button", { name: "Lock room" })).toHaveCount(0);

    await guest.getByRole("button", { name: "Start game" }).click();
    for (const page of [guest, back]) {
      await expect(page.getByRole("region", { name: "Round 1" })).toBeVisible({ timeout: 10_000 });
    }
    await hostSide.context.close();
    await guestSide.context.close();
  });
});
