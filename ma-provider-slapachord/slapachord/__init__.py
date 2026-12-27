"""SlapaChord music provider for Music Assistant.

MVP scaffold: delegates search/browse to a SlapaChord resolver service.
The resolver service (see /resolver in this repo) uses BitChord's shared Innertube logic.

This is a starting point, not a finished provider: stream resolution and full mapping
need to be completed to match BitChord mobile/TV behavior.
"""

from __future__ import annotations

from typing import Any

import aiohttp

from music_assistant_models.enums import MediaType, ProviderFeature, StreamType
from music_assistant_models.media_items import (
    Album,
    Artist,
    MediaItemType,
    Playlist,
    SearchResults,
    Track,
)
from music_assistant_models.streamdetails import StreamDetails

from music_assistant.models.music_provider import MusicProvider

SUPPORTED_FEATURES = {
    ProviderFeature.SEARCH,
    ProviderFeature.BROWSE,
}


async def setup(mass, manifest, config):
    return SlapaChordProvider(mass, manifest, config, SUPPORTED_FEATURES)


class SlapaChordProvider(MusicProvider):
    """MA provider backed by a SlapaChord/BitChord resolver service."""

    def __init__(self, mass, manifest, config, supported_features):
        super().__init__(mass, manifest, config, supported_features)
        self._session: aiohttp.ClientSession | None = None
        self._base_url = str(config.get_value("resolver_url") or "http://127.0.0.1:8787").rstrip("/")
        self._cookie = str(config.get_value("ytmusic_cookie") or "")

    async def handle_async_init(self) -> None:
        self._session = aiohttp.ClientSession()
        if self._cookie:
            await self._post_json("/auth", {"cookie": self._cookie})

    async def unload(self, is_removed: bool = False) -> None:
        if self._session:
            await self._session.close()
            self._session = None

    async def _get_json(self, path: str, **params: Any) -> dict[str, Any]:
        assert self._session
        async with self._session.get(f"{self._base_url}{path}", params=params, timeout=aiohttp.ClientTimeout(total=30)) as resp:
            resp.raise_for_status()
            return await resp.json()

    async def _post_json(self, path: str, body: dict[str, Any]) -> dict[str, Any]:
        assert self._session
        async with self._session.post(f"{self._base_url}{path}", json=body, timeout=aiohttp.ClientTimeout(total=30)) as resp:
            resp.raise_for_status()
            return await resp.json()

    async def search(self, search_query: str, media_types: list[MediaType], limit: int = 10) -> SearchResults:
        # MVP: song search only. Expand to album/artist/playlist mapping.
        result = SearchResults()
        if not media_types or MediaType.TRACK in media_types:
            data = await self._get_json("/search", q=search_query, type="song")
            # TODO: map Innertube raw response into MA Track objects.
            # For now return empty results but keep provider bootable.
            _ = data
        return result

    async def get_stream_details(self, item_id: str, media_type: MediaType) -> StreamDetails:
        # TODO: call resolver /stream/{item_id} once stream resolution is implemented.
        data = await self._get_json(f"/stream/{item_id}")
        url = data.get("url")
        if not url:
            raise RuntimeError(data.get("message") or "Stream not available")
        return StreamDetails(
            provider=self.lookup_key,
            item_id=item_id,
            audio_format=data.get("audio_format"),
            media_type=media_type,
            stream_type=StreamType.HTTP,
            path=url,
            can_seek=True,
            allow_seek=True,
        )
