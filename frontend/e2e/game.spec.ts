import { expect, test, type APIRequestContext, type Browser, type Page } from "@playwright/test";
import { hidden, Table, type Deal } from "./support/table";

// Step 2.7: whole scenarios with every player in their own browser, on the real room page and the real
// backend. Cards are chosen and timers are frozen, so every run is the same.

const LOW = ["ACE_HEARTS", "TWO_HEARTS", "TWO_SPADES", "THREE_HEARTS", "THREE_SPADES"]; // 11 points
const MID = ["FOUR_HEARTS", "FIVE_HEARTS", "SIX_HEARTS", "SEVEN_HEARTS", "EIGHT_HEARTS"]; // 30 points
const HIGH = ["NINE_HEARTS", "TEN_HEARTS", "JACK_HEARTS", "QUEEN_HEARTS", "KING_HEARTS"]; // 49 points
const TOP = "SIX_CLUBS";

let table: Table | null = null;

test.afterEach(async () => {
  await table?.close();
  table = null;
});

async function deal(browser: Browser, request: APIRequestContext, cards: Omit<Deal, "discardTop">) {
  table = await Table.deal(browser, request, { discardTop: TOP, ...cards });
  return table;
}

test.describe("Cambio calls and scoring", () => {
  test("R-CAMBIO-04 R-CAMBIO-05 R-SCORE-04 three players play a circle and a correct Cambio is scored", async ({
    browser,
    request,
  }) => {
    const t = await deal(browser, request, {
      hands: [LOW, MID, HIGH],
      drawPile: ["TWO_DIAMONDS", "THREE_DIAMONDS", "FOUR_DIAMONDS"],
    });
    await t.quietTurn(1, 2);
    await t.quietTurn(2, 3);
    await t.quietTurn(3, 1);
    for (const viewer of [1, 2, 3]) {
      for (const owner of [1, 2, 3]) await t.expectHand(viewer, owner, hidden(5));
    }

    await t.click(1, "Call Cambio");

    for (const viewer of [1, 2, 3]) {
      const results = t.player(viewer).getByRole("dialog", { name: "Round results" });
      await expect(results).toContainText("Cambio!");
      await expect(results).not.toContainText("Out of cards!");
      if (process.env.SHOT && viewer === 1) {
        await t.player(1).waitForTimeout(1200);
        await t.player(1).screenshot({ path: "../docs/evidence/T-0047_results-cambio.png" });
      }
      const summary = t.summary(viewer);
      await expect(summary).toContainText("Player 1 called Cambio and was correct");
      await expect(summary).toContainText("round score 11, total 11");
      await expect(summary).toContainText("round score 40, total 40");
      await expect(summary).toContainText("round score 59, total 59");
    }
  });

  test("R-CAMBIO-05 R-SCORE-03 a tie makes the caller wrong and costs them 20", async ({
    browser,
    request,
  }) => {
    const sameInSpades = MID.map((card) => card.replace("HEARTS", "SPADES"));
    const t = await deal(browser, request, {
      hands: [MID, sameInSpades],
      drawPile: ["TWO_DIAMONDS", "THREE_DIAMONDS"],
    });
    await t.quietTurn(1, 2);
    await t.quietTurn(2, 1);

    await t.click(1, "Call Cambio");

    for (const viewer of [1, 2]) {
      await expect(t.summary(viewer)).toContainText("Player 1 called Cambio and was wrong");
      await expect(t.summary(viewer)).toContainText("round score 50, total 50");
      await expect(t.summary(viewer)).toContainText("round score 30, total 30");
    }
  });

  test("R-CAMBIO-06 R-CAMBIO-07 a player who stacks away their last card ends the round", async ({
    browser,
    request,
  }) => {
    const t = await deal(browser, request, {
      hands: [LOW, ["SEVEN_HEARTS", "SEVEN_SPADES", "SEVEN_CLUBS", "EIGHT_HEARTS", "EIGHT_SPADES"]],
      drawPile: ["SEVEN_DIAMONDS", "EIGHT_DIAMONDS"],
    });
    await t.draw(1);
    await t.throwAway(1);
    await t.stack(2, 1);
    await t.expectHand(2, 2, ["empty", "?", "?", "?", "?"]);
    await t.stack(2, 2);
    await t.expectHand(2, 2, ["empty", "empty", "?", "?", "?"]);
    await t.stack(2, 3);
    await t.expectHand(2, 2, ["empty", "empty", "empty", "?", "?"]);
    await t.endTurn(2);

    await t.draw(2);
    await t.throwAway(2);
    await t.stack(2, 4);
    await t.expectHand(2, 2, ["empty", "empty", "empty", "empty", "?"]);
    await t.stack(2, 5);
    await t.expectHand(2, 2, ["empty", "empty", "empty", "empty", "empty"]);
    await t.timeUp();

    for (const viewer of [1, 2]) {
      const results = t.player(viewer).getByRole("dialog", { name: "Round results" });
      await expect(results).toContainText("Out of cards!");
      if (process.env.SHOT && viewer === 1)
        await t.player(1).screenshot({ path: "../docs/evidence/T-0047_results-out-of-cards.png" });
      await expect(t.summary(viewer)).toContainText("Player 2 emptied their hand and was correct");
      await expect(t.summary(viewer)).toContainText("no cards = 0");
      await expect(t.summary(viewer)).toContainText("round score 21, total 21");
    }
  });
});

