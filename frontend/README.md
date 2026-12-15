# Cambio frontend

Next.js (App Router), TypeScript strict, Redux Toolkit, Tailwind. See `../CLAUDE.md` section 5 for the rules.

- `npm run dev` starts the site on http://localhost:3000 (the backend must run on port 8080, or set `NEXT_PUBLIC_API_URL`).
- `npm run lint`, `npm run typecheck`, `npm test` (Vitest), `npm run format:check`, `npm run build`.
- `npm run e2e` runs the Playwright tests against the real backend. Once: `npx playwright install chromium` and, in `../backend`, `./mvnw package -DskipTests`.
