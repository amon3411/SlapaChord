"""A Home Assistant media_player backed by the SlapaChord TV MQTT bridge.

The TV app publishes JSON on `slapachord/tv/state` and listens for JSON commands
on `slapachord/tv/command`. HA core's built-in MQTT integration does not support
media_player discovery, so this small platform provides the entity directly.

Enable in configuration.yaml:

    media_player:
      - platform: slapachord_tv
"""

from __future__ import annotations

import json
import logging
from datetime import datetime, timezone

from homeassistant.components import mqtt
from homeassistant.components.media_player import (
    MediaPlayerEntity,
    MediaPlayerEntityFeature,
    MediaPlayerState,
)
from homeassistant.core import HomeAssistant, callback
from homeassistant.exceptions import PlatformNotReady
from homeassistant.helpers.entity_platform import AddEntitiesCallback
from homeassistant.helpers.typing import ConfigType, DiscoveryInfoType

_LOGGER = logging.getLogger(__name__)

STATE_TOPIC = "slapachord/tv/state"
COMMAND_TOPIC = "slapachord/tv/command"
AVAILABILITY_TOPIC = "slapachord/tv/availability"

VALID_STATES = {
    "playing",
    "paused",
    "idle",
    "off",
    "buffering",
}


async def async_setup_platform(
    hass: HomeAssistant,
    config: ConfigType,
    async_add_entities: AddEntitiesCallback,
    discovery_info: DiscoveryInfoType | None = None,
) -> None:
    """Set up the SlapaChord TV media player."""
    if not await mqtt.async_wait_for_mqtt_client(hass):
        raise PlatformNotReady("MQTT is not connected yet")
    async_add_entities([SlapaChordTvPlayer()])


class SlapaChordTvPlayer(MediaPlayerEntity):
    """Mirror of the SlapaChord TV player."""

    _attr_name = "SlapaChord TV"
    _attr_unique_id = "slapachord_tv"
    _attr_supported_features = (
        MediaPlayerEntityFeature.PLAY
        | MediaPlayerEntityFeature.PAUSE
        | MediaPlayerEntityFeature.NEXT_TRACK
        | MediaPlayerEntityFeature.PREVIOUS_TRACK
    )
    _attr_state = MediaPlayerState.IDLE
    _attr_available = False
    _attr_media_content_type = "music"

    async def async_added_to_hass(self) -> None:
        """Subscribe to MQTT state and availability topics."""
        self.async_on_remove(
            await mqtt.async_subscribe(
                self.hass, STATE_TOPIC, self._state_received, qos=0
            )
        )
        self.async_on_remove(
            await mqtt.async_subscribe(
                self.hass, AVAILABILITY_TOPIC, self._availability_received, qos=1
            )
        )

    @callback
    def _state_received(self, message: mqtt.ReceiveMessage) -> None:
        try:
            data = json.loads(message.payload)
        except (ValueError, TypeError):
            _LOGGER.debug("Ignoring non-JSON state on %s", STATE_TOPIC)
            return
        if not isinstance(data, dict):
            return

        state = str(data.get("state", "idle")).lower()
        self._attr_state = (
            MediaPlayerState(state) if state in VALID_STATES else MediaPlayerState.IDLE
        )
        self._attr_media_title = str(data.get("title") or "") or None
        self._attr_media_artist = str(data.get("artist") or "") or None
        self._attr_media_album_name = str(data.get("album") or "") or None
        self._attr_media_duration = self._as_number(data.get("duration"))
        position = self._as_number(data.get("position"))
        if position is not None:
            self._attr_media_position = position
            self._attr_media_position_updated_at = datetime.now(timezone.utc)
        self.async_write_ha_state()

    @callback
    def _availability_received(self, message: mqtt.ReceiveMessage) -> None:
        payload = message.payload
        if isinstance(payload, bytes):
            payload = payload.decode("utf-8", errors="replace")
        self._attr_available = str(payload).lower() == "online"
        self.async_write_ha_state()

    @staticmethod
    def _as_number(value: object) -> float | None:
        try:
            return max(0.0, float(value))  # type: ignore[arg-type]
        except (TypeError, ValueError):
            return None

    async def _command(self, action: str) -> None:
        await mqtt.async_publish(
            self.hass,
            COMMAND_TOPIC,
            json.dumps({"action": action}),
            qos=1,
        )

    async def async_play(self) -> None:
        await self._command("play")

    async def async_pause(self) -> None:
        await self._command("pause")

    async def async_media_next_track(self) -> None:
        await self._command("next")

    async def async_media_previous_track(self) -> None:
        await self._command("previous")