test.describe("stacking", () => {
  test("R-STACK-04 R-TURN-07 a correct stack empties exactly that slot, for everyone watching", async ({
    browser,
    request,
  }) => {
    const t = await deal(browser, request, {
      hands: [HIGH, ["FOUR_SPADES", "FIVE_SPADES", "TWO_CLUBS", "SEVEN_SPADES", "EIGHT_SPADES"]],
      drawPile: ["TWO_DIAMONDS"],
    });
    await t.draw(1);
    await t.throwAway(1);

    await t.stack(2, 3);

    for (const viewer of [1, 2]) {
      await t.expectHand(viewer, 2, ["?", "?", "empty", "?", "?"]);
      await t.expectHand(viewer, 1, hidden(5));
      await expect(t.player(viewer).getByTestId("discard-top")).toHaveText("2 of Clubs");
    }
  });

  test("R-STACK-05 R-PEN-01 R-PEN-03 a wrong stack is shown to both, stays in its slot and adds slot 6", async ({
    browser,
    request,
  }) => {
    const t = await deal(browser, request, {
      hands: [LOW, MID],
      drawPile: ["TWO_DIAMONDS", "NINE_DIAMONDS"],
    });
    await t.draw(1);
    await t.throwAway(1);

    await t.stack(2, 2);

    for (const viewer of [1, 2]) {
      const seen = t.player(viewer).getByRole("region", { name: "What you can see" });
      await expect(seen).toContainText("Player 2, slot 2: 5 of Hearts");
    }
    // After the flash it is face down again, in the same slot, with one more card at the end.
    for (const viewer of [1, 2]) {
      await t.expectHand(viewer, 2, hidden(6));
      await expect(t.player(viewer).getByTestId("discard-top")).toHaveText("2 of Diamonds");
    }
  });

  test("R-STACK-06 R-STACK-09 four players: three of them stack in the same instant and all three land", async ({
    browser,
    request,
  }) => {
    const t = await deal(browser, request, {
      hands: [
        ["ACE_HEARTS", "TWO_HEARTS", "THREE_HEARTS", "FOUR_HEARTS", "FIVE_HEARTS"],
        ["NINE_HEARTS", "TWO_SPADES", "THREE_SPADES", "FOUR_SPADES", "FIVE_SPADES"],
        ["NINE_SPADES", "TWO_CLUBS", "THREE_CLUBS", "FOUR_CLUBS", "FIVE_CLUBS"],
        ["NINE_CLUBS", "SEVEN_HEARTS", "SEVEN_SPADES", "SEVEN_CLUBS", "EIGHT_HEARTS"],
      ],
      drawPile: ["NINE_DIAMONDS"],
    });
    await t.draw(1);
    await t.throwAway(1);
    for (const n of [2, 3, 4]) {
      await expect(t.player(n).getByRole("button", { name: "Stack slot 1" })).toBeEnabled();
    }

    await Promise.all([t.stack(2, 1), t.stack(3, 1), t.stack(4, 1)]);

    for (const viewer of [1, 2, 3, 4]) {
      await t.expectHand(viewer, 1, hidden(5));
      for (const owner of [2, 3, 4]) {
        await t.expectHand(viewer, owner, ["empty", "?", "?", "?", "?"]);
      }
    }
  });
});

