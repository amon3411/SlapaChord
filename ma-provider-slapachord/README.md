# SlapaChord Music Assistant Provider (MVP scaffold)

This folder contains a Music Assistant custom music provider that talks to the local `resolver/` service in this repo.

## Pieces
- **MA provider (Python):** `ma-provider-slapachord/slapachord/`
- **Resolver service (Kotlin/JVM):** `resolver/` (uses BitChord/SlapaChord shared Innertube + StreamResolver)

## Status
- ✅ Resolver compiles and smoke-tested locally (search + real stream URL resolution)
- ✅ Endpoints: `/health`, `/auth`, `/search`, `/browse/{browseId}`, `/album/{browseId}`, `/artist/{browseId}`, `/playlist/{browseId}`, `/next/{videoId}`, `/stream/{videoId}`
- ✅ MA provider: config flow (resolver URL + optional resolver token + YT Music cookie), search mapping, stream details with real `AudioFormat`/expiry parsed from the stream URL
- ✅ Resolver hardening: configurable bind host (`HOST`, default `127.0.0.1`; Docker sets `0.0.0.0`), optional bearer token (`RESOLVER_TOKEN`, `/health` stays open), YouTube cookie persisted to `COOKIE_FILE` (or `YTMUSIC_COOKIE` env)
- ⚠️ Install on a given MA server still needs an authenticated MA admin session (or direct access to its data dir): copy `slapachord/` into the server's custom/community providers folder and restart, then add the provider in the UI. A staged copy for the author's HA host lives at `/share/music_assistant/custom_providers/slapachord` on `192.168.1.104`.
- ⚠️ TODO: full MA metadata mapping (track/album/artist/playlist details), browse/library sync, YT Music login parity with BitChord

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
