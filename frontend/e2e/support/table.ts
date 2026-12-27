import { expect, type APIRequestContext, type Browser, type Page } from "@playwright/test";

const API = `http://localhost:${process.env.E2E_API_PORT ?? "8080"}`;

export interface Deal {
  /** Five cards per player, written like "QUEEN_HEARTS". Player 1 starts. */
  hands: string[][];
  discardTop: string;
  /** The whole draw pile, top first. */
  drawPile: string[];
  rounds?: number;
}

interface Room {
  code: string;
  players: { playerId: string; token: string }[];
}

/**
 * A game with chosen cards and frozen timers (the dev sandbox), with every player in their own browser
 * on the real room page. Players are numbered from 1. Each action waits until the page shows its effect.
 */
export class Table {
  private constructor(
    private readonly request: APIRequestContext,
    private readonly room: Room,
    private readonly pages: Page[],
  ) {}

  static async deal(browser: Browser, request: APIRequestContext, deal: Deal): Promise<Table> {
    const response = await request.post(`${API}/dev/sandbox`, { data: deal });
    expect(response.ok(), await response.text()).toBe(true);
    const room = (await response.json()) as Room;
    const pages: Page[] = [];
    for (const seat of room.players) {
      const context = await browser.newContext({ viewport: { width: 1366, height: 1000 } });
      await context.addInitScript(([key, value]) => window.localStorage.setItem(key, value), [
        `cambio.session.${room.code}`,
        JSON.stringify({ code: room.code, ...seat }),
      ] as const);
      const page = await context.newPage();
      await page.goto(`/room/${room.code}`);
      await expect(page.getByRole("region", { name: "Round 1" })).toBeVisible({ timeout: 15_000 });
      pages.push(page);
    }
    return new Table(request, room, pages);
  }

  async close() {
    for (const page of this.pages) await page.context().close();
  }

  player(n: number): Page {
    return this.pages[n - 1];
  }

  /** Does what a timer would do: ends the peek, the stack time or the power. */
  async timeUp() {
    const response = await this.request.post(`${API}/dev/sandbox/${this.room.code}/time-up`);
    expect(response.ok(), await response.text()).toBe(true);
  }

  /** Makes the next drawn card one without a power, whatever the shuffle was. */
  async nextCardHasNoPower() {
    for (const rank of ["TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE", "TEN"]) {
      const url = `${API}/dev/sandbox/${this.room.code}/next-card?rank=${rank}`;
      if ((await this.request.post(url)).ok()) return;
    }
    throw new Error("the draw pile has no card without a power");
  }

  async expectTurn(n: number) {
    await expect(this.player(n).getByRole("button", { name: "Draw a card" })).toBeVisible();
  }

  async draw(n: number) {
    await this.player(n).getByRole("button", { name: "Draw a card" }).click();
    await expect(this.player(n).getByText(/You hold:/)).toBeVisible();
  }

  async throwAway(n: number) {
    await this.player(n).getByRole("button", { name: "Throw it away" }).click();
    await this.expectStackTime(n);
  }

  async expectStackTime(n: number) {
    await expect(
      this.player(n).getByRole("status").filter({ hasText: "Stack time" }),
    ).toBeVisible();
  }

  async stack(n: number, slot: number) {
    await this.player(n)
      .getByRole("button", { name: `Stack slot ${slot}` })
      .click();
  }

  /** Ends the stack time after a power card was thrown: the power unlocks. */
  async unlockPower(n: number) {
    await this.timeUp();
    await expect(this.player(n).getByRole("button", { name: "Skip the power" })).toBeVisible();
  }

  async click(n: number, button: string) {
    await this.player(n).getByRole("button", { name: button, exact: true }).click();
  }

  /** Ends the stack time and waits until it is the given player's turn. */
  async endTurn(next: number) {
    await this.timeUp();
    await this.expectTurn(next);
  }

  /** A turn where nothing happens: draw a card without a power and throw it away. */
  async quietTurn(n: number, next: number) {
    await this.draw(n);
    await this.throwAway(n);
    await this.endTurn(next);
  }

  /** What `viewer` sees in `owner`'s hand, slot by slot: "?", "empty" or a card name. */
  async expectHand(viewer: number, owner: number, slots: string[]) {
    const hand = this.player(viewer).getByRole("listitem", { name: `Player ${owner}'s hand` });
    await expect
      .poll(async () =>
        (await hand.locator("[data-slot]").allInnerTexts()).map((text) =>
          text
            .replace(/^slot \d+/i, "")
            .replace(/\s+/g, " ")
            .trim(),
        ),
      )
      .toEqual(slots);
  }

  summary(n: number) {
    return this.player(n).getByRole("region", { name: "Round summary" });
  }
}

export const hidden = (count: number): string[] => Array<string>(count).fill("?");
