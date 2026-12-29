import { expect, test, type Page } from "@playwright/test";
import { Table } from "./support/table";

// Step 4.3: looking away while a card is showing hides it and tells the table.

let table: Table | null = null;

test.afterEach(async () => {
  await table?.close();
  table = null;
});

const revealed = (page: Page) =>
  page.getByRole("region", { name: "What you can see" }).getByRole("listitem");

const LEAVE: Record<string, (page: Page) => Promise<unknown>> = {
  "switching tab": (page) =>
    page.evaluate(() => {
      Object.defineProperty(document, "visibilityState", { value: "hidden", configurable: true });
      document.dispatchEvent(new Event("visibilitychange"));
    }),
  "clicking another window": (page) => page.evaluate(() => window.dispatchEvent(new Event("blur"))),
  PrintScreen: (page) =>
    page.evaluate(() => window.dispatchEvent(new KeyboardEvent("keyup", { key: "PrintScreen" }))),
};

for (const [how, leave] of Object.entries(LEAVE)) {
  test(`R-PEEK-04 ${how} during a Queen view hides the card and tells the other player`, async ({
    browser,
    request,
  }) => {
    table = await Table.deal(browser, request, {
      hands: [
        ["ACE_HEARTS", "TWO_HEARTS", "TWO_SPADES", "THREE_HEARTS", "THREE_SPADES"],
        ["NINE_HEARTS", "TEN_HEARTS", "JACK_HEARTS", "QUEEN_HEARTS", "KING_HEARTS"],
      ],
      discardTop: "SIX_CLUBS",
      drawPile: ["QUEEN_DIAMONDS", "FOUR_DIAMONDS"],
    });
    const [me, other] = [table.player(1), table.player(2)];
    await table.draw(1);
    await table.throwAway(1);
    await table.unlockPower(1);
    await table.click(1, "Look at your slot 3");
    await expect(revealed(me)).toContainText("2 of Spades");

    await leave(me);

    await expect(revealed(me)).toHaveCount(0);
    await expect(me.getByText("2 of Spades")).toHaveCount(0);
    await expect(other.getByText("Player 1 left the screen during a reveal")).toBeVisible();
    await expect(other.getByText("2 of Spades")).toHaveCount(0);
  });
}

test("R-PEEK-04 looking away during the peek hides both cards, and a refresh does not bring them back", async ({
  browser,
  request,
}) => {
  const api = `http://localhost:${process.env.E2E_API_PORT ?? "8080"}`;
  const post = async (path: string, data: object) =>
    (await request.post(`${api}${path}`, { data })).json();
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
  const [asha, ravi] = pages;
  await asha.getByRole("button", { name: "Start game" }).click();
  await expect(revealed(ravi)).toHaveCount(2);

  await LEAVE["switching tab"](ravi);

  await expect(revealed(ravi)).toHaveCount(0);
  await expect(asha.getByText("Ravi left the screen during a reveal")).toBeVisible();
  await ravi.reload();
  await expect(ravi.locator(".table-grid .seat")).toHaveCount(2);
  await expect(revealed(ravi)).toHaveCount(0);
  for (const page of pages) await page.context().close();
});
