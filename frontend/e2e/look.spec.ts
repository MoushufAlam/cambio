import { expect, test, type Page } from "@playwright/test";
import { Table } from "./support/table";

const SIZES = [
  { name: "laptop", width: 1366, height: 768 },
  { name: "desktop", width: 1920, height: 1080 },
  { name: "tablet", width: 820, height: 1180 },
];

/** Boxes of every hand and of the middle of the table must not cover each other or leave the screen. */
async function expectTidyTable(page: Page, width: number) {
  const boxes = await page
    .locator(".table-grid .seat, .table-grid .table-centre")
    .evaluateAll((els) =>
      els.map((el) => {
        const r = el.getBoundingClientRect();
        return { left: r.left, right: r.right, top: r.top, bottom: r.bottom };
      }),
    );
  for (let i = 0; i < boxes.length; i++) {
    expect(boxes[i].left).toBeGreaterThanOrEqual(0);
    expect(boxes[i].right).toBeLessThanOrEqual(width);
    for (let j = i + 1; j < boxes.length; j++) {
      const [a, b] = [boxes[i], boxes[j]];
      const overlap =
        a.left < b.right - 1 &&
        b.left < a.right - 1 &&
        a.top < b.bottom - 1 &&
        b.top < a.bottom - 1;
      expect(overlap, `box ${i} and box ${j} overlap`).toBe(false);
    }
  }
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(
    width,
  );
}

test.describe("step 3.2 the table and cards", () => {
  for (const size of SIZES) {
    test(`R-SETUP-02 the table stays tidy for 2 to 8 players on a ${size.name} (${size.width}x${size.height})`, async ({
      page,
    }) => {
      await page.setViewportSize(size);
      for (let players = 2; players <= 8; players++) {
        await page.goto(`/dev/table?players=${players}`);
        await expect(page.locator(".table-grid .seat")).toHaveCount(players);
        await expectTidyTable(page, size.width);
        // On a laptop my own hand is on screen without scrolling; 50 px are left for the room header.
        if (size.name === "laptop") {
          const hand = await page.locator('.table-grid .seat[data-side="bottom"]').boundingBox();
          expect(hand!.y + hand!.height, `${players} players`).toBeLessThanOrEqual(
            size.height - 50,
          );
        }
        // I am at the bottom: no other hand is lower than mine.
        const bottoms = await page.locator(".table-grid .seat").evaluateAll((els) =>
          els.map((el) => ({
            side: (el as HTMLElement).dataset.side,
            bottom: el.getBoundingClientRect().bottom,
          })),
        );
        const mine = bottoms.find((b) => b.side === "bottom")!;
        expect(Math.max(...bottoms.map((b) => b.bottom))).toBeLessThanOrEqual(mine.bottom + 1);
        if (process.env.SHOT && [2, 4, 8].includes(players)) {
          await page.screenshot({
            path: `../docs/evidence/T-0032_table-${players}p-${size.name}.png`,
            fullPage: true,
          });
        }
      }
    });
  }

  test("R-SEC-02 D-061 my look changes my cards only, is remembered, and a face-down card says nothing", async ({
    page,
    context,
  }) => {
    await page.goto("/dev/table?players=4");
    const hands = page.getByRole("list", { name: "Hands" });
    await page.getByRole("button", { name: "Change my look" }).click();
    await page.getByRole("button", { name: "Classic", exact: true }).click();
    await page.getByRole("button", { name: "Blue" }).click();

    // The one revealed card and the discard top are drawn by the classic element; face-down cards are not.
    await expect(page.locator(".table-grid playing-card img")).toHaveCount(2);
    await expect(hands.locator("playing-card")).toHaveCount(1);
    const faceDown = await hands.locator("[data-slot]").nth(1).innerHTML();
    expect(faceDown).not.toMatch(/playing-card|cid=|spade|heart|diamond|club|ace|king|queen|jack/i);

    await page.reload();
    await expect(page.locator(".table-grid playing-card img")).toHaveCount(2);
    if (process.env.SHOT)
      await page.screenshot({ path: "../docs/evidence/T-0032_table-classic-blue.png" });

    const other = await (await context.browser()!.newContext()).newPage();
    await other.goto("http://localhost:3000/dev/table?players=4");
    await expect(other.locator(".table-grid playing-card")).toHaveCount(0);
    await other.context().close();
  });

  test("the preview page draws every card", async ({ page }) => {
    const errors: string[] = [];
    page.on("pageerror", (e) => errors.push(String(e)));
    await page.goto("/dev/cards");
    await expect(page.getByRole("heading", { name: "Cards" })).toBeVisible();
    for (const style of ["Candy", "Neon", "Sticker", "Vintage", "Black gold", "Pixel", "Pastel"]) {
      await expect(page.getByRole("heading", { name: style })).toBeVisible();
    }
    if (process.env.SHOT)
      await page.screenshot({ path: "../docs/evidence/T-0032_cards.png", fullPage: true });
    expect(errors).toEqual([]);
  });
});

