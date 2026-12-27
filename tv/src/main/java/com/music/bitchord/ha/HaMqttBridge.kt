package com.music.bitchord.ha

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Mirrors the player to Home Assistant over MQTT and takes its commands back.
 *
 * HA sees one media_player entity through MQTT discovery; this bridge publishes
 * the state and subscribes to the command topic. Nothing leaves the LAN.
 *
 * Configured by pushing `ha_bridge.json` to the app's external files directory:
 *   /sdcard/Android/data/com.dev.bitchord.tv/files/ha_bridge.json
 * with keys `host`, `port`, `username`, `password`, `topic`.
 * Falls back to SharedPreferences `ha_bridge` (keys `broker`, `username`,
 * `password`, `topic`). Without a username/password the bridge stays off.
 */
class HaMqttBridge(
    private val controller: MediaController,
    config: Config,
) {
    data class Config(
        val broker: String,
        val username: String,
        val password: String,
        val topic: String,
    ) {
        companion object {
            fun load(context: Context): Config? {
                val file = listOfNotNull(
                    context.getExternalFilesDir(null)?.let { File(it, "ha_bridge.json") },
                    File(context.filesDir, "ha_bridge.json"),
                ).firstOrNull { it.isFile }
                if (file != null) {
                    val json = runCatching { JSONObject(file.readText(Charsets.UTF_8)) }.getOrNull()
                    if (json != null) {
                        val host = json.optString("host", "192.168.1.104")
                        val port = json.optInt("port", 1883)
                        val user = json.optString("username", "")
                        val pass = json.optString("password", "")
                        val topic = json.optString("topic", "slapachord/tv")
                        if (user.isNotBlank()) {
                            return Config("tcp://$host:$port", user, pass, topic)
                        }
                    }
                }
                val prefs: SharedPreferences =
                    context.applicationContext.getSharedPreferences("ha_bridge", Context.MODE_PRIVATE)
                val user = prefs.getString("username", "") ?: ""
                if (user.isBlank()) return null
                return Config(
                    broker = prefs.getString("broker", "tcp://192.168.1.104:1883") ?: "",
                    username = user,
                    password = prefs.getString("password", "") ?: "",
                    topic = prefs.getString("topic", "slapachord/tv") ?: "slapachord/tv",
                )
            }
        }
    }

    companion object {
        private const val TAG = "HaMqttBridge"
    }

    private val broker = config.broker
    private val username = config.username
    private val password = config.password
    private val base = config.topic
    private val stateTopic = "$base/state"
    private val commandTopic = "$base/command"
    private val availabilityTopic = "$base/availability"
    private val discoveryTopic = "homeassistant/media_player/${base.replace('/', '_')}/config"
    private val nodeId = base.replace('/', '_')

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var client: MqttAsyncClient? = null

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            scope.launch { publishState() }
        }
    }

    fun start() {
        controller.addListener(playerListener)
        scope.launch {
            try {
                val mqtt = MqttAsyncClient(
                    broker,
                    "${nodeId}_" + android.os.Build.MODEL.replace(' ', '_'),
                    MemoryPersistence(),
                )
                mqtt.setCallback(object : MqttCallbackExtended {
                    override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                        if (!reconnect) return
                        // Restore discovery, availability and the command subscription after a blip.
                        scope.launch {
                            runCatching {
                                mqtt.publish(discoveryTopic, retained(discoveryPayload()))
                                mqtt.publish(availabilityTopic, retained("online"))
                                mqtt.subscribe(commandTopic, 1)
                                android.util.Log.i(TAG, "Reconnected to $broker")
                            }
                        }
                    }

                    override fun connectionLost(cause: Throwable?) = Unit

                    override fun messageArrived(topic: String?, message: MqttMessage?) {
                        val payload = message?.payload?.toString(Charsets.UTF_8) ?: return
                        onCommand(payload)
                    }

                    override fun deliveryComplete(token: IMqttDeliveryToken?) = Unit
                })
                mqtt.connect(
                    MqttConnectOptions().apply {
                        isCleanSession = false
                        isAutomaticReconnect = true
                        userName = username
                        this.password = this@HaMqttBridge.password.toCharArray()
                    },
                ).waitForCompletion(10_000)
                client = mqtt
                publishRetained(discoveryTopic, discoveryPayload())
                publishRetained(availabilityTopic, "online")
                mqtt.subscribe(commandTopic, 1)
                android.util.Log.i(TAG, "Connected to $broker, HA entity $nodeId")

                while (scope.isActive) {
                    publishState()
                    delay(1_000)
                }
            } catch (t: Throwable) {
                android.util.Log.w(TAG, "HA bridge stopped", t)
            }
        }
    }

    fun stop() {
        controller.removeListener(playerListener)
        scope.cancel()
        runCatching {
            client?.let {
                it.publish(availabilityTopic, retained("offline"))
                it.disconnectForcibly()
                it.close()
            }
        }
        client = null
    }

    /** A command from HA: `{"action": "play" | "pause" | "play_pause" | "next" | "previous"}`. */
    private fun onCommand(payload: String) {
        val action = runCatching { JSONObject(payload).optString("action") }.getOrDefault("")
        scope.launch(Dispatchers.Main) {
            when (action) {
                "play" -> controller.play()
                "pause" -> controller.pause()
                "play_pause" -> if (controller.isPlaying) controller.pause() else controller.play()
                "next" -> controller.seekToNextMediaItem()
                "previous" -> controller.seekToPreviousMediaItem()
            }
        }
    }

    private suspend fun publishState() {
        val mqtt = client ?: return
        val json = withContext(Dispatchers.Main) {
            val playing = controller.isPlaying
            val state = when {
                controller.playbackState == Player.STATE_BUFFERING -> "buffering"
                playing -> "playing"
                controller.playbackState == Player.STATE_READY -> "paused"
                else -> "idle"
            }
            val metadata = controller.mediaMetadata
            JSONObject()
                .put("state", state)
                .put("title", metadata.title?.toString() ?: metadata.displayTitle?.toString() ?: "")
                .put("artist", metadata.artist?.toString() ?: metadata.albumArtist?.toString() ?: "")
                .put("album", metadata.albumTitle?.toString() ?: "")
                .put("duration", controller.duration.coerceAtLeast(0L) / 1000.0)
                .put("position", controller.currentPosition.coerceAtLeast(0L) / 1000.0)
        }
        runCatching { mqtt.publish(stateTopic, MqttMessage(json.toString().toByteArray())) }
    }

    private fun publishRetained(topic: String, payload: String) {
        runCatching { client?.publish(topic, retained(payload)) }
    }

    private fun retained(payload: String): MqttMessage =
        MqttMessage(payload.toByteArray()).apply {
            isRetained = true
            qos = 1
        }

    /** The HA MQTT-discovery config for the media_player entity. */
    private fun discoveryPayload(): String = JSONObject()
        .put("name", "SlapaChord TV")
        .put("unique_id", nodeId)
        .put("object_id", nodeId)
        .put("state_topic", stateTopic)
        .put("command_topic", commandTopic)
        .put("availability_topic", availabilityTopic)
        .put("supported_features", JSONArray(listOf("PLAY", "PAUSE", "NEXT_TRACK", "PREVIOUS_TRACK")))
        .put("value_template", "{{ value_json.state }}")
        .put("media_title_template", "{{ value_json.title }}")
        .put("media_artist_template", "{{ value_json.artist }}")
        .put("media_album_name_template", "{{ value_json.album }}")
        .put("media_duration_template", "{{ value_json.duration }}")
        .put("media_position_template", "{{ value_json.position }}")
        .put("payload_play", """{"action":"play"}""")
        .put("payload_pause", """{"action":"pause"}""")
        .put("payload_next_track", """{"action":"next"}""")
        .put("payload_previous_track", """{"action":"previous"}""")
        .put(
            "device",
            JSONObject()
                .put("identifiers", JSONArray(listOf(nodeId)))
                .put("name", "SlapaChord TV")
                .put("manufacturer", "SlapaChord")
                .put("model", "Android TV"),
        )
        .toString()
}

/** Runs the HA bridge while the controller exists; stops with the composition. */
@Composable
fun HaBridgeEffect(controller: MediaController?) {
    val context = LocalContext.current
    DisposableEffect(controller) {
        val config = HaMqttBridge.Config.load(context)
        if (controller == null || config == null) {
            onDispose { }
        } else {
            val bridge = HaMqttBridge(controller, config).also { it.start() }
            onDispose { bridge.stop() }
        }
    }
}
