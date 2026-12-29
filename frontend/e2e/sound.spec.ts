import { expect, test, type Page } from "@playwright/test";

/** Counts the tones and noises the page actually starts. */
async function countSounds(page: Page) {
  await page.addInitScript(() => {
    const seen = window as unknown as { sounds: number; contexts: number };
    seen.sounds = 0;
    seen.contexts = 0;
    const Real = window.AudioContext;
    window.AudioContext = class extends Real {
      constructor() {
        super();
        seen.contexts++;
      }
      createOscillator() {
        seen.sounds++;
        return super.createOscillator();
      }
      createBufferSource() {
        seen.sounds++;
        return super.createBufferSource();
      }
    };
  });
}
const read = (page: Page, key: "sounds" | "contexts") =>
  page.evaluate((k) => (window as unknown as Record<string, number>)[k], key);

test("step 3.6 nothing sounds before I touch the page, moves make sound, and mute is remembered", async ({
  page,
}) => {
  await countSounds(page);
  await page.goto("/dev/animations");
  await expect(page.locator(".table-grid .seat")).toHaveCount(4);
  expect(await read(page, "contexts")).toBe(0);
  expect(await read(page, "sounds")).toBe(0);

  await page.getByRole("button", { name: "Swap", exact: true }).click();
  // More than one: the first is the faint noise that keeps the speakers on.
  await expect.poll(() => read(page, "sounds")).toBeGreaterThan(1);

  await page.getByRole("button", { name: "Sound" }).click();
  await expect(page.getByRole("button", { name: "Sound" })).toHaveAttribute(
    "aria-pressed",
    "false",
  );
  const before = await read(page, "sounds");
  await page.getByRole("button", { name: "Wrong stack", exact: true }).click();
  await page.waitForTimeout(500);
  expect(await read(page, "sounds")).toBe(before);

  await page.reload();
  await expect(page.getByRole("button", { name: "Sound" })).toHaveAttribute(
    "aria-pressed",
    "false",
  );
});
