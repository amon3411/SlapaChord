# SlapaChord TV — Home Assistant bridge

This folder contains a small custom HA integration that exposes the TV app as a local media player.

## What it provides

- Entity: `media_player.slapachord_tv` (name: "SlapaChord TV")
- Transport: MQTT (local push)
- State topic: `slapachord/tv/state`
- Command topic: `slapachord/tv/command`
- Availability topic: `slapachord/tv/availability`

The TV app publishes state/availability and listens for commands (`play`, `pause`, `next`, `previous`).

## Install

1. Copy `ha/slapachord_tv/` to your Home Assistant config:
   - `<config>/custom_components/slapachord_tv/`
2. Ensure the MQTT integration is configured in HA and connected to the same broker as the TV.
3. Add to `configuration.yaml`:

   ```yaml
   media_player:
     - platform: slapachord_tv
   ```

4. Restart Home Assistant.

## Trippy Mode group

When the SlapaChord player appears (MQTT `media_player.slapachord_tv`, and/or the Music Assistant player entity if you expose it through MA), add it to the Trippy Mode group so it follows the room scene.

Example (HA group helper / YAML group):

```yaml
# configuration.yaml (example)
media_player:
  - platform: group
    name: Trippy Mode
    entities:
      - media_player.existing_player
      - media_player.slapachord_tv   # add when available
```

If the entity id differs (e.g. a Music Assistant-provided player name), use the actual entity id shown in **Settings → Devices & Services → Entities**. Do not add TCL/AVR entities to this group unless intended.

## Notes

- HA's built-in MQTT integration does not auto-discover `media_player`; this custom platform is the bridge.
- The entity becomes available when the TV publishes `online` to `slapachord/tv/availability`.
