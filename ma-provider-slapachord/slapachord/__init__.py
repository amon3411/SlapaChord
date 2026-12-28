"""SlapaChord music provider for Music Assistant.

MVP: delegates search/resolve to a local SlapaChord resolver service.
The resolver uses BitChord/SlapaChord shared Innertube logic.

Status: scaffold/MVP. Needs real-world testing against MA version and full mapping.
"""

from __future__ import annotations

from typing import Any

import aiohttp

from urllib.parse import parse_qs, urlparse
import time

from music_assistant_models.enums import (
    ContentType,
    MediaItemImageType,
    MediaType,
    ProviderFeature,
    StreamType,
)
from music_assistant_models.media_items import (
    Album,
    Artist,
    ItemMapping,
    MediaItemImage,
    Playlist,
    ProviderMapping,
    SearchResults,
    Track,
    UniqueList,
)
from music_assistant_models.streamdetails import AudioFormat, StreamDetails

from music_assistant.models.music_provider import MusicProvider

SUPPORTED_FEATURES = {
    ProviderFeature.SEARCH,
}


async def setup(mass, manifest, config):
    return SlapaChordProvider(mass, manifest, config, SUPPORTED_FEATURES)


class SlapaChordProvider(MusicProvider):
    """MA provider backed by a SlapaChord/BitChord resolver service."""

    def __init__(self, mass, manifest, config, supported_features):
        super().__init__(mass, manifest, config, supported_features)
        self._session: aiohttp.ClientSession | None = None
        self._base_url = str(self.config.get_value("resolver_url") or "http://127.0.0.1:8787").rstrip("/")
        self._cookie = str(self.config.get_value("ytmusic_cookie") or "")
        self._token = str(self.config.get_value("resolver_token") or "")

    async def handle_async_init(self) -> None:
        self._session = aiohttp.ClientSession()
        if self._cookie:
            await self._post_json("/auth", {"cookie": self._cookie})

    async def unload(self, is_removed: bool = False) -> None:
        if self._session:
            await self._session.close()
            self._session = None

    def _auth_headers(self) -> dict[str, str] | None:
        return {"Authorization": f"Bearer {self._token}"} if self._token else None

    async def _get_json(self, path: str, **params: Any) -> dict[str, Any]:
        assert self._session
        async with self._session.get(f"{self._base_url}{path}", params=params, headers=self._auth_headers(), timeout=aiohttp.ClientTimeout(total=30)) as resp:
            resp.raise_for_status()
            return await resp.json()

    async def _post_json(self, path: str, body: dict[str, Any]) -> dict[str, Any]:
        assert self._session
        async with self._session.post(f"{self._base_url}{path}", json=body, headers=self._auth_headers(), timeout=aiohttp.ClientTimeout(total=30)) as resp:
            resp.raise_for_status()
            return await resp.json()

    def _provider_mapping(self, item_id: str, url: str | None = None) -> ProviderMapping:
        return ProviderMapping(
            item_id=item_id,
            provider_domain=self.domain,
            provider_instance=self.instance_id,
            url=url,
            audio_format=AudioFormat(content_type=ContentType.OPUS),
        )

    def _track(self, item: dict[str, Any]) -> Track:
        track_id = str(item.get("videoId") or item.get("id"))
        name = str(item.get("title") or "Unknown")
        artist_name = str(item.get("artist") or "Unknown Artist")
        track = Track(item_id=track_id, provider=self.lookup_key, name=name, provider_mappings={self._provider_mapping(track_id)})
        track.artists = UniqueList([ItemMapping(media_type=MediaType.ARTIST, item_id=artist_name, provider=self.lookup_key, name=artist_name)])
        if item.get("album"):
            track.album = ItemMapping(media_type=MediaType.ALBUM, item_id=str(item.get("album")), provider=self.lookup_key, name=str(item.get("album")))
        if item.get("duration"):
            track.duration = int(item["duration"])
        if item.get("thumbnail"):
            track.metadata.images = UniqueList([MediaItemImage(type=MediaItemImageType.THUMB, path=str(item["thumbnail"]), provider=self.lookup_key, remotely_accessible=True)])
        return track

    async def search(self, search_query: str, media_types: list[MediaType], limit: int = 10) -> SearchResults:
        result = SearchResults()
        types = media_types or [MediaType.TRACK, MediaType.ALBUM, MediaType.ARTIST, MediaType.PLAYLIST]
        if MediaType.TRACK in types:
            data = await self._get_json("/search", q=search_query, type="song")
            for item in (data.get("items") or [])[:limit]:
                try:
                    result.tracks.append(self._track(item))
                except Exception:
                    self.logger.debug("Skipping unparseable track item: %s", item)
        if MediaType.ALBUM in types:
            data = await self._get_json("/search", q=search_query, type="album")
            for item in (data.get("items") or [])[:limit]:
                try:
                    result.albums.append(Album(item_id=str(item.get("id")), provider=self.lookup_key, name=str(item.get("title") or "Unknown"), provider_mappings={self._provider_mapping(str(item.get("id")))}))
                except Exception:
                    self.logger.debug("Skipping unparseable album item: %s", item)
        if MediaType.ARTIST in types:
            data = await self._get_json("/search", q=search_query, type="artist")
            for item in (data.get("items") or [])[:limit]:
                try:
                    result.artists.append(Artist(item_id=str(item.get("id")), provider=self.lookup_key, name=str(item.get("title") or "Unknown"), provider_mappings={self._provider_mapping(str(item.get("id")))}))
                except Exception:
                    self.logger.debug("Skipping unparseable artist item: %s", item)
        if MediaType.PLAYLIST in types:
            data = await self._get_json("/search", q=search_query, type="playlist")
            for item in (data.get("items") or [])[:limit]:
                try:
                    result.playlists.append(Playlist(item_id=str(item.get("id")), provider=self.lookup_key, name=str(item.get("title") or "Unknown"), provider_mappings={self._provider_mapping(str(item.get("id")))}))
                except Exception:
                    self.logger.debug("Skipping unparseable playlist item: %s", item)
        return result

    async def get_track(self, prov_track_id: str) -> Track:
        data = await self._get_json(f"/track/{prov_track_id}")
        item = data.get("item") or {}
        if item:
            return self._track(item)
        return Track(item_id=prov_track_id, provider=self.lookup_key, name=prov_track_id, provider_mappings={self._provider_mapping(prov_track_id)})

    async def get_album(self, prov_album_id: str) -> Album:
        data = await self._get_json(f"/album/{prov_album_id}")
        name = str(data.get("title") or prov_album_id)
        album = Album(item_id=prov_album_id, provider=self.lookup_key, name=name, provider_mappings={self._provider_mapping(prov_album_id)})
        return album

    async def get_artist(self, prov_artist_id: str) -> Artist:
        data = await self._get_json(f"/artist/{prov_artist_id}")
        name = str(data.get("title") or prov_artist_id)
        artist = Artist(item_id=prov_artist_id, provider=self.lookup_key, name=name, provider_mappings={self._provider_mapping(prov_artist_id)})
        return artist

    async def get_playlist(self, prov_playlist_id: str) -> Playlist:
        data = await self._get_json(f"/playlist/{prov_playlist_id}")
        name = str(data.get("title") or prov_playlist_id)
        playlist = Playlist(item_id=prov_playlist_id, provider=self.lookup_key, name=name, provider_mappings={self._provider_mapping(prov_playlist_id)})
        return playlist

    async def get_playlist_tracks(self, prov_playlist_id: str, page: int = 0) -> list[Track]:
        if page > 0:
            return []
        data = await self._get_json(f"/playlist/{prov_playlist_id}")
        tracks: list[Track] = []
        for item in (data.get("items") or []):
            try:
                tracks.append(self._track(item))
            except Exception:
                self.logger.debug("Skipping unparseable playlist track: %s", item)
        return tracks

    async def get_album_tracks(self, prov_album_id: str) -> list[Track]:
        data = await self._get_json(f"/album/{prov_album_id}")
        tracks: list[Track] = []
        for item in (data.get("items") or []):
            try:
                tracks.append(self._track(item))
            except Exception:
                self.logger.debug("Skipping unparseable album track: %s", item)
        return tracks


    async def get_stream_details(self, item_id: str, media_type: MediaType) -> StreamDetails:
        data = await self._get_json(f"/stream/{item_id}")
        url = data.get("url")
        if not url:
            raise RuntimeError(data.get("message") or "Stream not available")
        # googlevideo URLs carry mime + expire: report the real format/expiry
        # so MA doesn't treat the stream as unknown/permanent.
        params = parse_qs(urlparse(url).query)
        content_type = ContentType.OPUS
        if mime := params.get("mime", [None])[0]:
            subtype = mime.split("/")[-1].split(";")[0].strip()
            parsed_type = ContentType.try_parse(subtype)
            if parsed_type != ContentType.UNKNOWN:
                content_type = parsed_type
        expiration = None
        if expire_ts := params.get("expire", [None])[0]:
            try:
                expiration = max(60, int(expire_ts) - int(time.time()))
            except (TypeError, ValueError):
                expiration = None
        return StreamDetails(
            provider=self.instance_id,
            item_id=item_id,
            audio_format=AudioFormat(content_type=content_type),
            media_type=media_type,
            stream_type=StreamType.HTTP,
            path=url,
            headers=data.get("headers") or {},
            can_seek=False,
            allow_seek=True,
            expiration=expiration,
            data={"headers": data.get("headers") or {}},
        )




