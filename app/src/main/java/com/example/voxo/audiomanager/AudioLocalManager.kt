package com.example.voxo.audiomanager

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import io.github.jaredmdobson.concentus.OpusApplication
import io.github.jaredmdobson.concentus.OpusDecoder
import io.github.jaredmdobson.concentus.OpusEncoder
import io.github.jaredmdobson.concentus.OpusMode
import io.github.jaredmdobson.concentus.OpusSignal
import io.ktor.client.*
import io.ktor.client.plugins.websocket.*
import io.ktor.http.*
import io.ktor.websocket.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds
/*
class AudioNetworkManager {

    // Configuration Audio identique (16kHz, Mono, 16bits)
    private val sampleRate = 48000
    private val channelConfigRecord = AudioFormat.CHANNEL_IN_MONO
    private val channelConfigPlay = AudioFormat.CHANNEL_OUT_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT

    // Taille stricte pour une trame de 20ms à 16kHz (320 échantillons * 2 octets = 640 octets)
    private val frameSize = 960
    private val inputBufferSize = frameSize * 4
    // INITIALISATION UNIQUE DE OPUS (Pour éviter les distortions de réinitialisation)
    private val encoder = OpusEncoder(sampleRate,
        1,
        OpusApplication.OPUS_APPLICATION_VOIP)
        .apply {
        signalType = OpusSignal.OPUS_SIGNAL_VOICE
            bitrate = 24000  // Augmentez le bitrate (était 16000)
            useVBR = true
            complexity = 10  // Maximum quality
          //  useDTX = true  // Discontinuous Transmission pour les silences

    }
    private val decoder = OpusDecoder(sampleRate, 1)

    // Ktor Client avec Ping fixe et propre
    private val client = HttpClient {
        install(WebSockets) {
            pingInterval = 15000L
        }
    }
    private var webSocketSession: WebSocketSession? = null

    // États pour l'UI
    private val _connectionState = MutableStateFlow("Déconnecté")
    val connectionState: StateFlow<String> = _connectionState

    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var isRecording = false

    // 1. Connexion au serveur Go et écoute du flux audio entrant
    fun connect(scope: CoroutineScope) {
        scope.launch(Dispatchers.IO) {
            try {
                _connectionState.value = "Connexion..."
                // Ajuste bien l'adresse IP de ton PC
                client.webSocket(method = HttpMethod.Get, host = "192.168.82.116", port = 8080, path = "/ws") {
                    webSocketSession = this
                    _connectionState.value = "Connecté au serveur Go"

                    // Initialisation du Décodeur Opus
            //        val decoder = OpusDecoder(sampleRate, 1)

                    // Initialisation du haut-parleur en mode STREAM
                    audioTrack = AudioTrack(
                        AudioManager.STREAM_MUSIC,
                        sampleRate,
                        channelConfigPlay,
                        audioFormat,
                        inputBufferSize * 4,
                        AudioTrack.MODE_STREAM
                    )
                    audioTrack?.play()

                    val pcmBuffer = ShortArray(frameSize)

                    // Boucle d'écoute : dès que Go envoie de l'audio compressé, on le décompresse et on le joue
                    for (frame in incoming) {
                        if (frame is Frame.Binary) {
                            val compressedData = frame.readBytes()
                            // Sécurité 1 : Si le paquet est vide (signal de coupure/changement de main), on l'ignore
                            if (compressedData.isEmpty()) continue
                            // Décompression Opus -> PCM
                            try {
                                // Décompression sécurisée
                            val decodedSamples = decoder.decode(
                                compressedData, 0, compressedData.size,
                                pcmBuffer, 0, frameSize, false
                            )

                            if (decodedSamples > 0) {
                                audioTrack?.write(pcmBuffer, 0, decodedSamples)
                            }
                        }catch (e: Exception){
                                // Au lieu de cracher, l'application ignore simplement la trame corrompue de transition
                                println("Opus Decoder Error (Changement de main) : ${e.message}")

                                // On force gentiment le décodeur à se réinitialiser pour le prochain paquet valide
                                try { decoder.resetState()} catch (ex: Exception) {}
                        }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _connectionState.value = "Erreur de connexion"
            } finally {
                _connectionState.value = "Déconnecté"
                webSocketSession = null
                releaseAudioSink()
            }
        }
    }

    // 2. Commencer à capturer le micro, filtrer, compresser avec Opus et l'envoyer au serveur Go
    @SuppressLint("MissingPermission")
    fun startTalking(scope: CoroutineScope) {


        if (webSocketSession == null) return

        val minBufSize = AudioRecord.getMinBufferSize(
            sampleRate,
            channelConfigRecord, audioFormat)
        val recordBufferSize = if (minBufSize > inputBufferSize) minBufSize else inputBufferSize

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION, // Filtrage voix natif
            sampleRate,
            channelConfigRecord,
            audioFormat,
            recordBufferSize
        )

        // Activation des filtres matériels anti-bruit d'Android
        if (NoiseSuppressor.isAvailable()) {
            try {
                val noiseSuppressor = NoiseSuppressor.create(audioRecord!!.audioSessionId)
                noiseSuppressor?.enabled = true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        if (AcousticEchoCanceler.isAvailable()) {
            try {
                val echoCanceler = AcousticEchoCanceler.create(audioRecord!!.audioSessionId)
                echoCanceler?.enabled = true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        isRecording = true
        audioRecord?.startRecording()

        scope.launch(Dispatchers.IO) {
            // Configuration propre de l'encodeur Opus (Jared Dobson)
//            val encoder = OpusEncoder(sampleRate, 1, OpusApplication.OPUS_APPLICATION_VOIP)
//            encoder.signalType = OpusSignal.OPUS_SIGNAL_VOICE
//            encoder.bitrate = 24000
//            encoder.useVBR = true // Coupe le bruit de fond en cas de silence !

            val pcmBuffer = ShortArray(frameSize)
            val compressedBuffer = ByteArray(1024)

            while (isRecording) {
                // Lecture par tranches strictes de 20ms (320 shorts)
                val read = audioRecord?.read(pcmBuffer, 0, frameSize) ?: 0
                if (read == frameSize) {

                    // Compression PCM -> Opus
                    val compressedLength = encoder.encode(
                        pcmBuffer, 0, frameSize,
                        compressedBuffer, 0, compressedBuffer.size
                    )

                    if (compressedLength > 0) {
                        val packet = compressedBuffer.copyOf(compressedLength)
                        // Envoi du paquet léger sur le WebSocket
                        webSocketSession?.send(Frame.Binary(true, packet))
                    }
                }
            }
        }
    }

    // 3. Arrêter l'enregistrement
    fun stopTalking() {
        isRecording = false
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        audioRecord = null
    }

    private fun releaseAudioSink() {
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        audioTrack = null
    }
}

 */
