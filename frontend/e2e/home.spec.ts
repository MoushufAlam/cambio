import { expect, test, type Page } from "@playwright/test";

const API = `http://localhost:${process.env.E2E_API_PORT ?? "8080"}`;

async function createRoomThroughTheForm(page: Page, name: string) {
  await page.goto("/");
  const form = page.getByRole("form", { name: "Create a room" });
  await form.getByLabel("Your name").fill(name);
  await form.getByRole("button", { name: "Create room" }).click();
  await expect(page).toHaveURL(/\/room\/[A-HJ-KM-NP-Z2-9]{5}$/);
  return (await page.getByTestId("room-code").textContent())!;
}

test.describe("R-ROOM-07 device gate", () => {
  test("R-ROOM-07 a phone sees the block message and no forms", async ({ browser }) => {
    const context = await browser.newContext({
      viewport: { width: 390, height: 844 },
      hasTouch: true,
      isMobile: true,
    });
    const page = await context.newPage();
    await page.goto("/");

    await expect(page.getByTestId("device-block")).toContainText("bigger screen");
    await expect(page.getByRole("form", { name: "Create a room" })).toHaveCount(0);
    await context.close();
  });

  test("R-ROOM-07 a tablet in portrait sees the home page", async ({ browser }) => {
    const context = await browser.newContext({
      viewport: { width: 820, height: 1180 },
      hasTouch: true,
      isMobile: true,
    });
    const page = await context.newPage();
    await page.goto("/");

    await expect(page.getByRole("form", { name: "Create a room" })).toBeVisible();
    await expect(page.getByTestId("device-block")).toHaveCount(0);
    await context.close();
  });

  test("R-ROOM-07 a laptop sees the home page, and the block appears and goes when the window is resized", async ({
    page,
  }) => {
    await page.setViewportSize({ width: 1366, height: 768 });
    await page.goto("/");
    await expect(page.getByRole("form", { name: "Join a room" })).toBeVisible();

    await page.setViewportSize({ width: 600, height: 768 });
    await expect(page.getByTestId("device-block")).toBeVisible();

    await page.setViewportSize({ width: 1000, height: 768 });
    await expect(page.getByTestId("device-block")).toHaveCount(0);
    await expect(page.getByRole("form", { name: "Join a room" })).toBeVisible();
  });
});