test.describe("powers", () => {
  const revealOf = (page: Page) => page.getByRole("region", { name: "What you can see" });

  test("R-POWER-03 R-STACK-08 Queen: locked during stack time, then only its player sees their own card", async ({
    browser,
    request,
  }) => {
    const t = await deal(browser, request, {
      hands: [LOW, HIGH],
      drawPile: ["QUEEN_DIAMONDS"],
    });
    await t.draw(1);
    await t.throwAway(1);
    await expect(t.player(1).getByRole("button", { name: "Skip the power" })).toHaveCount(0);
    await expect(t.player(1).getByRole("button", { name: /Look at your slot/ })).toHaveCount(0);

    await t.unlockPower(1);
    await expect(t.player(2).getByRole("button", { name: /^Stack slot/ })).toHaveCount(0);
    await t.click(1, "Look at your slot 3");

    await expect(revealOf(t.player(1))).toContainText("Player 1, slot 3: 2 of Spades");
    await t.expectStackTime(2);
    await expect(revealOf(t.player(2))).toHaveCount(0);
    await t.expectHand(2, 1, hidden(5));
  });

  test("R-POWER-04 Jack: only its player sees the opponent's card, not even the owner does", async ({
    browser,
    request,
  }) => {
    const t = await deal(browser, request, {
      hands: [LOW, HIGH],
      drawPile: ["JACK_DIAMONDS"],
    });
    await t.draw(1);
    await t.throwAway(1);
    await t.unlockPower(1);

    await t.click(1, "Look at slot 4");

    await expect(revealOf(t.player(1))).toContainText("Player 2, slot 4: Queen of Hearts");
    // D-071: only look time follows a Jack: nobody is offered Stack.
    await expect(
      t.player(2).getByRole("status").filter({ hasText: "is looking at a card" }),
    ).toBeVisible();
    await expect(t.player(2).getByRole("button", { name: /^Stack slot/ })).toHaveCount(0);
    await expect(revealOf(t.player(2))).toHaveCount(0);
    await t.expectHand(2, 2, hidden(5));
  });

  test("R-POWER-01 Ace: look at an opponent's King, then swap it for one of your own", async ({
    browser,
    request,
  }) => {
    const t = await deal(browser, request, {
      hands: [LOW, HIGH],
      drawPile: ["ACE_DIAMONDS", "TWO_DIAMONDS"],
    });
    await t.draw(1);
    await t.throwAway(1);
    await t.unlockPower(1);
    await t.click(1, "Look at slot 5");
    await expect(revealOf(t.player(1))).toContainText("Player 2, slot 5: King of Hearts");
    await expect(revealOf(t.player(2))).toHaveCount(0);

    await t.click(1, "Swap with your slot 1");

    await t.expectStackTime(1);
    await t.endTurn(2);
    await t.quietTurn(2, 1);
    await t.click(1, "Call Cambio");
    // The final reveal proves where the cards went.
    await expect(t.summary(2)).toContainText(
      "King of Hearts, 2 of Hearts, 2 of Spades, 3 of Hearts, 3 of Spades",
    );
    await expect(t.summary(2)).toContainText(
      "9 of Hearts, 10 of Hearts, Jack of Hearts, Queen of Hearts, Ace of Hearts",
    );
  });

  test("R-POWER-02 King: a blind swap moves both cards and shows them to nobody", async ({
    browser,
    request,
  }) => {
    const t = await deal(browser, request, {
      hands: [LOW, HIGH],
      drawPile: ["KING_DIAMONDS", "TWO_DIAMONDS"],
    });
    await t.draw(1);
    await t.throwAway(1);
    await t.unlockPower(1);

    await t.click(1, "Swap your slot 2");
    await t.click(1, "Swap with slot 1");

    // D-071: a King shows nobody a card, so the next turn starts at once.
    await t.expectTurn(2);
    for (const n of [1, 2]) await expect(revealOf(t.player(n))).toHaveCount(0);
    await t.quietTurn(2, 1);
    await t.click(1, "Call Cambio");
    await expect(t.summary(1)).toContainText(
      "Ace of Hearts, 9 of Hearts, 2 of Spades, 3 of Hearts, 3 of Spades",
    );
    await expect(t.summary(1)).toContainText(
      "2 of Hearts, 10 of Hearts, Jack of Hearts, Queen of Hearts, King of Hearts",
    );
  });

  test("R-POWER-09 R-POWER-06 the Queen shows that slot 3 is also a Queen, and it is stacked in the second stack time", async ({
    browser,
    request,
  }) => {
    const t = await deal(browser, request, {
      hands: [["ACE_HEARTS", "TWO_HEARTS", "QUEEN_SPADES", "THREE_HEARTS", "THREE_SPADES"], MID],
      drawPile: ["QUEEN_DIAMONDS"],
    });
    await t.draw(1);
    await t.throwAway(1);
    await t.unlockPower(1);
    await t.click(1, "Look at your slot 3");
    await expect(revealOf(t.player(1))).toContainText("Queen of Spades");
    await t.expectStackTime(1);

    await t.stack(1, 3);

    for (const viewer of [1, 2]) {
      await t.expectHand(viewer, 1, ["?", "?", "empty", "?", "?"]);
      await expect(t.player(viewer).getByTestId("discard-top")).toHaveText("Queen of Spades");
    }
    // The stacked Queen gives no power of its own: the turn simply passes.
    await t.endTurn(2);
  });
});

