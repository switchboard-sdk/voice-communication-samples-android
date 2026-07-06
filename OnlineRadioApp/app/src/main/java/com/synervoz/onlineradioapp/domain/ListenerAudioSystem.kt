package com.synervoz.onlineradioapp.domain

import com.synervoz.switchboard.sdk.Switchboard

/**
 * Listener playback pipeline on the SwitchboardSDK v3 JSON graph API.
 *
 * Audio from the Agora channel arrives through an `Agora.Source` (wrapped in a
 * `ResampledSource`), is upmixed to the device channel count and rendered to the speaker.
 * The Agora node binds to the shared AgoraEngine that the [CommunicationSystem]'s
 * RoomManager manages.
 */
class ListenerAudioSystem {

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
                    {
                      "id": "agoraSource",
                      "type": "ResampledSource",
                      "config": { "sampleRate": 48000, "node": { "id": "agoraSourceNode", "type": "Agora.Source" } }
                    },
                    { "id": "monoToMultiChannel", "type": "MonoToMultiChannel" }
                  ],
                  "connections": [
                    { "sourceNode": "agoraSource", "destinationNode": "monoToMultiChannel" },
                    { "sourceNode": "monoToMultiChannel", "destinationNode": "outputNode" }
                  ]
                }
              }
            }
        """.trimIndent()
    }
}
