package com.synervoz.onlineradioapp.domain

import android.content.Context
import com.synervoz.switchboard.sdk.Switchboard
import java.io.File

/**
 * Host broadcast pipeline on the SwitchboardSDK v3 JSON graph API.
 *
 * The microphone and the looping music/sound-effect players are mixed (with the mic ducking
 * the music via [MusicDucking]) and sent to the Agora channel through an `Agora.Sink`
 * (wrapped in a `ResampledSink`). The ducked mix is also rendered locally so the host hears
 * what is being broadcast. The Agora node binds to the shared AgoraEngine that the
 * [CommunicationSystem]'s RoomManager manages.
 */
class HostAudioSystem(private val context: Context) {

    private var engineId: String = ""

    val isPlaying: Boolean
        get() = readBoolean(MUSIC_PLAYER, "isPlaying")

    fun start() {
        val musicPath = copyAssetToCache("EMH-My_Lover.mp3").absolutePath
        val effectsPath = copyAssetToCache("airhorn.mp3").absolutePath

        val result = Switchboard.createEngine(GRAPH_JSON)
        if (result.isError) {
            throw RuntimeException("Failed to create audio engine: ${result.error}")
        }
        engineId = result.value!!

        Switchboard.callAction(MUSIC_PLAYER, "load", mapOf("audioFilePath" to musicPath))
        Switchboard.callAction(EFFECTS_PLAYER, "load", mapOf("audioFilePath" to effectsPath))

        Switchboard.callAction(engineId, "start")
    }

    fun stop() {
        if (engineId.isEmpty()) return
        Switchboard.callAction(engineId, "stop")
        Switchboard.destroyEngine(engineId)
        engineId = ""
    }

    fun playMusic() {
        Switchboard.callAction(MUSIC_PLAYER, "play")
    }

    fun pauseMusic() {
        Switchboard.callAction(MUSIC_PLAYER, "pause")
    }

    fun playSoundEffect() {
        Switchboard.callAction(EFFECTS_PLAYER, "stop")
        Switchboard.callAction(EFFECTS_PLAYER, "play")
    }

    private fun readBoolean(objectId: String, key: String): Boolean {
        val result = Switchboard.getValue(objectId, key)
        return if (result.isError) false else (result.value as? Boolean ?: false)
    }

    private fun copyAssetToCache(assetName: String): File {
        val outFile = File(context.cacheDir, assetName)
        if (!outFile.exists()) {
            context.assets.open(assetName).use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
        }
        return outFile
    }

    companion object {
        private const val MUSIC_PLAYER = "musicPlayer"
        private const val EFFECTS_PLAYER = "effectsPlayer"

        private val GRAPH_JSON = """
            {
              "type": "Realtime",
              "config": {
                "microphoneEnabled": true,
                "graph": {
                  "nodes": [
                    { "id": "musicPlayer", "type": "AudioPlayer", "config": { "isLoopingEnabled": true } },
                    { "id": "effectsPlayer", "type": "AudioPlayer" },
                    { "id": "playerMixer", "type": "Mixer" },
                    { "id": "inputSplitter", "type": "BusSplitter" },
                    { "id": "inputMultiChannelToMono", "type": "MultiChannelToMono" },
                    { "id": "musicDucking", "type": "MusicDucking" },
                    { "id": "duckingSplitter", "type": "BusSplitter" },
                    { "id": "agoraOutputMixer", "type": "Mixer" },
                    { "id": "multiChannelToMono", "type": "MultiChannelToMono" },
                    {
                      "id": "agoraSink",
                      "type": "ResampledSink",
                      "config": { "sampleRate": 48000, "node": { "id": "agoraSinkNode", "type": "Agora.Sink" } }
                    }
                  ],
                  "connections": [
                    { "sourceNode": "effectsPlayer", "destinationNode": "playerMixer" },
                    { "sourceNode": "musicPlayer", "destinationNode": "playerMixer" },
                    { "sourceNode": "playerMixer", "destinationNode": "musicDucking" },
                    { "sourceNode": "inputNode", "destinationNode": "inputSplitter" },
                    { "sourceNode": "inputSplitter", "destinationNode": "inputMultiChannelToMono" },
                    { "sourceNode": "inputMultiChannelToMono", "destinationNode": "musicDucking" },
                    { "sourceNode": "musicDucking", "destinationNode": "duckingSplitter" },
                    { "sourceNode": "inputSplitter", "destinationNode": "agoraOutputMixer" },
                    { "sourceNode": "duckingSplitter", "destinationNode": "agoraOutputMixer" },
                    { "sourceNode": "agoraOutputMixer", "destinationNode": "multiChannelToMono" },
                    { "sourceNode": "multiChannelToMono", "destinationNode": "agoraSink" },
                    { "sourceNode": "duckingSplitter", "destinationNode": "outputNode" }
                  ]
                }
              }
            }
        """.trimIndent()
    }
}
