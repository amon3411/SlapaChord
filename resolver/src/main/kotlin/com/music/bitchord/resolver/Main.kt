package com.music.bitchord.resolver

import com.music.bitchord.data.innertube.Innertube
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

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
data class SearchResponse(val query: String, val type: String, val raw: JsonObject)

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8787
    val json = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true }

    embeddedServer(CIO, port = port, host = "0.0.0.0") {
        install(ContentNegotiation) { json(json) }
        routing {
            get("/health") { call.respond(mapOf("ok" to true, "service" to "slapachord-resolver")) }

            route("/auth") {
                get("/status") { call.respond(AuthStatus(signedIn = !Innertube.cookie.isNullOrBlank())) }
                post {
                    val req = runCatching { call.receive<AuthRequest>() }.getOrDefault(AuthRequest())
                    Innertube.cookie = req.cookie?.takeIf { it.isNotBlank() }
                    call.respond(AuthStatus(signedIn = !Innertube.cookie.isNullOrBlank()))
                }
                delete {
                    Innertube.cookie = null
                    call.respond(AuthStatus(signedIn = false))
                }
            }

            // Search (YouTube Music). type maps to Innertube search params where available.
            get("/search") {
                val q = call.request.queryParameters["q"]?.trim().orEmpty()
                val type = call.request.queryParameters["type"]?.trim().orEmpty().ifEmpty { "song" }
                if (q.isBlank()) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "missing q"))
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
                call.respond(SearchResponse(query = q, type = type, raw = raw))
            }

            // Generic browse by browseId (albums/artists/playlists use browse ids).
            get("/browse/{browseId}") {
                val browseId = call.parameters["browseId"].orEmpty()
                if (browseId.isBlank()) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "missing browseId"))
                    return@get
                }
                call.respond(Innertube.browse(browseId))
            }

            // Next/track details (player-like metadata). Full stream URL resolution is TODO.
            get("/next/{videoId}") {
                val videoId = call.parameters["videoId"].orEmpty()
                if (videoId.isBlank()) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "missing videoId"))
                    return@get
                }
                call.respond(Innertube.next(videoId))
            }

            // TODO: /stream/{videoId} - resolve playable URL using BitChord's NewPipe/InnerTubeX path.
            get("/stream/{videoId}") {
                call.respond(
                    HttpStatusCode.NotImplemented,
                    mapOf(
                        "error" to "stream_resolution_not_implemented",
                        "message" to "TODO: wire BitChord NewPipe/InnerTubeX stream resolver (app-side logic) into this service"
                    )
                )
            }
        }
    }.start(wait = true)
}
