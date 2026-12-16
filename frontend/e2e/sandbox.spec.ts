import { expect, test } from "@playwright/test";

test.use({ viewport: { width: 1500, height: 1100 } });

test.describe("the dev sandbox page", () => {
  test("R-STACK-08 one page, chosen cards: player 1 throws a Queen, player 2 stacks a Queen first, then the power unlocks", async ({
    page,
  }) => {
    await page.goto("/sandbox");
    await page.getByLabel("Player 2 slot 1").selectOption("QUEEN_SPADES");
    await page.getByLabel("Player 2 slot 2").selectOption("FOUR_CLUBS");
    await page.getByLabel("Top of the discard pile").selectOption("SEVEN_HEARTS");
    await page.getByRole("button", { name: "Deal" }).click();

    const one = page.getByRole("region", { name: "Player 1" });
    const two = page.getByRole("region", { name: "Player 2" });
    await expect(one.getByRole("button", { name: "Draw a card" })).toBeVisible({ timeout: 15_000 });
    await expect(two.getByTestId("discard-top")).toHaveText("7 of Hearts", { timeout: 15_000 });

    await page.getByLabel("Next card drawn").selectOption("QUEEN");
    await page.getByRole("button", { name: "Set it" }).click();
    await expect(page.getByTestId("sandbox-message")).toContainText("will be a Queen");

    await one.getByRole("button", { name: "Draw a card" }).click();
    await expect(one.getByText(/You hold: Queen of/)).toBeVisible();
    await one.getByRole("button", { name: "Throw it away" }).click();

    // Stack time first: player 2 can stack, and player 1's power is locked.
    await expect(one.getByText(/You can use your Queen when it ends/)).toBeVisible();
    await expect(one.getByRole("button", { name: "Skip the power" })).toHaveCount(0);
    await two.getByRole("button", { name: "Stack slot 1" }).click();
    await expect(two.getByTestId("discard-top")).toHaveText("Queen of Spades");

    // Time's up ends the stack time, and the power unlocks.
    await page.getByRole("button", { name: "Time's up" }).click();
    await expect(one.getByRole("button", { name: "Skip the power" })).toBeVisible();
    await expect(two.getByRole("button", { name: /^Stack slot/ })).toHaveCount(0);

    // After the power there is a second stack time, and then it is player 2's turn.
    await one.getByRole("button", { name: "Skip the power" }).click();
    await expect(two.getByRole("button", { name: "Stack slot 2" })).toBeVisible();
    await page.getByRole("button", { name: "Time's up" }).click();
    await expect(two.getByRole("button", { name: "Draw a card" })).toBeVisible();

    if (process.env.SHOT) {
      await page.screenshot({ path: "../docs/evidence/T-0024_sandbox.png" });
    }
  });
});