class AudioNetworkManager {
    private val sampleRate = 48000
    private val channelConfigRecord = AudioFormat.CHANNEL_IN_MONO
    private val channelConfigPlay = AudioFormat.CHANNEL_OUT_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    private val frameSize = 960

    // ✅ Fix #1 : encoder et decoder en singleton de classe — jamais recréés
    private val encoder = OpusEncoder(sampleRate, 1, OpusApplication.OPUS_APPLICATION_VOIP).apply {
        signalType = OpusSignal.OPUS_SIGNAL_VOICE
        bitrate = 24000
        useVBR = true
        complexity = 10
    }
    private val decoder = OpusDecoder(sampleRate, 1)

    // ✅ Fix #3 + #4 : AudioTrack initialisé une seule fois avec buffer généreux (500ms)
    private val playbackBufferSize = sampleRate * 2 * 2  // 2s de PCM 16bit mono = 192000 bytes
    private val audioTrack: AudioTrack by lazy {
        AudioTrack(
            AudioManager.STREAM_VOICE_CALL,  // ✅ VOICE_CALL au lieu de STREAM_MUSIC (meilleure AEC)
            sampleRate,
            channelConfigPlay,
            audioFormat,
            playbackBufferSize,
            AudioTrack.MODE_STREAM
        ).also { it.play() }
    }

