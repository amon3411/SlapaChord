"""Config flow for SlapaChord MA provider."""

from __future__ import annotations

from typing import Any

from music_assistant_models.config_entries import ConfigEntry, ConfigValueType


async def get_config_entries(
    mass,
    instance_id: str | None = None,
    action: str | None = None,
    values: dict[str, Any] | None = None,
) -> tuple[ConfigEntry, ...]:
    values = values or {}
    return (
        ConfigEntry(
            key="resolver_url",
            type=ConfigValueType.STRING,
            label="Resolver URL",
            required=True,
            default_value="http://127.0.0.1:8787",
            value=values.get("resolver_url", "http://127.0.0.1:8787"),
        ),
        ConfigEntry(
            key="resolver_token",
            type=ConfigValueType.SECURE_STRING,
            label="Resolver token (if RESOLVER_TOKEN is set on the resolver)",
            required=False,
            default_value="",
            value=values.get("resolver_token", ""),
        ),
        ConfigEntry(
            key="ytmusic_cookie",
            type=ConfigValueType.SECURE_STRING,
            label="YouTube Music cookie (same as BitChord)",
            required=False,
            default_value="",
            value=values.get("ytmusic_cookie", ""),
        ),
    )
