# SlapaChord Music Assistant Provider (scaffold)

This folder contains an MVP scaffold for a **Music Assistant music provider** that talks to the `resolver/` service in this repo.

## What it is
- MA provider (Python): `ma-provider-slapachord/slapachord/`
- Resolver service (Kotlin/JVM): `resolver/` (uses BitChord/SlapaChord shared Innertube logic)

## Status
- ✅ Scaffolded: provider manifest, provider class, resolver HTTP API skeleton
- ✅ Resolver: `/health`, `/auth`, `/search`, `/browse/{browseId}`, `/next/{videoId}`
- ⚠️ TODO: map Innertube responses to MA media items
- ⚠️ TODO: implement `/stream/{videoId}` with BitChord/NewPipe+InnerTubeX resolver parity
- ⚠️ TODO: MA setup flow UI for resolver URL + YouTube Music cookie

## Intended setup
1. Run resolver service (from repo root):
   - `./gradlew :resolver:run` (needs Java 17)
   - Env: `PORT=8787`
2. Install provider into Music Assistant as a custom/community provider.
3. Configure resolver URL and YouTube Music cookie (same account as BitChord).

## Security
- Do not commit cookies/tokens.
- Resolver should run on LAN/Tailscale only.
