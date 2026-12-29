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
      ["Take discard", 1],
      ["Throw", 1],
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

test("R-TURN-04 B-0009 taking the discard shows the card held beside the hand; it does not land in a slot", async ({
  browser,
  request,
}) => {
  const table = await Table.deal(browser, request, {
    hands: [
      ["ACE_HEARTS", "TWO_HEARTS", "TWO_SPADES", "THREE_HEARTS", "THREE_SPADES"],
      ["FOUR_HEARTS", "FIVE_HEARTS", "SIX_HEARTS", "SEVEN_HEARTS", "EIGHT_HEARTS"],
    ],
    discardTop: "SIX_CLUBS",
    drawPile: ["TWO_DIAMONDS"],
  });
  try {
    for (const n of [1, 2]) {
      // Follow the flying card and remember where it was when it was last seen.
      await table.player(n).evaluate(() => {
        const seen = window as unknown as { last: { x: number; y: number } | null };
        seen.last = null;
        const follow = () => {
          const card = document.querySelector('[data-testid="flights"] > *');
          if (card) {
            const r = card.getBoundingClientRect();
            seen.last = { x: r.x + r.width / 2, y: r.y + r.height / 2 };
          }
          requestAnimationFrame(follow);
        };
        follow();
      });
    }
    await table
      .player(1)
      .getByRole("button", { name: /Take the discard/ })
      .click();

    for (const n of [1, 2]) {
      const page = table.player(n);
      const held = page.locator('[data-anchor^="held-"]');
      await expect(held).toBeVisible();
      // Wait until the card has taken off before waiting for it to land.
      await expect
        .poll(() => page.evaluate(() => (window as unknown as { last: unknown }).last), {
          message: "the card has taken off",
        })
        .not.toBeNull();
      await expect(inTheAir(page)).toHaveCount(0, { timeout: 5000 });
      const spot = (await held.boundingBox())!;
      const last = await page.evaluate(
        () => (window as unknown as { last: { x: number; y: number } }).last,
      );
      expect(Math.abs(last.x - (spot.x + spot.width / 2))).toBeLessThan(25);
      expect(Math.abs(last.y - (spot.y + spot.height / 2))).toBeLessThan(25);
      // Nothing changed in the hand yet: five cards, none of them showing.
      await table.expectHand(n, 1, ["?", "?", "?", "?", "?"]);
    }

    await table.player(1).getByRole("button", { name: "Swap into slot 3" }).click();
    for (const n of [1, 2]) {
      await expect(table.player(n).locator('[data-anchor^="held-"]')).toHaveCount(0);
    }
  } finally {
    await table.close();
  }
});

/** Watches every frame: was the card ever visible at its new place before the flying one had landed there? */
async function watchForEarlyCard(page: Page, spot: string) {
  await page.evaluate((selector) => {
    const seen = window as unknown as { early: number; flew: boolean; done: boolean };
    seen.early = 0;
    seen.flew = false;
    seen.done = false;
    const frame = () => {
      const target = document.querySelector<HTMLElement>(selector);
      const inAir = document.querySelectorAll('[data-testid="flights"] > *').length > 0;
      if (inAir) seen.flew = true;
      // Once it has flown and landed, the card belongs there.
      if (seen.flew && !inAir) seen.done = true;
      if (target && !seen.done && getComputedStyle(target).opacity !== "0") seen.early++;
      requestAnimationFrame(frame);
    };
    requestAnimationFrame(frame);
  }, spot);
}

test("R-TURN-02 B-0011 a drawn card is never seen at its spot before it has flown there", async ({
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
    for (const n of [1, 2]) await watchForEarlyCard(table.player(n), '[data-anchor^="held-"]');

    await table.player(1).getByRole("button", { name: "Draw a card" }).click();

    for (const n of [1, 2]) {
      const page = table.player(n);
      await expect
        .poll(() => page.evaluate(() => (window as unknown as { done: boolean }).done))
        .toBe(true);
      const early = await page.evaluate(() => (window as unknown as { early: number }).early);
      expect(early, `frames on player ${n}'s screen showing the card too soon`).toBe(0);
    }
  } finally {
    await table.close();
  }
});
