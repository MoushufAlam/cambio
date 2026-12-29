import { expect, test, type Browser, type Page } from "@playwright/test";

const API = `http://localhost:${process.env.E2E_API_PORT ?? "8080"}`;

type Seat = { code: string; playerId: string; token: string };

async function open(browser: Browser, seat: Seat): Promise<Page> {
  const context = await browser.newContext({ viewport: { width: 1280, height: 800 } });
  await context.addInitScript(([key, value]) => window.localStorage.setItem(key, value), [
    `cambio.session.${seat.code}`,
    JSON.stringify(seat),
  ] as const);
  const page = await context.newPage();
  await page.goto(`/room/${seat.code}`);
  await page.getByRole("button", { name: "Chat", exact: false }).click();
  return page;
}

async function twoPlayers(browser: Browser, post: (path: string, data: object) => Promise<Seat>) {
  const host = await post("/api/rooms", { name: "Asha", settings: { rounds: 1 } });
  const guest = await post(`/api/rooms/${host.code}/join`, { name: "Ravi" });
  const asha = await open(browser, host);
  const ravi = await open(browser, guest);
  await expect(asha.getByText("2 of 8 at the table")).toBeVisible();
  return { asha, ravi };
}

async function say(page: Page, text: string) {
  await page.getByRole("textbox", { name: "Message" }).fill(text);
  await page.getByRole("button", { name: "Send", exact: true }).click();
}

const messages = (page: Page) => page.getByRole("list", { name: "Messages" });

test("R-CHAT-01 R-CHAT-04 two players chat, attack text stays text, and a reload keeps the history", async ({
  browser,
  request,
}) => {
  const { asha, ravi } = await twoPlayers(browser, async (path, data) =>
    (await request.post(`${API}${path}`, { data })).json(),
  );
  const image = '<img src=x onerror="window.hacked=1">';
  const script = "<script>window.hacked=2</script> <b>bold</b>";

  await say(asha, image);
  await expect(messages(ravi)).toContainText(image);
  await say(ravi, script);
  await expect(messages(asha)).toContainText(script);
  await ravi.getByRole("button", { name: "Emoji", exact: true }).click();
  await ravi.getByRole("button", { name: "🎉" }).click();
  await ravi.getByRole("button", { name: "Send", exact: true }).click();
  await expect(messages(asha)).toContainText("🎉");

  for (const page of [asha, ravi]) {
    await expect(messages(page).locator("img, script, b b")).toHaveCount(0);
    await expect(page.locator('img[src="x"]')).toHaveCount(0);
    expect(await page.evaluate(() => (window as { hacked?: number }).hacked)).toBeUndefined();
  }

  await ravi.reload();
  await ravi.getByRole("button", { name: "Chat", exact: false }).click();
  await expect(messages(ravi)).toContainText(image);
  await expect(messages(ravi)).toContainText(script);
  await asha.context().close();
  await ravi.context().close();
});

test("R-CHAT-01 R-CHAT-02 an emote floats over the sender's seat, long text is blocked and spam is slowed", async ({
  browser,
  request,
}) => {
  const { asha, ravi } = await twoPlayers(browser, async (path, data) =>
    (await request.post(`${API}${path}`, { data })).json(),
  );

  // In the waiting room the emote sits on Ravi's chair, not Asha's.
  await ravi.getByRole("button", { name: "Send emote: Clapping" }).click();
  const chairs = asha.getByRole("list", { name: "Players" }).getByRole("listitem");
  await expect(
    chairs.filter({ hasText: "Ravi" }).getByRole("img", { name: "Clapping" }),
  ).toBeVisible();
  await expect(
    chairs.filter({ hasText: "Asha" }).getByRole("img", { name: "Clapping" }),
  ).toHaveCount(0);
  // The sender sees it too: in the chat and on their own chair.
  await expect(messages(ravi).getByRole("img", { name: "Clapping" })).toBeVisible();
  await expect(
    ravi.getByRole("list", { name: "Players" }).getByRole("img", { name: "Clapping" }),
  ).toBeVisible();

  await asha.getByRole("button", { name: "Start game" }).click();
  await expect(ravi.locator(".table-grid .seat")).toHaveCount(2);
  const hand = asha.getByRole("listitem", { name: "Ravi's hand" });
  const before = await hand.boundingBox();
  await ravi.getByRole("button", { name: "Send emote: On fire" }).click();
  await expect(hand.getByRole("img", { name: "On fire" })).toBeVisible();
  expect(await hand.boundingBox()).toEqual(before); // nothing on the table moved
  await asha.screenshot({ path: "test-results/chat-emote.png" });
  await expect(hand.getByRole("img", { name: "On fire" })).toHaveCount(0, { timeout: 5000 });

  await asha.getByRole("textbox", { name: "Message" }).fill("a".repeat(1000));
  await expect(asha.getByRole("button", { name: "Send", exact: true })).toBeDisabled();
  await expect(asha.getByText("Too long: 1000 of 200.")).toBeVisible();

  for (let i = 1; i <= 6; i++) await say(asha, `spam ${i}`);
  await expect(asha.getByRole("alert").filter({ hasText: "Slow down" })).toBeVisible();
  await expect(asha.getByRole("textbox", { name: "Message" })).toHaveValue("spam 6");
  await expect(messages(ravi)).toContainText("spam 5");
  await expect(messages(ravi)).not.toContainText("spam 6");
  await asha.context().close();
  await ravi.context().close();
});
