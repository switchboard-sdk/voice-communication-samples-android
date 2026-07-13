package com.synervoz.duckingandsoundeffectsapp.domain

import android.content.Context
import com.synervoz.switchboard.sdk.Switchboard
import java.io.File

/**
 * Ducking + sound-effects audio pipeline built on the SwitchboardSDK v3 JSON graph API.
 *
 * The microphone and a looping music player are mixed and sent to the Agora channel; incoming
 * channel audio ducks the music (via [MusicDucking]) so remote speakers stay intelligible, and a
 * one-shot sound-effect player (airhorn) is layered into both the local monitor and the channel.
 * The Agora nodes bind to the shared AgoraEngine that the [CommunicationSystem]'s RoomManager
 * manages, so the room connection is handled there while this graph moves the audio.
 */
class AudioSystem(private val context: Context) {

    private var engineId: String = ""

    fun start() {
        val result = Switchboard.createEngine(GRAPH_JSON)
        if (result.isError) {
            throw RuntimeException("Failed to create audio engine: ${result.error}")
        }
        engineId = result.value!!

        Switchboard.callAction(
            MUSIC_PLAYER,
            "load",
            mapOf("audioFilePath" to copyAssetToCache("EMH-My_Lover.mp3").absolutePath),
        )
        Switchboard.callAction(
            EFFECTS_PLAYER,
            "load",
            mapOf("audioFilePath" to copyAssetToCache("airhorn.mp3").absolutePath),
        )

        Switchboard.callAction(engineId, "start")
    }

    fun stop() {
        if (engineId.isEmpty()) return
        Switchboard.callAction(engineId, "stop")
        Switchboard.destroyEngine(engineId)
        engineId = ""
    }

    val isPlaying: Boolean
        get() {
            val result = Switchboard.getValue(MUSIC_PLAYER, "isPlaying")
            return if (result.isError) false else (result.value as? Boolean ?: false)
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
                    { "id": "effectsSplitter", "type": "BusSplitter" },
                    { "id": "playerMixer", "type": "Mixer" },
                    { "id": "inputSplitter", "type": "BusSplitter" },
                    { "id": "inputMultiChannelToMono", "type": "MultiChannelToMono" },
                    { "id": "monoToMultiChannel", "type": "MonoToMultiChannel" },
                    { "id": "musicDucking", "type": "MusicDucking" },
                    { "id": "agoraOutputMixer", "type": "Mixer" },
                    { "id": "multiChannelToMono", "type": "MultiChannelToMono" },
                    { "id": "agoraSourceSplitter", "type": "BusSplitter" },
                    { "id": "speakerMixer", "type": "Mixer" },
                    { "id": "duckingSignalMixer", "type": "Mixer" },
                    {
                      "id": "agoraSink",
                      "type": "ResampledSink",
                      "config": { "sampleRate": 48000, "node": { "id": "agoraSinkNode", "type": "Agora.Sink" } }
                    },
                    {
                      "id": "agoraSource",
                      "type": "ResampledSource",
                      "config": { "sampleRate": 48000, "node": { "id": "agoraSourceNode", "type": "Agora.Source" } }
                    }
                  ],
                  "connections": [
                    { "sourceNode": "effectsPlayer", "destinationNode": "effectsSplitter" },
                    { "sourceNode": "effectsSplitter", "destinationNode": "playerMixer" },
                    { "sourceNode": "musicPlayer", "destinationNode": "playerMixer" },
                    { "sourceNode": "playerMixer", "destinationNode": "musicDucking" },
                    { "sourceNode": "duckingSignalMixer", "destinationNode": "musicDucking" },
                    { "sourceNode": "inputNode", "destinationNode": "inputSplitter" },
                    { "sourceNode": "inputSplitter", "destinationNode": "inputMultiChannelToMono" },
                    { "sourceNode": "inputMultiChannelToMono", "destinationNode": "duckingSignalMixer" },
                    { "sourceNode": "inputSplitter", "destinationNode": "agoraOutputMixer" },
                    { "sourceNode": "effectsSplitter", "destinationNode": "agoraOutputMixer" },
                    { "sourceNode": "agoraOutputMixer", "destinationNode": "multiChannelToMono" },
                    { "sourceNode": "multiChannelToMono", "destinationNode": "agoraSink" },
                    { "sourceNode": "agoraSource", "destinationNode": "agoraSourceSplitter" },
                    { "sourceNode": "agoraSourceSplitter", "destinationNode": "duckingSignalMixer" },
                    { "sourceNode": "agoraSourceSplitter", "destinationNode": "monoToMultiChannel" },
                    { "sourceNode": "monoToMultiChannel", "destinationNode": "speakerMixer" },
                    { "sourceNode": "musicDucking", "destinationNode": "speakerMixer" },
                    { "sourceNode": "speakerMixer", "destinationNode": "outputNode" }
                  ]
                }
              }
            }
        """.trimIndent()
    }
}
