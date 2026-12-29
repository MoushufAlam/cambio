import { expect, test, type Page } from "@playwright/test";
import { Table } from "./support/table";

// Step 4.2: refreshing the page in any phase brings back exactly the same screen. Timers are frozen.

const HAND = ["ACE_HEARTS", "TWO_HEARTS", "TWO_SPADES", "THREE_HEARTS", "THREE_SPADES"];
const OTHER = ["NINE_HEARTS", "TEN_HEARTS", "JACK_HEARTS", "QUEEN_HEARTS", "KING_HEARTS"];
const API = `http://localhost:${process.env.E2E_API_PORT ?? "8080"}`;

let table: Table | null = null;

test.afterEach(async () => {
  await table?.close();
  table = null;
});

/** Everything the table says and offers, without the running seconds. */
async function screen(page: Page) {
  await expect(page.locator(".flight")).toHaveCount(0);
  return (await page.locator(".table-grid").ariaSnapshot()).replace(/\b\d+ s\b/g, "n s");
}

async function refreshKeeps(page: Page) {
  const before = await screen(page);
  await page.reload();
  await expect(page.getByRole("region", { name: "Round 1" })).toBeVisible();
  await expect.poll(() => screen(page)).toBe(before);
}

test("R-ROOM-04 a refresh on my turn, holding a card, in stack time, with a power and at the results", async ({
  browser,
  request,
}) => {
  table = await Table.deal(browser, request, {
    hands: [HAND, OTHER],
    discardTop: "SIX_CLUBS",
    drawPile: ["QUEEN_DIAMONDS", "FOUR_DIAMONDS", "FIVE_DIAMONDS"],
  });
  const t = table;
  const both = async () => {
    await refreshKeeps(t.player(1));
    await refreshKeeps(t.player(2));
  };

  await both(); // start of a turn
  await t.draw(1);
  await both(); // holding the drawn card
  await t.throwAway(1);
  await both(); // stack time
  await t.unlockPower(1);
  await both(); // the power prompt

  await t.click(1, "Skip the power");
  await t.quietTurn(2, 1);
  await t.click(1, "Call Cambio");
  for (const n of [1, 2]) {
    const page = t.player(n);
    await expect(t.summary(n)).toContainText("called Cambio");
    const summary = await t.summary(n).innerText();
    await page.reload();
    await expect.poll(() => t.summary(n).innerText()).toBe(summary);
  }
});

test("R-ROOM-04 R-SEC-02 a refresh during the peek shows my two cards again, and only mine", async ({
  browser,
  request,
}) => {
  const post = async (path: string, data: object) =>
    (await request.post(`${API}${path}`, { data })).json();
  const host = await post("/api/rooms", { name: "Asha", settings: { rounds: 1, viewSeconds: 20 } });
  const guest = await post(`/api/rooms/${host.code}/join`, { name: "Ravi" });
  const pages: Page[] = [];
  for (const seat of [host, guest]) {
    const context = await browser.newContext({ viewport: { width: 1366, height: 1000 } });
    await context.addInitScript(([key, value]) => window.localStorage.setItem(key, value), [
      `cambio.session.${host.code}`,
      JSON.stringify({ ...seat, code: host.code }),
    ] as const);
    const page = await context.newPage();
    await page.goto(`/room/${host.code}`);
    pages.push(page);
  }
  await pages[0].getByRole("button", { name: "Start game" }).click();
  const seen = pages[1].getByRole("region", { name: "What you can see" }).getByRole("listitem");
  await expect(seen).toHaveCount(2);
  const cards = async () => (await seen.allInnerTexts()).map((s) => s.replace(/\(\d+ s\)/, ""));
  const before = await cards();

  await pages[1].reload();

  await expect(seen).toHaveCount(2);
  expect(await cards()).toEqual(before);
  for (const page of pages) await page.context().close();
});
