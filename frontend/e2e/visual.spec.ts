import { expect, test } from "@playwright/test";

const API = `http://localhost:${process.env.E2E_API_PORT ?? "8080"}`;

test("step 3.7 eight players with 20-character names fit an upright tablet and a laptop", async ({
  browser,
  request,
}) => {
  const post = async (path: string, data: object) =>
    (await (await request.post(`${API}${path}`, { data })).json()) as {
      code: string;
      playerId: string;
      token: string;
    };
  const host = await post("/api/rooms", { name: "Maximiliana Wolfgang", settings: { rounds: 1 } });
  for (let i = 2; i <= 8; i++) {
    await post(`/api/rooms/${host.code}/join`, { name: `WWWWWWWWWWWWWWWWWW_${i}` });
  }
  const context = await browser.newContext({ viewport: { width: 820, height: 1180 } });
  await context.addInitScript(([key, value]) => window.localStorage.setItem(key, value), [
    `cambio.session.${host.code}`,
    JSON.stringify(host),
  ] as const);
  const page = await context.newPage();
  await page.goto(`/room/${host.code}`);
  await page.getByRole("button", { name: "Start game" }).click();
  await expect(page.locator(".table-grid .seat")).toHaveCount(8);

  for (const [width, height] of [
    [820, 1180],
    [1180, 820],
    [1366, 768],
  ]) {
    await page.setViewportSize({ width, height });
    await page.waitForTimeout(300);
    const wrong = await page.evaluate(() => {
      const table = document.querySelector(".table-grid")!.getBoundingClientRect();
      const seats = [...document.querySelectorAll(".table-grid .seat")].map((seat) => {
        const boxes = [...seat.querySelectorAll("p, [data-anchor^=slot]")].map((e) =>
          e.getBoundingClientRect(),
        );
        return {
          left: Math.min(...boxes.map((b) => b.left)),
          right: Math.max(...boxes.map((b) => b.right)),
          top: Math.min(...boxes.map((b) => b.top)),
          bottom: Math.max(...boxes.map((b) => b.bottom)),
        };
      });
      const found: string[] = [];
      seats.forEach((a, i) => {
        if (a.left < table.left || a.right > table.right) found.push(`seat ${i} off the table`);
        seats.slice(i + 1).forEach((b, j) => {
          const across = Math.min(a.right, b.right) - Math.max(a.left, b.left);
          const down = Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top);
          if (across > 2 && down > 2) found.push(`seats ${i} and ${i + j + 1} overlap`);
        });
      });
      if (document.documentElement.scrollWidth > window.innerWidth) found.push("scrolls sideways");
      return found;
    });
    expect(wrong, `at ${width}x${height}`).toEqual([]);
  }
  await context.close();
});
