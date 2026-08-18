package com.example.audio

import android.content.Context
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class AudioPlayerState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isReady: Boolean = false,
    val title: String = "Audio Overview",
    val scriptText: String = "",
    val currentSentenceIndex: Int = 0,
    val totalSentences: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null
)

class AudioOverviewManager(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isTtsInitialized = false
    private var sentences: List<String> = emptyList()
    private var currentIndex = 0

    private val _playerState = MutableStateFlow(AudioPlayerState())
    val playerState: StateFlow<AudioPlayerState> = _playerState.asStateFlow()

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.e("AudioOverviewManager", "TTS initialization failed", e)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.getDefault())
            }
            tts?.setSpeechRate(1.0f)
            tts?.setPitch(1.0f)

            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _playerState.value = _playerState.value.copy(isPlaying = true, isPaused = false)
                }

                override fun onDone(utteranceId: String?) {
                    val next = currentIndex + 1
                    if (next < sentences.size) {
                        currentIndex = next
                        _playerState.value = _playerState.value.copy(currentSentenceIndex = next)
                        speakSentence(next)
                    } else {
                        // Finished
                        _playerState.value = _playerState.value.copy(
                            isPlaying = false,
                            isPaused = false,
                            currentSentenceIndex = sentences.size
                        )
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _playerState.value = _playerState.value.copy(isPlaying = false, errorMessage = "Playback error")
                }
            })

            isTtsInitialized = true
            _playerState.value = _playerState.value.copy(isReady = true)
        } else {
            _playerState.value = _playerState.value.copy(errorMessage = "Text-to-Speech not available on device")
        }
    }

    fun prepareScript(title: String, script: String) {
        stop()
        val splitSentences = script.split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        sentences = splitSentences
        currentIndex = 0
        _playerState.value = AudioPlayerState(
            isReady = isTtsInitialized,
            title = title,
            scriptText = script,
            currentSentenceIndex = 0,
            totalSentences = splitSentences.size,
            playbackSpeed = _playerState.value.playbackSpeed
        )
    }

    fun play() {
        if (!isTtsInitialized || sentences.isEmpty()) return
        if (currentIndex >= sentences.size) {
            currentIndex = 0
        }
        speakSentence(currentIndex)
    }

    private fun speakSentence(index: Int) {
        if (index in sentences.indices) {
            val text = sentences[index]
            val utteranceId = "utterance_$index"
            val params = android.os.Bundle()
            params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }
    }

    fun pause() {
        tts?.stop()
        _playerState.value = _playerState.value.copy(isPlaying = false, isPaused = true)
    }

    fun stop() {
        tts?.stop()
        currentIndex = 0
        _playerState.value = _playerState.value.copy(
            isPlaying = false,
            isPaused = false,
            currentSentenceIndex = 0
        )
    }

    fun seekToSentence(index: Int) {
        if (index in sentences.indices) {
            currentIndex = index
            _playerState.value = _playerState.value.copy(currentSentenceIndex = index)
            if (_playerState.value.isPlaying) {
                speakSentence(index)
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        tts?.setSpeechRate(speed)
        _playerState.value = _playerState.value.copy(playbackSpeed = speed)
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
            tts = null
        } catch (e: Exception) {
            Log.e("AudioOverviewManager", "Error releasing TTS", e)
        }
    }
}
