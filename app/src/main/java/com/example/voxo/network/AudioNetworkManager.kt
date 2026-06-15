package com.example.voxo.network

import android.content.Context
import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.http.HttpMethod
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription

class AudioNetworkManager(private val context: Context) {
    private val _connectionState = MutableStateFlow("Déconnecté")
    val connectionState: StateFlow<String> = _connectionState

    private var peerConnectionFactory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null

    // Garder une référence sur la source audio pour pouvoir la libérer proprement
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null

    private val client = HttpClient { install(WebSockets) { pingInterval = 15000L } }
    private var signalingSession: WebSocketSession? = null
    private val managerScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    init {
        val initializationOptions = PeerConnectionFactory.InitializationOptions.builder(context)
            .createInitializationOptions()
        PeerConnectionFactory.initialize(initializationOptions)

        val options = PeerConnectionFactory.Options()
        peerConnectionFactory = PeerConnectionFactory.builder()
            .setOptions(options)
            .createPeerConnectionFactory()
    }

    fun connect(myPhone: String,targetPhone: String) {
        managerScope.launch {
            try {
                _connectionState.value = "Connexion au signalement..."
                client.webSocket(
                    method = HttpMethod.Get,
                    host = "192.168.81.162",
                    port = 8080,
                    path = "/ws/talkie?sender=$myPhone&receiver=$targetPhone"
                ) {
                    signalingSession = this
                    _connectionState.value = "Connecté (Prêt à appeler)"

                    initializePeerConnection()

                    for (frame in incoming) {
                        if (frame is Frame.Text) {
                            val messageJson = JSONObject(frame.readText())
                            handleSignalingMessage(messageJson)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _connectionState.value = "Erreur réseau"
            } finally {
                disconnect()
            }
        }
    }

    fun startTalking() {
        if (_connectionState.value == "EN DIRECT") return

        try {
            localAudioTrack?.let { track ->
                try {
                    track.setEnabled(true)
                    Log.d("WebRTC", "Micro activé (Transmission en cours)")
                } catch (e: IllegalStateException) {
                    Log.e("WebRTC", "Impossible d'activer le micro : la piste a été libérée", e)
                    return
                }
            } ?: Log.e("WebRTC", "Impossible de parler : localAudioTrack n'est pas initialisé")

            _connectionState.value = "EN DIRECT"

            if (peerConnection?.remoteDescription == null) {
                peerConnection?.createOffer(object : SdpObserver {
                    override fun onCreateSuccess(description: SessionDescription?) {
                        peerConnection?.setLocalDescription(this, description)
                        val json = JSONObject().apply {
                            put("type", "offer")
                            put("sdp", description?.description)
                        }
                        sendSignalingMessage(json.toString())
                    }

                    override fun onCreateFailure(p0: String?) {
                        _connectionState.value = "Erreur Offre"
                    }

                    override fun onSetSuccess() {}
                    override fun onSetFailure(p0: String?) {}
                }, MediaConstraints())
            }
        } catch (e: Exception) {
            Log.e("WebRTC", "Erreur générale dans startTalking", e)
            _connectionState.value = "Connecté (Prêt à appeler)"
        }
    }

    fun stopTalking() {
        try {
            localAudioTrack?.let { track ->
                try {
                    track.setEnabled(false)
                    Log.d("WebRTC", "Micro désactivé (Mode écoute)")
                } catch (e: IllegalStateException) {
                    Log.w("WebRTC", "La piste audio locale était déjà libérée lors du stop", e)
                }
            }
        } catch (e: Exception) {
            Log.e("WebRTC", "Erreur stopTalking", e)
        } finally {
            _connectionState.value = "Connecté (Prêt à appeler)"
        }
    }

    private fun initializePeerConnection() {
        val audioManager =
            context.getSystemService(Context.AUDIO_SERVICE)
                    as android.media.AudioManager

        audioManager.mode =
            android.media.AudioManager.MODE_IN_COMMUNICATION

        audioManager.isSpeakerphoneOn = true

        audioManager.isMicrophoneMute = false
        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer()
        )

        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
        }

        peerConnection = peerConnectionFactory?.createPeerConnection(
            rtcConfig,
            object : PeerConnection.Observer {
                override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                    Log.d("WebRTC", "Nouvel état ICE : $newState")
                    if (newState == PeerConnection.IceConnectionState.DISCONNECTED ||
                        newState == PeerConnection.IceConnectionState.FAILED
                    ) {
                        managerScope.launch(Dispatchers.Main) {
                            _connectionState.value = "Connexion perdue (Reconnexion...)"
                        }
                    }
                }

                override fun onIceCandidate(candidate: IceCandidate?) {
                    if (candidate != null) {
                        val json = JSONObject().apply {
                            put("type", "candidate")
                            put("sdpMid", candidate.sdpMid)
                            put("sdpMLineIndex", candidate.sdpMLineIndex)
                            put("candidate", candidate.sdp)
                        }
                        sendSignalingMessage(json.toString())
                    }
                }

                override fun onTrack(transceiver: RtpTransceiver?) {

                    val track = transceiver?.receiver?.track()

                    if (track is AudioTrack) {

                        track.setEnabled(true)

                        Log.d("WebRTC", "Flux audio distant reçu")

                        val audioManager =
                            context.getSystemService(Context.AUDIO_SERVICE)
                                    as android.media.AudioManager

                        audioManager.mode =
                            android.media.AudioManager.MODE_IN_COMMUNICATION

                        audioManager.isSpeakerphoneOn = true
                    }
                }

                override fun onSignalingChange(p0: PeerConnection.SignalingState?) {}
                override fun onIceConnectionReceivingChange(p0: Boolean) {}
                override fun onIceGatheringChange(p0: PeerConnection.IceGatheringState?) {}
                override fun onIceCandidatesRemoved(p0: Array<out IceCandidate>?) {}
                override fun onAddStream(p0: MediaStream?) {}
                override fun onRemoveStream(p0: MediaStream?) {}
                override fun onDataChannel(p0: DataChannel?) {}
                override fun onRenegotiationNeeded() {}
                override fun onAddTrack(p0: RtpReceiver?, p1: Array<out MediaStream>?) {}
            }
        )

        // CONFIGURATION DU MICROPHONE (Annulation d'écho, réduction de bruit)
        val audioConstraints = MediaConstraints().apply {
            mandatory.add(
                MediaConstraints.KeyValuePair(
                    "googEchoCancellation",
                    "true"
                )
            )

            mandatory.add(
                MediaConstraints.KeyValuePair(
                    "googNoiseSuppression",
                    "true"
                )
            )

            mandatory.add(
                MediaConstraints.KeyValuePair(
                    "googAutoGainControl",
                    "true"
                )
            )

            mandatory.add(
                MediaConstraints.KeyValuePair(
                    "googHighpassFilter",
                    "true"
                )
            )
        }

        // INITIALISATION DE LA PISTE AUDIO (C'était manquant !)
        audioSource = peerConnectionFactory?.createAudioSource(audioConstraints)
        localAudioTrack = peerConnectionFactory?.createAudioTrack("local_audio_track", audioSource)

        // Le micro démarre muet par défaut (sécurité Talkie-Walkie)
        localAudioTrack?.setEnabled(false)

        // Attacher la piste audio à la PeerConnection
        localAudioTrack?.let {
            peerConnection?.addTrack(it, listOf("local_stream"))
            Log.d("WebRTC", "Piste audio locale créée et ajoutée avec succès.")
        }
    }