    private val client = HttpClient { install(WebSockets) { pingInterval = 15000L } }
    private var webSocketSession: WebSocketSession? = null

    private val _connectionState = MutableStateFlow("Déconnecté")
    val connectionState: StateFlow<String> = _connectionState

    private var audioRecord: AudioRecord? = null
    private var isRecording = false

    // ✅ Fix #2 : accumulateur pour lectures partielles
    private val accumulator = ShortArray(frameSize)
    private var accumulatorPos = 0

    fun connect(scope: CoroutineScope) {
        scope.launch(Dispatchers.IO) {
            try {
                _connectionState.value = "Connexion..."
                client.webSocket(method = HttpMethod.Get, host = "192.168.82.119", port = 8080, path = "/ws") {
                    webSocketSession = this
                    _connectionState.value = "Connecté"

                    val pcmBuffer = ShortArray(frameSize)

                    for (frame in incoming) {
                        if (frame is Frame.Binary) {
                            val data = frame.readBytes()
                            if (data.isEmpty()) continue
                            try {
                                val decoded = decoder.decode(data, 0, data.size, pcmBuffer, 0, frameSize, false)
                                if (decoded > 0) {
                                    audioTrack.write(pcmBuffer, 0, decoded)
                                }
                            } catch (e: Exception) {
                                println("Decode error: ${e.message}")
                                try { decoder.resetState() } catch (_: Exception) {}
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                _connectionState.value = "Erreur: ${e.message}"
            } finally {
                _connectionState.value = "Déconnecté"
                webSocketSession = null
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startTalking(scope: CoroutineScope) {
        if (webSocketSession == null) return

        accumulatorPos = 0  // ✅ Reset accumulateur proprement

        val minBufSize = AudioRecord.getMinBufferSize(sampleRate, channelConfigRecord, audioFormat)
        val recordBufferSize = maxOf(minBufSize, frameSize * 8)  // ✅ buffer micro aussi généreux

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            sampleRate, channelConfigRecord, audioFormat, recordBufferSize
        ).apply {
            if (NoiseSuppressor.isAvailable()) {
                NoiseSuppressor.create(audioSessionId)?.enabled = true
            }
            if (AcousticEchoCanceler.isAvailable()) {
                AcousticEchoCanceler.create(audioSessionId)?.enabled = true
            }
        }

        isRecording = true
        audioRecord?.startRecording()

        scope.launch(Dispatchers.IO) {
            val readBuffer = ShortArray(frameSize)
            val compressedBuffer = ByteArray(1500)  // ✅ plus grand pour éviter overflow à 24kbps

            while (isRecording) {
                // ✅ Fix #2 : lecture dans l'accumulateur, envoi seulement quand on a exactement frameSize
                val available = frameSize - accumulatorPos
                val read = audioRecord?.read(readBuffer, 0, available) ?: 0

                if (read > 0) {
                    System.arraycopy(readBuffer, 0, accumulator, accumulatorPos, read)
                    accumulatorPos += read

                    if (accumulatorPos == frameSize) {
                        accumulatorPos = 0
                        val len = encoder.encode(accumulator, 0, frameSize, compressedBuffer, 0, compressedBuffer.size)
                        if (len > 0) {
                            webSocketSession?.send(Frame.Binary(true, compressedBuffer.copyOf(len)))
                        }
                    }
                }
            }
        }
    }

    fun stopTalking() {
        isRecording = false
        audioRecord?.runCatching { stop(); release() }
        audioRecord = null
        accumulatorPos = 0
    }

    fun release() {
        stopTalking()
        audioTrack.runCatching { stop(); release() }
        client.close()
    }
}