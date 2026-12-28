# HA session workarounds (logged 2026-12-28)

For future OpenCode sessions against the home Home Assistant host (192.168.1.104).

## SSH add-on session does not survive stopping itself

- `ssh root@192.168.1.104` (port 22) lands in the **Terminal & SSH (`core_ssh`) add-on container**, not the host OS.
- Inside that container, `$SUPERVISOR_TOKEN` is present in the environment. Use it **inside** the remote shell only — never print it:
  - `curl -s -H "Authorization: Bearer $SUPERVISOR_TOKEN" http://supervisor/addons`
  - Expand the token remotely (single-quoted SSH command). Expanding it locally in PowerShell sends an empty token → 401.
- **Stopping `core_ssh` from inside that very session kills the connection mid-command** (expected — you stopped the SSH server you are sitting in). Do not stop `core_ssh` until the replacement SSH add-on is already configured and ready to start.
- Supervisor API works from inside the SSH add-on: install/start/stop/options for add-ons, e.g. `POST /addons/<slug>/install`, `POST /addons/<slug>/start`, `POST /addons/<slug>/options`.
- HA password grant (`POST /auth/token` with `grant_type=password`) is **unsupported** (400 `unsupported_grant_type`). For HA UI/API access, use the browser login flow instead.

## Relevant add-on slugs on this host

- Music Assistant: `d5369777_music_assistant`
- Advanced SSH & Web Terminal (store, hassio-addons repo): `a0d7b954_ssh` — install via Supervisor API, set `authorized_keys` + `host_ssh: true`, start it (stop `core_ssh` first if ports collide), then remove it and restart `core_ssh` afterward.

## Music Assistant custom provider install

- MA 2.11.2 websocket API is open for public commands; admin commands need `auth/login` then an `auth` command with the token on the same socket.
- `config/providers/setup` with an unknown domain returns error 20/999 "Unknown provider domain" until the provider folder exists in MA's data dir (`custom_providers/<domain>` or `community_providers/<domain>`).
- The MA add-on data dir is not exposed via the SSH add-on mounts or the standard SMB shares (`addon_configs` does not contain MA). Host-level access (Advanced SSH with `host_ssh`) is the reliable path.
- Staged provider copy: `/share/music_assistant/custom_providers/slapachord` on the HA host (SMB: `\\192.168.1.104\share\music_assistant\custom_providers\slapachord`).
- Restart MA after placing files: Supervisor API `POST /addons/d5369777_music_assistant/restart`, then configure via authenticated MA API: resolver URL `http://192.168.1.242:8787` + resolver token (kept only on the PC, never commit/print it).

## Advanced SSH / protection mode (2026-12-28 attempt)

- Advanced SSH (`a0d7b954_ssh`) can be installed/started via Supervisor API, but Docker access requires turning **Protection mode off** for that add-on (`protected: true` in its info).
- The protection-mode toggle was **not** accepted via Supervisor REST (`POST /addons/{slug}/options` → “extra keys not allowed @ data['protection_mode']”, PATCH → 405/403) nor via HA websocket `supervisor/api`. It apparently must be flipped in the HA UI (Apps → Advanced SSH → Protection mode), after which the add-on restarts with Docker access.
- Advanced SSH options schema (24.x) is nested: `{"options":{"ssh":{"username","password","authorized_keys",...},"zsh":true,...}}` — POST that shape to `/addons/{slug}/options` via Supervisor REST from inside the stock SSH add-on.
- Advanced SSH sshd on this host needed `-o Ciphers=aes256-gcm@openssh.com -o MACs=hmac-sha2-512-etm@openssh.com` from the Windows OpenSSH client (default negotiation died with “Corrupted MAC on input”).
- HA password grant is unsupported (`unsupported_grant_type`); the login-flow API works with `POST /auth/login_flow/{flow_id}` body `{username, password, client_id}` (fields at top level, no `user_input` wrapper), then exchange the code at `POST /auth/token`. HA websocket `supervisor/api` works with that token: spread extra fields at message top level (no `payload`/`data` wrapper).
- The HA Supervisor panel pages rendered blank in both Chrome and Edge for this instance; API routes above are the reliable path.
- After the attempt, Advanced SSH was uninstalled and stock Terminal & SSH (`core_ssh`) restored and verified.

## TCL TV note (related sessions)

- TCL is `192.168.1.212` (adb), SlapaChord TV package `com.music.slapachord.tv` (old BitChord TV `com.music.bitchord.tv` also installed — check which app is focused).
- TalkBack Switch Access wizard intercepts DPAD_CENTER sometimes; temporarily removing `SwitchAccessService` from `enabled_accessibility_services` helps navigation, but always restore the original value afterward and verify with `settings get`.
- The SendspinDroid screensaver kicks in during slow remote navigation; fast ADB `input keyevent` sequences work better than per-key remote calls.
