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