    private fun handleSignalingMessage(json: JSONObject) {
        try {
            when (json.getString("type")) {
                "offer" -> {
                    val sdp =
                        SessionDescription(SessionDescription.Type.OFFER, json.getString("sdp"))
                    peerConnection?.setRemoteDescription(object : SdpObserver {
                        override fun onCreateSuccess(description: SessionDescription?) {}
                        override fun onSetSuccess() {
                            peerConnection?.createAnswer(object : SdpObserver {
                                override fun onCreateSuccess(description: SessionDescription?) {
                                    peerConnection?.setLocalDescription(this, description)
                                    val answerJson = JSONObject().apply {
                                        put("type", "answer")
                                        put("sdp", description?.description)
                                    }
                                    sendSignalingMessage(answerJson.toString())
                                }

                                override fun onSetSuccess() {}
                                override fun onCreateFailure(p0: String?) {}
                                override fun onSetFailure(p0: String?) {}
                            }, MediaConstraints())
                        }

                        override fun onCreateFailure(p0: String?) {}
                        override fun onSetFailure(p0: String?) {}
                    }, sdp)
                }

                "answer" -> {
                    val sdp =
                        SessionDescription(SessionDescription.Type.ANSWER, json.getString("sdp"))
                    peerConnection?.setRemoteDescription(object : SdpObserver {
                        override fun onCreateSuccess(p0: SessionDescription?) {}
                        override fun onSetSuccess() {}
                        override fun onCreateFailure(p0: String?) {}
                        override fun onSetFailure(p0: String?) {}
                    }, sdp)
                }

                "candidate" -> {
                    val candidate = IceCandidate(
                        json.getString("sdpMid"),
                        json.getInt("sdpMLineIndex"),
                        json.getString("candidate")
                    )
                    peerConnection?.addIceCandidate(candidate)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun sendSignalingMessage(message: String) {
        managerScope.launch {
            if (signalingSession != null) {
                try {
                    signalingSession?.send(Frame.Text(message))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    fun disconnect() {
        signalingSession = null
        _connectionState.value = "Déconnexion..."

        try {
            localAudioTrack?.setEnabled(false)
            localAudioTrack?.dispose()
        } catch (e: Exception) {
            Log.e("WebRTC", "Erreur libération AudioTrack", e)
        }

        try {
            audioSource?.dispose()
        } catch (e: Exception) {
            Log.e("WebRTC", "Erreur libération AudioSource", e)
        }

        try {
            peerConnection?.close()
            peerConnection?.dispose()
        } catch (e: Exception) {
            Log.e("WebRTC", "Erreur fermeture PeerConnection", e)
        }

        localAudioTrack = null
        audioSource = null
        peerConnection = null

        _connectionState.value = "Déconnecté"
    }
}