test("step 3.2 in a real 8-player game on a laptop my own hand is on screen without scrolling", async ({
  browser,
  request,
}) => {
  const ranks = ["TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE"];
  const hands = ranks.map((rank) =>
    ["HEARTS", "SPADES", "DIAMONDS", "CLUBS", null].map((suit) =>
      suit ? `${rank}_${suit}` : null,
    ),
  );
  const table = await Table.deal(browser, request, {
    hands: hands as string[][],
    discardTop: "ACE_HEARTS",
    drawPile: ["KING_HEARTS"],
  });
  try {
    const page = table.player(1);
    await page.setViewportSize({ width: 1366, height: 768 });
    await expect(page.locator(".table-grid .seat")).toHaveCount(8);
    await expect(page.getByRole("button", { name: "Draw a card" })).toBeVisible();
    await page.evaluate(() => window.scrollTo(0, 0));
    const hand = await page.locator('.table-grid .seat[data-side="bottom"]').boundingBox();
    expect(hand!.y + hand!.height).toBeLessThanOrEqual(768);
    if (process.env.SHOT)
      await page.screenshot({ path: "../docs/evidence/T-0032_real-8p-laptop.png" });
  } finally {
    await table.close();
  }
});

test("D-067 the look menu floats over the page: opening it moves nothing, and there is no separate back choice", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1366, height: 768 });
  await page.goto("/dev/table?players=4");
  const table = page.locator(".table-grid");
  const before = await table.boundingBox();

  await page.getByRole("button", { name: "Change my look" }).click();

  await expect(page.getByRole("dialog", { name: "My look" })).toBeVisible();
  expect(await table.boundingBox()).toEqual(before);
  await expect(page.getByRole("button", { name: /back$/i })).toHaveCount(0);
  await page.getByRole("button", { name: "Done" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
});

test("phone sketch: with 8 players everything fits on a phone screen, and real rooms stay blocked", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 700 });
  for (const players of [4, 8]) {
    await page.goto(`/dev/phone?players=${players}`);
    await expect(page.getByRole("button", { name: "Draw a card" })).toBeInViewport({ ratio: 1 });
    await expect(page.locator("main > div").last()).toBeInViewport({ ratio: 1 });
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(
      390,
    );
    const overflow = await page.locator("main").evaluate((m) => m.scrollHeight - m.clientHeight);
    expect(overflow, `${players} players`).toBeLessThanOrEqual(1);
    if (process.env.SHOT)
      await page.screenshot({ path: `../docs/evidence/T-0038_phone-${players}p.png` });
  }
  await page.goto("/");
  await expect(page.getByTestId("device-block")).toBeVisible();
});

test("the table colour covers the whole table on every theme: no box around the emblem", async ({
  page,
}) => {
  await page.goto("/dev/table?players=4");
  for (const table of ["green", "wood", "arcade", "galaxy"]) {
    await page.evaluate(
      (t) => localStorage.setItem("cambio.look", JSON.stringify({ cards: "candy", table: t })),
      table,
    );
    await page.reload();
    await expect(page.locator(".table-grid .seat")).toHaveCount(4);
    // Every background layer needs its own size; a missing one borrows the size of the emblem and draws a box.
    const layers = await page.locator(".table-grid").evaluate((el) => {
      const style = getComputedStyle(el);
      const count = (value: string) => value.split(/,(?![^(]*\))/).length;
      const images = style.backgroundImage.split(
        /,\s*(?=(?:repeating-)?(?:radial|linear)-gradient\(|url\()/,
      ).length;
      return { images, sizes: count(style.backgroundSize) };
    });
    expect(layers.sizes, table).toBe(layers.images);
  }
});

test("the turn glow animates only its strength, which the browser can do smoothly", async ({
  page,
}) => {
  await page.goto("/dev/table?players=4");
  await expect(page.locator(".table-grid .seat[data-turn]")).toHaveCount(1);
  const animated = await page.evaluate(() =>
    document
      .getAnimations()
      .filter((a) => (a as CSSAnimation).animationName === "turn-glow")
      .flatMap((a) => (a.effect as KeyframeEffect).getKeyframes())
      .flatMap((frame) => Object.keys(frame))
      .filter((key) => !["offset", "computedOffset", "easing", "composite"].includes(key)),
  );
  expect([...new Set(animated)]).toEqual(["opacity"]);
});
