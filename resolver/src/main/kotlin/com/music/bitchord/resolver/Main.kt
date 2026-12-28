package com.music.bitchord.resolver

import com.music.bitchord.data.innertube.Innertube
import com.music.bitchord.data.innertube.InnertubeParser
import com.music.bitchord.data.innertube.InnerTubeXResolver
import com.music.bitchord.data.innertube.StreamResolver
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.UserIdPrincipal
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.bearer
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * Minimal SlapaChord resolver HTTP API (MVP).
 *
 * Goal: expose BitChord/SlapaChord's Innertube-backed behavior for a Music Assistant provider.
 * NOTE: This is a scaffold. Stream resolution parity with the Android app (NewPipe/InnerTubeX)
 * still needs to be ported/wired; search/browse/next work through shared Innertube.
 */
@Serializable
data class AuthRequest(val cookie: String? = null)

@Serializable
data class AuthStatus(val signedIn: Boolean)

@Serializable
data class ItemDto(
    val id: String,
    val type: String,
    val title: String,
    val artist: String? = null,
    val album: String? = null,
    val duration: Int? = null,
    val thumbnail: String? = null,
    val browseId: String? = null,
    val videoId: String? = null,
)

@Serializable
data class SearchResponse(
    val query: String,
    val type: String,
    val items: List<ItemDto> = emptyList(),
    val raw: JsonObject? = null,
)

private val jsonFmt = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true }

private fun Song.toDto() = ItemDto(
    id = videoId,
    type = "track",
    title = title,
    artist = artist,
    album = albumName,
    duration = null,
    thumbnail = thumbnailUrl,
    videoId = videoId,
)

private fun SearchResult.toDto(): ItemDto? = when (this) {
    is SearchResult.Track -> song.toDto()
    is SearchResult.TopTrack -> song.toDto()
    is SearchResult.Browse -> {
        val t = when (item.type.name.lowercase()) {
            "album" -> "album"
            "artist" -> "artist"
            "playlist" -> "playlist"
            else -> "browse"
        }
        ItemDto(
            id = item.browseId,
            type = t,
            title = item.title,
            artist = item.subtitle,
            thumbnail = item.thumbnailUrl,
            browseId = item.browseId,
        )
    }
}

private val cookieFile: java.io.File? = System.getenv("COOKIE_FILE")?.takeIf { it.isNotBlank() }?.let { java.io.File(it) }

private fun loadCookie() {
    val fromEnv = System.getenv("YTMUSIC_COOKIE")?.takeIf { it.isNotBlank() }
    val fromFile = runCatching { cookieFile?.takeIf { it.isFile }?.readText()?.trim()?.takeIf { it.isNotBlank() } }.getOrNull()
    Innertube.cookie = fromEnv ?: fromFile
}

