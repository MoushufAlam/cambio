import { expect, test, type Browser, type Page } from "@playwright/test";

const VIEWPORT = { width: 1366, height: 1000 };

async function enter(browser: Browser, code: string | null, name: string): Promise<Page> {
  const page = await (await browser.newContext({ viewport: VIEWPORT })).newPage();
  if (code === null) {
    await page.goto("/");
    const form = page.getByRole("form", { name: "Create a room" });
    await form.getByLabel("Your name").fill(name);
    await form.getByRole("button", { name: "Create room" }).click();
  } else {
    await page.goto(`/room/${code}`);
    const form = page.getByRole("form", { name: "Join this room" });
    await form.getByLabel("Your name").fill(name);
    await form.getByRole("button", { name: "Join room" }).click();
  }
  await expect(page.getByRole("status")).toContainText("Live", { timeout: 15_000 });
  return page;
}

test("R-ROOM-11 the host hands the role to a guest in the lobby and again in the middle of a game", async ({
  browser,
}) => {
  const asha = await enter(browser, null, "Asha");
  const code = (await asha.getByTestId("room-code").getAttribute("aria-label"))!;
  const ravi = await enter(browser, code, "Ravi");
  const meena = await enter(browser, code, "Meena");
  try {
    await expect(ravi.getByRole("button", { name: /^Make .* host$/ })).toHaveCount(0);

    // Lobby: two clicks, and everybody sees the new host at once.
    await asha.getByRole("button", { name: "Make Ravi host" }).click();
    await asha.getByRole("button", { name: "Really make Ravi host" }).click();
    await expect(ravi.getByRole("button", { name: "Start game" })).toBeVisible();
    await expect(asha.getByRole("button", { name: "Start game" })).toHaveCount(0);
    await expect(asha.getByRole("button", { name: /^Make .* host$/ })).toHaveCount(0);
    await expect(
      meena
        .getByRole("list", { name: "Players" })
        .getByRole("listitem")
        .filter({ hasText: "Ravi" }),
    ).toContainText("Host");

    // The new host starts the game; in the middle of it they pass the role on.
    await ravi.getByRole("button", { name: "Start game" }).click();
    for (const page of [asha, ravi, meena]) {
      await expect(page.getByRole("region", { name: "Round 1" })).toBeVisible({ timeout: 10_000 });
    }
    await expect(ravi.getByText("Pass the host role to:")).toBeVisible();
    await expect(asha.getByText("Pass the host role to:")).toHaveCount(0);
    await ravi.getByRole("button", { name: "Make Meena host" }).click();
    await ravi.getByRole("button", { name: "Really make Meena host" }).click();
    await expect(meena.getByText("Pass the host role to:")).toBeVisible();
    await expect(ravi.getByText("Pass the host role to:")).toHaveCount(0);
  } finally {
    for (const page of [asha, ravi, meena]) await page.context().close();
  }
});
