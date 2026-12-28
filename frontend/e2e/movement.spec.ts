import { expect, test, type Page } from "@playwright/test";
import { Table } from "./support/table";

test.use({ viewport: { width: 1366, height: 900 } });

/** Counts every card that takes off, and remembers how far the furthest one travelled. */
async function watchFlights(page: Page) {
  await page.evaluate(() => {
    const seen = window as unknown as { flights: number };
    seen.flights = 0;
    new MutationObserver((changes) => {
      for (const change of changes) seen.flights += change.addedNodes.length;
    }).observe(document.querySelector('[data-testid="flights"]')!, { childList: true });
  });
}
const flown = (page: Page) =>
  page.evaluate(() => (window as unknown as { flights: number }).flights);
const inTheAir = (page: Page) => page.getByTestId("flights").locator("> *");

test.describe("step 3.4 cards move", () => {
  test("R-TURN-03 in a real game a draw and a swap fly on both screens, then nothing is left over", async ({
    browser,
    request,
  }) => {
    const table = await Table.deal(browser, request, {
      hands: [
        ["ACE_HEARTS", "TWO_HEARTS", "TWO_SPADES", "THREE_HEARTS", "THREE_SPADES"],
        ["FOUR_HEARTS", "FIVE_HEARTS", "SIX_HEARTS", "SEVEN_HEARTS", "EIGHT_HEARTS"],
      ],
      discardTop: "SIX_CLUBS",
      drawPile: ["TWO_DIAMONDS", "THREE_DIAMONDS"],
    });
    try {
      for (const n of [1, 2]) await watchFlights(table.player(n));
      await table.draw(1);
      await table.player(1).getByRole("button", { name: "Swap into slot 3" }).click();

      for (const n of [1, 2]) {
        // One for the draw, two for the swap (in, and the old card out).
        await expect.poll(() => flown(table.player(n))).toBe(3);
        await expect(inTheAir(table.player(n))).toHaveCount(0, { timeout: 5000 });
        await expect(table.player(n).getByTestId("discard-top")).toHaveText("2 of Spades");
        await table.expectHand(n, 1, ["?", "?", "?", "?", "?"]);
      }
    } finally {
      await table.close();
    }
  });

  test("R-SETUP-03 every button on the preview page moves something and leaves nothing behind", async ({
    page,
  }) => {
    const errors: string[] = [];
    page.on("pageerror", (e) => errors.push(String(e)));
    await page.goto("/dev/animations");
    await expect(page.locator(".table-grid .seat")).toHaveCount(4);
    await watchFlights(page);

    await page.getByRole("button", { name: "Deal", exact: true }).click();
    await expect.poll(() => flown(page)).toBe(20);
    await expect(inTheAir(page)).toHaveCount(0, { timeout: 6000 });

    const expected: [string, number][] = [
      ["Draw", 1],
      ["Swap", 2],
      ["Throw", 1],
      ["Take discard", 1],
      ["Stack", 1],
      ["Wrong stack", 1],
      ["King swap", 2],
      ["Reshuffle", 4],
    ];
    let total = 20;
    for (const [name, cards] of expected) {
      await page.getByRole("button", { name, exact: true }).click();
      total += cards;
      await expect.poll(() => flown(page), { message: name }).toBe(total);
      await expect(inTheAir(page)).toHaveCount(0, { timeout: 5000 });
    }
    await page.getByRole("button", { name: "Cambio", exact: true }).click();
    await expect(page.getByRole("alert").filter({ hasText: "calls Cambio" })).toBeVisible();
    await expect(page.getByRole("alert").filter({ hasText: "calls Cambio" })).toHaveCount(0, {
      timeout: 5000,
    });
    expect(errors).toEqual([]);
  });

  test("someone who asked for less motion sees the result with nothing flying", async ({
    page,
  }) => {
    await page.emulateMedia({ reducedMotion: "reduce" });
    await page.goto("/dev/animations");
    await expect(page.locator(".table-grid .seat")).toHaveCount(4);
    await watchFlights(page);
    await page.getByRole("button", { name: "Deal", exact: true }).click();
    await page.getByRole("button", { name: "Swap", exact: true }).click();
    await page.waitForTimeout(600);
    expect(await flown(page)).toBe(0);
  });
});
