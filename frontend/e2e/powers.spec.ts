import { expect, test } from "@playwright/test";

test.use({ viewport: { width: 1500, height: 1100 } });

test("R-TURN-03 the power card page deals only power cards, shows every hand and follows the moves", async ({
  page,
}) => {
  await page.goto("/dev/powers");
  const one = page.getByRole("region", { name: "Player 1", exact: true });
  const real1 = page.getByRole("region", { name: "Player 1's real cards" });
  const real2 = page.getByRole("region", { name: "Player 2's real cards" });
  await expect(real1.locator(".sr-only")).toHaveText(
    ["Queen of Hearts", "King of Hearts", "Ace of Hearts", "Jack of Hearts", "Queen of Spades"],
    { timeout: 15_000 },
  );
  await expect(real2.locator(".sr-only")).toHaveText([
    "King of Spades",
    "Ace of Spades",
    "Jack of Spades",
    "Queen of Clubs",
    "King of Clubs",
  ]);

  await one.getByRole("button", { name: "Draw a card" }).click();
  await expect(one.getByText(/You hold: Jack of Clubs/)).toBeAttached();
  await one.getByRole("button", { name: "Swap into slot 1" }).click();

  await expect(real1.locator(".sr-only").first()).toHaveText("Jack of Clubs", { timeout: 5000 });
  // Switching it off takes the real cards away again.
  await page.getByLabel("Show every card").uncheck();
  await expect(real1).toHaveCount(0);
});

test("R-TURN-10 D-072 taking the discard by mistake: the other player sees the card, it can be put back, and turns can be skipped", async ({
  page,
}) => {
  await page.goto("/dev/powers");
  const one = page.getByRole("region", { name: "Player 1", exact: true });
  const two = page.getByRole("region", { name: "Player 2", exact: true });
  await expect(one.getByRole("button", { name: "Take the discard (Ace of Clubs)" })).toBeVisible({
    timeout: 15_000,
  });

  await one.getByRole("button", { name: "Take the discard (Ace of Clubs)" }).click();
  // Everyone saw that card on the pile, so player 2 keeps seeing it beside player 1's name.
  await expect(two.locator('[data-anchor^="held-"]')).toContainText("Ace of Clubs");

  await one.getByRole("button", { name: "Put it back (skip turn)" }).click();
  await expect(two.getByTestId("discard-top")).toHaveText("Ace of Clubs");
  await expect(two.locator('[data-anchor^="held-"]')).toHaveCount(0);

  // It is player 2's turn now, and they can simply skip it.
  await two.getByRole("button", { name: "Skip turn" }).click();
  await expect(one.getByRole("button", { name: "Draw a card" })).toBeVisible();
});