test.describe("R-ROOM-01 and R-ROOM-03 rooms through the real backend", () => {
  test.use({ viewport: { width: 1366, height: 768 } });

  test("R-ROOM-01 creating a room opens its page with the code and the host in it", async ({
    page,
    request,
  }) => {
    const code = await createRoomThroughTheForm(page, "Asha");

    expect(code).toMatch(/^[A-HJ-KM-NP-Z2-9]{5}$/);
    const players = page.getByRole("list", { name: "Players" });
    await expect(players).toContainText("Asha");
    await expect(players).toContainText("Host");
    await expect(players).toContainText("You");
    const room = await (await request.get(`${API}/api/rooms/${code}`)).json();
    expect(room.settings.rounds).toBe(3);
    expect(room.settings.seating).toBe("RANDOM_START");
    expect(room.players).toHaveLength(1);
    expect(await page.evaluate((c) => localStorage.getItem(`cambio.session.${c}`), code)).toContain(
      "token",
    );
  });

  test("R-ROOM-01 the settings typed in the form reach the server", async ({ page, request }) => {
    await page.goto("/");
    const form = page.getByRole("form", { name: "Create a room" });
    await form.getByLabel("Your name").fill("Asha");
    await form.getByLabel("Number of rounds").fill("7");
    await form.getByText("More settings").click();
    await form.getByLabel("Turn timer, seconds (0 = off)").fill("0");
    await form.getByLabel("Full circles before Cambio may be called").selectOption("2");
    await form.getByLabel("Seating").selectOption("RANDOM_EACH_ROUND");
    await form.getByRole("button", { name: "Create room" }).click();
    await expect(page).toHaveURL(/\/room\//);

    const code = (await page.getByTestId("room-code").textContent())!;
    const room = await (await request.get(`${API}/api/rooms/${code}`)).json();
    expect(room.settings).toMatchObject({
      rounds: 7,
      turnSeconds: 0,
      minCircles: 2,
      seating: "RANDOM_EACH_ROUND",
    });
    await expect(page.getByLabel("Seating")).toHaveValue("RANDOM_EACH_ROUND");
  });

  test("R-ROOM-01 an out-of-range setting is flagged by the browser and nothing is sent", async ({
    page,
  }) => {
    let created = 0;
    page.on("request", (r) => {
      if (r.method() === "POST" && r.url().endsWith("/api/rooms")) created++;
    });
    await page.goto("/");
    const form = page.getByRole("form", { name: "Create a room" });
    await form.getByLabel("Your name").fill("Asha");
    await form.getByText("More settings").click();
    const peek = form.getByLabel("Start peek, seconds (3 to 15)");
    await peek.fill("99");
    await form.getByRole("button", { name: "Create room" }).click();

    expect(await peek.evaluate((el: HTMLInputElement) => el.validity.rangeOverflow)).toBe(true);
    await expect(page).toHaveURL("/");
    expect(created).toBe(0);
  });

  test("R-ROOM-03 a second player joins with the code and both see each other", async ({
    page,
    browser,
  }) => {
    const code = await createRoomThroughTheForm(page, "Asha");

    const friend = await browser.newContext({ viewport: { width: 1366, height: 768 } });
    const friendPage = await friend.newPage();
    await friendPage.goto("/");
    const form = friendPage.getByRole("form", { name: "Join a room" });
    await form.getByLabel("Your name").fill("Ravi");
    await form.getByLabel("Room code").fill(code.toLowerCase());
    await form.getByRole("button", { name: "Join room" }).click();

    await expect(friendPage).toHaveURL(`/room/${code}`);
    const friendList = friendPage.getByRole("list", { name: "Players" });
    await expect(friendList).toContainText("Ravi");
    await expect(friendList).toContainText("You");
    await expect(friendList).toContainText("Asha");
    await expect(friendList).toContainText("Host");

    // The first player sees the newcomer without reloading the page.
    await expect(page.getByRole("list", { name: "Players" })).toContainText("Ravi", {
      timeout: 8000,
    });
    await friend.close();
  });

  test("R-ROOM-03 a wrong code, a taken name and an empty name each show a clear message", async ({
    page,
    browser,
  }) => {
    const code = await createRoomThroughTheForm(page, "Asha");
    const other = await browser.newContext({ viewport: { width: 1366, height: 768 } });
    const p = await other.newPage();
    await p.goto("/");
    const form = p.getByRole("form", { name: "Join a room" });

    await form.getByLabel("Your name").fill("Ravi");
    await form.getByLabel("Room code").fill("ZZZZZ");
    await form.getByRole("button", { name: "Join room" }).click();
    await expect(form.getByRole("alert")).toContainText("no room with that code");

    await form.getByLabel("Room code").fill(code);
    await form.getByLabel("Your name").fill("asha");
    await form.getByRole("button", { name: "Join room" }).click();
    await expect(form.getByRole("alert")).toContainText("already uses this name");

    await form.getByLabel("Your name").fill("   ");
    await form.getByRole("button", { name: "Join room" }).click();
    await expect(form.getByRole("alert")).toContainText("1 to 20 characters");
    await expect(p).toHaveURL("/");
    await other.close();
  });

  test("R-ROOM-03 opening a link to a room that does not exist, then trying to join, says so", async ({
    browser,
  }) => {
    const context = await browser.newContext({ viewport: { width: 1366, height: 768 } });
    const page = await context.newPage();
    await page.goto("/room/ABCDE");

    const form = page.getByRole("form", { name: "Join this room" });
    await form.getByLabel("Your name").fill("Ravi");
    await form.getByRole("button", { name: "Join room" }).click();

    await expect(form.getByRole("alert")).toContainText("no room with that code");
    await context.close();
  });
});
