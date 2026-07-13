package com.synervoz.voicecommunicationapp.domain

import com.synervoz.switchboard.sdk.Switchboard

/**
 * Two-way voice audio pipeline built on the SwitchboardSDK v3 JSON graph API.
 *
 * The microphone is captured, downmixed to mono and sent to the Agora channel via an
 * `Agora.Sink` (wrapped in a `ResampledSink` to bridge the sample rates); audio from the
 * channel arrives through an `Agora.Source` (wrapped in a `ResampledSource`), is upmixed to
 * the device channel count and rendered to the speaker. The Agora nodes bind to the shared
 * AgoraEngine that the [CommunicationSystem]'s RoomManager manages, so the room connection
 * (join/leave/publish/subscribe) is handled there while this graph moves the audio.
 */
class AudioSystem {

    private var engineId: String = ""

    fun start() {
        val result = Switchboard.createEngine(GRAPH_JSON)
        if (result.isError) {
            throw RuntimeException("Failed to create audio engine: ${result.error}")
        }
        engineId = result.value!!
        Switchboard.callAction(engineId, "start")
    }

    fun stop() {
        if (engineId.isEmpty()) return
        Switchboard.callAction(engineId, "stop")
        Switchboard.destroyEngine(engineId)
        engineId = ""
    }

    companion object {
        private val GRAPH_JSON = """
            {
              "type": "Realtime",
              "config": {
                "microphoneEnabled": true,
                "graph": {
                  "nodes": [
                    { "id": "multiChannelToMono", "type": "MultiChannelToMono" },
                    {
                      "id": "agoraSink",
                      "type": "ResampledSink",
                      "config": { "sampleRate": 48000, "node": { "id": "agoraSinkNode", "type": "Agora.Sink" } }
                    },
                    {
                      "id": "agoraSource",
                      "type": "ResampledSource",
                      "config": { "sampleRate": 48000, "node": { "id": "agoraSourceNode", "type": "Agora.Source" } }
                    },
                    { "id": "monoToMultiChannel", "type": "MonoToMultiChannel" }
                  ],
                  "connections": [
                    { "sourceNode": "inputNode", "destinationNode": "multiChannelToMono" },
                    { "sourceNode": "multiChannelToMono", "destinationNode": "agoraSink" },
                    { "sourceNode": "agoraSource", "destinationNode": "monoToMultiChannel" },
                    { "sourceNode": "monoToMultiChannel", "destinationNode": "outputNode" }
                  ]
                }
              }
            }
        """.trimIndent()
    }
}
