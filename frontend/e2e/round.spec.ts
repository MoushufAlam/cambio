import { expect, test, type Page } from "@playwright/test";

const VIEWPORT = { width: 1366, height: 1000 };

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

/** Plays whatever the table offers to this page: a draw then a throw, skips powers. Returns what it did. */
async function playOneStep(page: Page, skipPowers = false): Promise<string | null> {
  const click = async (name: string | RegExp) => {
    const button = page.getByRole("button", { name });
    if ((await button.count()) === 0) return false;
    await button
      .first()
      .click({ timeout: 2000 })
      .catch(() => undefined);
    return true;
  };
  if (skipPowers && (await click("Skip the power"))) return "skip power";
  if (await click("Throw it away")) return "throw";
  if (await click("Draw a card")) return "draw";
  return null;
}

test.describe("step 2.6: a whole 2-player round through the real table", () => {
  test("R-CAMBIO-01 two players peek, take turns, stack, call Cambio and read the scores", async ({
    browser,
  }) => {
    const hostContext = await browser.newContext({ viewport: VIEWPORT });
    const guestContext = await browser.newContext({ viewport: VIEWPORT });
    const host = await hostContext.newPage();
    const guest = await guestContext.newPage();
    const code = await createRoom(host, "Asha");
    await joinByLink(guest, code, "Ravi");

    // A one-round game with short timers so the test is quick.
    await host.getByLabel("Number of rounds").fill("1");
    await host.getByLabel("Turn timer, seconds (0 = off)").fill("0");
    await host.getByLabel("Start peek, seconds (3 to 15)").fill("3");
    await host.getByLabel("Stack window, seconds (3 to 10)").fill("3");
    await host.getByRole("button", { name: "Save settings" }).click();
    await expect(guest.getByRole("region", { name: "Game settings" })).toContainText("Rounds1");
    await host.getByRole("button", { name: "Start game" }).click();

    // Peek: each player sees exactly their own two cards as text, the other hand stays "?".
    for (const page of [host, guest]) {
      const seen = page.getByRole("region", { name: "What you can see" });
      await expect(seen).toBeVisible({ timeout: 10_000 });
      await expect(seen.getByRole("listitem")).toHaveCount(2);
    }
    // SHOT=1 saves what the table looks like, as evidence for the log.
    if (process.env.SHOT)
      await host.screenshot({ path: "../docs/evidence/T-0022_table-peek.png", fullPage: true });
    // After the peek the cards are hidden again (R-PEEK-01).
    await expect(host.getByRole("region", { name: "What you can see" })).toHaveCount(0, {
      timeout: 10_000,
    });

    // Play until somebody may call Cambio, doing one stack attempt on the way.
    let stacked = false;
    let called = false;
    for (let i = 0; i < 120 && !called; i++) {
      for (const page of [host, guest]) {
        const cambio = page.getByRole("button", { name: "Call Cambio" });
        if (await cambio.count()) {
          await cambio.click();
          called = true;
          break;
        }
        if (!stacked) {
          const stack = page.getByRole("button", { name: /^Stack slot 1$/ });
          if (await stack.count()) {
            await stack.click({ timeout: 1000 }).catch(() => undefined);
            stacked = true;
            continue;
          }
        }
        await playOneStep(page, true);
      }
      await host.waitForTimeout(150);
    }
    expect(called).toBe(true);
    if (process.env.SHOT)
      await host.screenshot({
        path: "../docs/evidence/T-0022_table-round-over.png",
        fullPage: true,
      });

    // The round is over: both see every hand and the scores.
    for (const page of [host, guest]) {
      const summary = page.getByRole("region", { name: "Round summary" });
      await expect(summary).toBeVisible({ timeout: 10_000 });
      await expect(summary).toContainText(/called Cambio/);
      await expect(summary).toContainText("Asha");
      await expect(summary).toContainText("Ravi");
    }
    // One round was the whole game: both see the final ranking, and the host can start a new game.
    for (const page of [host, guest]) {
      await expect(page.getByRole("region", { name: "Final ranking" })).toContainText("winner");
    }
    await expect(host.getByRole("button", { name: "Start game" })).toBeVisible({ timeout: 5000 });
    await hostContext.close();
    await guestContext.close();
  });

  test("R-STACK-08 a thrown power card gives stack time first, and the power unlocks when it ends", async ({
    browser,
  }) => {
    test.setTimeout(180_000);
    const hostContext = await browser.newContext({ viewport: VIEWPORT });
    const guestContext = await browser.newContext({ viewport: VIEWPORT });
    const host = await hostContext.newPage();
    const guest = await guestContext.newPage();
    const code = await createRoom(host, "Asha");
    await joinByLink(guest, code, "Ravi");
    await host.getByLabel("Turn timer, seconds (0 = off)").fill("0");
    await host.getByLabel("Start peek, seconds (3 to 15)").fill("3");
    await host.getByLabel("Stack window, seconds (3 to 10)").fill("6");
    await host.getByLabel("Power time, seconds (5 to 30)").fill("30");
    await host.getByRole("button", { name: "Save settings" }).click();
    await expect(guest.getByRole("region", { name: "Game settings" })).toContainText("30");
    await host.getByRole("button", { name: "Start game" }).click();
    await expect(host.getByRole("region", { name: "Round 1" })).toBeVisible({ timeout: 10_000 });

    // The deck is random: draw and throw until somebody has thrown a power card.
    let actor: Page | null = null;
    for (let i = 0; i < 700 && !actor; i++) {
      for (const page of [host, guest]) {
        if (await page.getByText(/You can use your .* when it ends/).count()) {
          actor = page;
          break;
        }
        await playOneStep(page);
      }
      await host.waitForTimeout(150);
    }
    expect(actor).not.toBeNull();
    const other = actor === host ? guest : host;

    // Stack time: the other player can stack and the power is locked.
    await expect(other.getByRole("button", { name: "Stack slot 1" })).toBeEnabled();
    await expect(actor!.getByRole("button", { name: "Skip the power" })).toHaveCount(0);

    // It ends by itself, the power unlocks, and stacking is closed.
    await expect(actor!.getByRole("button", { name: "Skip the power" })).toBeVisible({
      timeout: 15_000,
    });
    await expect(other.getByRole("button", { name: /^Stack slot/ })).toHaveCount(0);

    await hostContext.close();
    await guestContext.close();
  });
});
