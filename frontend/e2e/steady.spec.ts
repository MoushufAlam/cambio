import { expect, test, type Page } from "@playwright/test";

/** Where the things that should stay put are: the table, both piles and the first card of every hand. */
function places(page: Page) {
  return page.evaluate(() => {
    const at = (element: Element) => {
      const box = element.getBoundingClientRect();
      return [box.x, box.y, box.width, box.height].map(Math.round).join(",");
    };
    return Object.fromEntries(
      [".table-grid", '[data-anchor="deck"]', '[data-anchor="discard"]']
        .concat(
          [0, 1, 2, 3].flatMap((i) => [
            `[data-anchor="slot-p_${i}-1"]`,
            `[data-anchor="slot-p_${i}-5"]`,
          ]),
        )
        .map((selector) => [selector, at(document.querySelector(selector)!)]),
    );
  });
}

for (const width of [1400, 1000, 820]) {
  test(`R-TURN-07 nothing on the table moves when buttons, a held card, the ring or a penalty card appear (${width}px)`, async ({
    page,
  }) => {
    await page.setViewportSize({ width, height: 900 });
    // Without movement, so that what is measured is where things really are.
    await page.emulateMedia({ reducedMotion: "reduce" });
    await page.goto("/dev/animations");
    await expect(page.getByRole("button", { name: "Draw a card" })).toBeVisible();
    const start = await places(page);

    for (const move of ["Draw", "Stack time", "Throw", "Wrong stack", "Take discard"]) {
      await page.getByRole("button", { name: move, exact: true }).click();
      await page.waitForTimeout(150);
      expect(await places(page), `after "${move}"`).toEqual(start);
    }
  });
}