private fun saveCookie() {
    val file = cookieFile ?: return
    runCatching {
        file.parentFile?.mkdirs()
        val cookie = Innertube.cookie
        if (cookie.isNullOrBlank()) file.delete() else file.writeText(cookie)
    }
}

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8787
    val host = System.getenv("HOST")?.takeIf { it.isNotBlank() } ?: "127.0.0.1"
    val json = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true }
    loadCookie()

    embeddedServer(CIO, port = port, host = host) {
        install(Authentication) {
            bearer("resolver") {
                realm = "slapachord-resolver"
                authenticate { cred ->
                    val token = System.getenv("RESOLVER_TOKEN")?.takeIf { it.isNotBlank() }
                    if (token == null || cred.token == token) UserIdPrincipal("resolver") else null
                }
            }
        }
        install(ContentNegotiation) { json(json) }
        routing {
            get("/health") {
                call.respond(buildJsonObject {
                    put("ok", true)
                    put("service", "slapachord-resolver")
                })
            }

            authenticate("resolver") {
            get("/") {
                val signedIn = !Innertube.cookie.isNullOrBlank()
                call.respondText(
                    """<!doctype html><html><head><meta charset="utf-8"><title>SlapaChord Resolver</title></head>
                    <body style="font-family:system-ui;max-width:720px;margin:40px auto;padding:0 16px">
                    <h2>SlapaChord Resolver</h2>
                    <p>Status: ${if (signedIn) "signed in (cookie set)" else "not signed in"}</p>
                    <p>POST /auth JSON {"cookie":"..."} with your YouTube Music cookie (same account as BitChord).</p>
                    <p>Endpoints: /health /search?q= /stream/{videoId} /album/{browseId} /artist/{browseId} /playlist/{browseId}</p>
                    </body></html>""".trimIndent(),
                    io.ktor.http.ContentType.Text.Html
                )
            }

            route("/auth") {
                get("/status") { call.respond(AuthStatus(signedIn = !Innertube.cookie.isNullOrBlank())) }
                post {
                    val req = runCatching { call.receive<AuthRequest>() }.getOrDefault(AuthRequest())
                    Innertube.cookie = req.cookie?.takeIf { it.isNotBlank() }
                    saveCookie()
                    call.respond(AuthStatus(signedIn = !Innertube.cookie.isNullOrBlank()))
                }
                delete {
                    Innertube.cookie = null
                    saveCookie()
                    call.respond(AuthStatus(signedIn = false))
                }
            }

            // Search (YouTube Music). type maps to Innertube search params where available.
            get("/search") {
                val q = call.request.queryParameters["q"]?.trim().orEmpty()
                val type = call.request.queryParameters["type"]?.trim().orEmpty().ifEmpty { "song" }
                if (q.isBlank()) {
                    call.respond(HttpStatusCode.BadRequest, buildJsonObject { put("error", "missing q") })
                    return@get
                }
                val params = when (type.lowercase()) {
                    "song", "songs", "track", "tracks" -> "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"
                    "video", "videos" -> "EgWKAQIQAWoKEAkQChAFEAMQBA%3D%3D"
                    "album", "albums" -> "EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D"
                    "artist", "artists" -> "EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D"
                    "playlist", "playlists" -> "EgeKAQQoAEABagoQAxAEEAoQCRAF"
                    else -> null
                }
                val raw = Innertube.search(q, params = params, anonymous = Innertube.cookie.isNullOrBlank())
                val items = runCatching {
                    when (type.lowercase()) {
                        "song", "songs", "track", "tracks" -> InnertubeParser.parseSearchSongs(raw).map { it.toDto() }
                        else -> InnertubeParser.parseSearch(raw).mapNotNull { it.toDto() }
                    }
                }.getOrDefault(emptyList())
                call.respond(SearchResponse(query = q, type = type, items = items))
            }

            // Generic browse by browseId (albums/artists/playlists use browse ids).
            get("/browse/{browseId}") {
                val browseId = call.parameters["browseId"].orEmpty()
                if (browseId.isBlank()) {
                    call.respond(HttpStatusCode.BadRequest, buildJsonObject { put("error", "missing browseId") })
                    return@get
                }
                call.respond(Innertube.browse(browseId))
            }

            get("/album/{browseId}") {
                val browseId = call.parameters["browseId"].orEmpty()
                if (browseId.isBlank()) {
                    call.respond(HttpStatusCode.BadRequest, buildJsonObject { put("error", "missing browseId") })
                    return@get
                }
                val raw = Innertube.browse(browseId)
                val songs = runCatching { InnertubeParser.collectSongsDeep(raw).map { it.toDto() } }.getOrDefault(emptyList())
                call.respond(buildJsonObject {
                    put("browseId", browseId)
                    put("type", "album")
                    put("items", jsonFmt.encodeToJsonElement(kotlinx.serialization.builtins.ListSerializer(ItemDto.serializer()), songs))
                    put("raw", raw)
                })
            }

            get("/artist/{browseId}") {
                val browseId = call.parameters["browseId"].orEmpty()
                if (browseId.isBlank()) {
                    call.respond(HttpStatusCode.BadRequest, buildJsonObject { put("error", "missing browseId") })
                    return@get
                }
                val raw = Innertube.browse(browseId)
                val songs = runCatching { InnertubeParser.collectSongsDeep(raw).map { it.toDto() } }.getOrDefault(emptyList())
                call.respond(buildJsonObject {
                    put("browseId", browseId)
                    put("type", "artist")
                    put("items", jsonFmt.encodeToJsonElement(kotlinx.serialization.builtins.ListSerializer(ItemDto.serializer()), songs))
                    put("raw", raw)
                })
            }

            get("/playlist/{browseId}") {
                val browseId = call.parameters["browseId"].orEmpty()
                if (browseId.isBlank()) {
                    call.respond(HttpStatusCode.BadRequest, buildJsonObject { put("error", "missing browseId") })
                    return@get
                }
                val raw = Innertube.browse(browseId)
                val shelf = runCatching { InnertubeParser.parsePlaylistShelf(raw) }.getOrNull()
                val songs = (shelf?.songs ?: runCatching { InnertubeParser.collectSongsDeep(raw) }.getOrDefault(emptyList())).map { it.toDto() }
                call.respond(buildJsonObject {
                    put("browseId", browseId)
                    put("type", "playlist")
                    val cont = shelf?.continuation
                    if (cont != null) put("continuation", cont) else put("continuation", JsonNull)
                    put("items", jsonFmt.encodeToJsonElement(kotlinx.serialization.builtins.ListSerializer(ItemDto.serializer()), songs))
                    put("raw", raw)
                })
            }

            // Next/track details (player-like metadata). Full stream URL resolution is TODO.
            get("/next/{videoId}") {
                val videoId = call.parameters["videoId"].orEmpty()
                if (videoId.isBlank()) {
                    call.respond(HttpStatusCode.BadRequest, buildJsonObject { put("error", "missing videoId") })
                    return@get
                }
                call.respond(Innertube.next(videoId))
            }

            get("/track/{videoId}") {
                val videoId = call.parameters["videoId"].orEmpty()
                if (videoId.isBlank()) {
                    call.respond(HttpStatusCode.BadRequest, buildJsonObject { put("error", "missing videoId") })
                    return@get
                }
                val raw = Innertube.next(videoId)
                val song = runCatching {
                    InnertubeParser.parseWatchQueue(raw).firstOrNull { it.videoId == videoId }
                        ?: InnertubeParser.parseWatchQueue(raw).firstOrNull()
                }.getOrNull()
                call.respond(buildJsonObject {
                    put("videoId", videoId)
                    if (song != null) put("item", jsonFmt.encodeToJsonElement(ItemDto.serializer(), song.toDto())) else put("item", JsonNull)
                    put("raw", raw)
                })
            }

            // Resolve playable stream URL using BitChord's shared StreamResolver (InnerTubeX/NewPipe).
            get("/stream/{videoId}") {
                val videoId = call.parameters["videoId"].orEmpty()
                if (videoId.isBlank()) {
                    call.respond(HttpStatusCode.BadRequest, buildJsonObject { put("error", "missing videoId") })
                    return@get
                }
                val result = runCatching {
                    val url = StreamResolver.resolve(videoId)
                    val loudnessDb = StreamResolver.loudnessDbFor(videoId)
                    val headers = InnerTubeXResolver.headersFor(url).orEmpty()
                    buildJsonObject {
                        put("videoId", videoId)
                        put("url", url)
                        putJsonObject("headers") {
                            headers.forEach { (k, v) -> put(k, v) }
                        }
                        if (loudnessDb != null) put("loudnessDb", loudnessDb) else put("loudnessDb", JsonNull)
                    }
                }
                result.fold(
                    onSuccess = { call.respond(it) },
                    onFailure = { e ->
                        call.respond(
                            HttpStatusCode.BadGateway,
                            buildJsonObject {
                                put("error", "stream_resolve_failed")
                                put("message", e.message ?: e::class.java.simpleName)
                            }
                        )
                    }
                )
            }
            }
        }
    }.start(wait = true)
}
