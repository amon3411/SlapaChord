# SlapaChord Music Assistant Provider (MVP scaffold)

This folder contains a Music Assistant custom music provider that talks to the local `resolver/` service in this repo.

## Pieces
- **MA provider (Python):** `ma-provider-slapachord/slapachord/`
- **Resolver service (Kotlin/JVM):** `resolver/` (uses BitChord/SlapaChord shared Innertube + StreamResolver)

## Status
- ✅ Resolver compiles and smoke-tested locally (search + real stream URL resolution)
- ✅ Endpoints: `/health`, `/auth`, `/search`, `/browse/{browseId}`, `/album/{browseId}`, `/artist/{browseId}`, `/playlist/{browseId}`, `/next/{videoId}`, `/stream/{videoId}`
- ✅ MA provider scaffold: config flow (resolver URL + YT Music cookie), search mapping, stream details with headers
- ⚠️ TODO: full MA metadata mapping (track/album/artist/playlist details), audio format fidelity, browse/library sync, YT Music login parity with BitChord

## Run resolver
From repo root:

```bash
./gradlew :resolver:run
```

Or Docker:

```bash
docker compose -f resolver/docker-compose.yml up --build
```

Resolver default: `http://127.0.0.1:8787` (set `PORT` to change).

## Auth (YouTube Music)
POST cookie (same account as BitChord):

```bash
curl -X POST http://127.0.0.1:8787/auth -H "Content-Type: application/json" -d "{\"cookie\":\"...\"}"
```

## Install in Music Assistant
1. Copy `ma-provider-slapachord/slapachord` into your MA custom providers location (or install as local provider per MA docs).
2. Restart MA / reload providers.
3. Add provider "SlapaChord (BitChord resolver)" and set:
   - Resolver URL (LAN/Tailscale URL of resolver)
   - YouTube Music cookie (optional but needed for account-specific behavior)
4. Use SlapaChord as source/player as desired; disable YouTube Music provider if replacing it.

## Security
- Do not commit cookies/tokens.
- Keep resolver on LAN/Tailscale only.