test.describe("piles, rounds", () => {
  test("R-DECK-02 the draw pile is refilled the moment its last card is drawn, for everyone watching", async ({
    browser,
    request,
  }) => {
    const t = await deal(browser, request, { hands: [LOW, HIGH], drawPile: ["TWO_DIAMONDS"] });
    await expect(t.player(1).getByTestId("draw-count")).toHaveText("1");

    await t.draw(1); // the last card

    // 40 cards lay under the discard top: they are the new pile at once, before anything else happens.
    for (const viewer of [1, 2]) {
      await expect(t.player(viewer).getByTestId("draw-count")).toHaveText("40");
      await expect(t.player(viewer).getByText("Discard (1)")).toBeVisible();
    }
  });

  test("R-SETUP-05 R-SETUP-06 R-SCORE-05 a two-round game: the second round starts with the next player and ends in a ranking", async ({
    browser,
    request,
  }) => {
    const t = await deal(browser, request, {
      hands: [LOW, HIGH],
      drawPile: ["TWO_DIAMONDS", "THREE_DIAMONDS"],
      rounds: 2,
    });
    await t.quietTurn(1, 2);
    await t.quietTurn(2, 1);
    await t.click(1, "Call Cambio");
    await expect(t.summary(2)).toContainText("round score 59, total 59");

    // On a laptop screen the way on is visible without scrolling.
    await t.player(1).setViewportSize({ width: 1366, height: 768 });
    await expect(t.player(1).getByRole("button", { name: "Start the next round" })).toBeInViewport({
      ratio: 1,
    });
    await t.click(1, "Start the next round");
    for (const n of [1, 2]) {
      await expect(t.player(n).getByRole("region", { name: "Round 2" })).toBeVisible();
    }
    await t.timeUp(); // the peek
    await t.expectTurn(2);
    await t.nextCardHasNoPower();
    await t.quietTurn(2, 1);
    await t.nextCardHasNoPower();
    await t.quietTurn(1, 2);
    await t.click(2, "Call Cambio");

    // Round 2 was dealt at random, so read the totals off the summary and check the ranking against them.
    const summary = t.summary(1);
    await expect(summary).toContainText("Round 2");
    if (process.env.SHOT) {
      await t.player(1).waitForTimeout(1500);
      await t.player(1).screenshot({ path: "../docs/evidence/T-0047_results-game-over.png" });
    }
    const rows = await summary.getByRole("listitem").allInnerTexts();
    const totals = rows
      .map((row) => ({
        name: /Player \d/.exec(row)![0],
        total: Number(/total (\d+)/.exec(row)![1]),
      }))
      .sort((a, b) => a.total - b.total);
    expect(totals).toHaveLength(2);
    for (const viewer of [1, 2]) {
      const places = t
        .player(viewer)
        .getByRole("region", { name: "Final ranking" })
        .getByRole("listitem");
      await expect(places).toHaveCount(2);
      await expect(places.first()).toContainText(`${totals[0].total} points (winner)`);
      await expect(places.last()).toContainText(`${totals[1].total} points`);
    }
  });
});

test.describe("the lobby", () => {
  async function join(browser: Browser, code: string | null, name: string): Promise<Page> {
    const page = await (
      await browser.newContext({ viewport: { width: 1366, height: 1000 } })
    ).newPage();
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

  test("R-ROOM-05 R-ROOM-09 the host leaves mid-lobby: the next player gets the settings and the Start button", async ({
    browser,
  }) => {
    const asha = await join(browser, null, "Asha");
    const code = (await asha.getByTestId("room-code").getAttribute("aria-label"))!;
    const ravi = await join(browser, code, "Ravi");
    const meena = await join(browser, code, "Meena");
    try {
      await asha.getByRole("button", { name: "Leave room" }).click();

      await expect(ravi.getByRole("button", { name: "Start game" })).toBeVisible();
      await expect(meena.getByRole("button", { name: "Start game" })).toHaveCount(0);
      await ravi.getByLabel("Number of rounds").fill("4");
      await ravi.getByRole("button", { name: "Save settings" }).click();
      await expect(meena.getByRole("region", { name: "Game settings" })).toContainText("Rounds4");

      await ravi.getByRole("button", { name: "Start game" }).click();
      for (const page of [ravi, meena]) {
        await expect(page.getByRole("region", { name: "Round 1" })).toBeVisible();
      }
    } finally {
      for (const page of [asha, ravi, meena]) await page.context().close();
    }
  });
});
