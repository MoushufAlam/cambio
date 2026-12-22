# Sharing Cambio with friends (step 2.8)

A friend anywhere can play with you through a temporary https link to **your laptop**. Free, no account.

## Start

1. Double-click **`scripts/share/Share Cambio.bat`**.
2. After about a minute it prints a link like `https://some-random-words.trycloudflare.com` and copies it to your clipboard. The first start builds the website for sharing and takes a little longer.
3. Send the link. Your friend needs a **laptop or tablet** (phones are blocked, R-ROOM-07).
4. You open the same link yourself, create a room, and send the room's invite link or code as usual.

## Stop

Double-click **`scripts/share/Stop sharing.bat`**. The link stops working at once. The next start gives a new link.

## What the script does

- Runs a **separate copy** of the game for sharing (website on port 3100, game server on port 8081, both reachable only from this laptop). Your normal local site on ports 3000 and 8080 is untouched.
- Runs the game server in the **`prod` profile**: no dev console, no event log, no sandbox.
- Runs a small proxy (`scripts/share/proxy.mjs`) as the one public address. It forwards only the pages, `/api` and `/ws`, and answers 404 to `/dev`, `/sandbox` and `/actuator`, however they are written.
- Starts the Cloudflare tunnel, reads its address, and tells the game server to accept only that exact address.
- Before printing the link, it checks the link like a stranger would, and stops sharing if anything that must be blocked is not.

## Good to know

- Anyone who has the link can open the game while it runs. The address is random; **Lock room** and **Remove** work as usual.
- The laptop must stay **on, awake and online**.
- The link can take a minute or two to come online, and Cloudflare gives no uptime guarantee for free tunnels.
- All visitors share the game server's rate limits per visitor address (it reads the real address from the proxy).
- If the code changed, rebuild first: stop the local servers, then `cd backend` and `./mvnw package -DskipTests`.
- Logs are in `scripts/share/run/` (not in git).
- Tests of the proxy: `node --test --test-force-exit scripts/share`.
- Browser tests against a running site: `E2E_BASE_URL=https://... npx playwright test round.spec -g R-CAMBIO-01` (from `frontend/`).
