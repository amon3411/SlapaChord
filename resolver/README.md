# SlapaChord Resolver (MVP)

Headless JVM service exposing BitChord/SlapaChord's shared Innertube logic over HTTP for the Music Assistant provider.

## Run

```bash
./gradlew :resolver:run
```

Env:
- `PORT` (default `8787`)

## Endpoints (MVP)
- `GET /health`
- `GET /auth/status`
- `POST /auth` `{ "cookie": "..." }` (YouTube Music cookie, same account as BitChord)
- `DELETE /auth`
- `GET /search?q=...&type=song|video|album|artist|playlist`
- `GET /browse/{browseId}`
- `GET /next/{videoId}`
- `GET /stream/{videoId}` (TODO: wire BitChord NewPipe/InnerTubeX stream resolver)

## Notes
- This is an MVP scaffold. It reuses shared Innertube for search/browse, but full stream-resolution parity with the Android app still needs to be wired.
- Keep it on LAN/Tailscale only; do not expose publicly.
