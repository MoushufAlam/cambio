import { defineConfig } from "@playwright/test";

/**
 * End-to-end tests run against a real backend (dev profile) and the real frontend.
 * Before the first run: `cd ../backend && ./mvnw package -DskipTests` and `npx playwright install chromium`.
 * Already running servers are reused.
 */
// Another program may already use port 8080 (for example another project). E2E_API_PORT moves Cambio's game server.
const apiPort = process.env.E2E_API_PORT ?? "8080";

export default defineConfig({
  testDir: "./e2e",
  fullyParallel: false,
  workers: 1,
  // The HTML report lands in frontend/playwright-report (not in git): npx playwright show-report
  reporter: [["list"], ["html", { open: "never" }]],
  // E2E_BASE_URL points the tests at a running site, for example the shared link (step 2.8). Then no server is started.
  use: { baseURL: process.env.E2E_BASE_URL ?? "http://localhost:3000", trace: "retain-on-failure" },
  webServer: process.env.E2E_BASE_URL
    ? []
    : [
        {
          command: `java -jar ../backend/target/cambio-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev --server.port=${apiPort}`,
          url: `http://localhost:${apiPort}/actuator/health`,
          reuseExistingServer: true,
          timeout: 60_000,
        },
        {
          command: "npm run build && npm run start",
          env: { NEXT_PUBLIC_API_URL: `http://localhost:${apiPort}`, NEXT_PUBLIC_DEV_PAGES: "1" },
          url: "http://localhost:3000",
          reuseExistingServer: true,
          timeout: 180_000,
        },
      ],
});
