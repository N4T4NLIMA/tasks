package com.todoroo.astrid.voice

import android.content.Context
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

class VoiceOutputAssistant @Inject constructor(
    @ApplicationContext private val context: Context,
) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var lastTextToSpeak: String? = null

    var isTTSInitialized = false
        private set

    fun initTTS() {
        if (tts == null) {
            tts = TextToSpeech(context, this)
            Timber.d("Initialized %s", tts)
        }
    }

    @Suppress("DEPRECATION")
    fun speak(textToSpeak: String) {
        val engine = tts
        if (engine != null && isTTSInitialized) {
            val id = UUID.randomUUID().toString()
            Timber.d("%s: %s (%s)", engine, textToSpeak, id)
            engine.setOnUtteranceCompletedListener { utteranceId ->
                Timber.d("%s: onUtteranceCompleted", utteranceId)
                if (utteranceId == id) {
                    shutdown()
                }
            }
            val params = hashMapOf(
                TextToSpeech.Engine.KEY_PARAM_STREAM to AudioManager.STREAM_NOTIFICATION.toString(),
                TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID to id,
            )
            engine.speak(textToSpeak, TextToSpeech.QUEUE_ADD, params)
        } else {
            lastTextToSpeak = textToSpeak
            initTTS()
        }
    }

    @Suppress("DEPRECATION")
    override fun onInit(status: Int) {
        val engine = tts
        if (status != TextToSpeech.SUCCESS || engine == null) {
            Timber.e("Could not initialize TextToSpeech.")
            return
        }
        when (engine.setLanguage(Locale.getDefault())) {
            TextToSpeech.LANG_MISSING_DATA -> Timber.e("Language data missing")
            TextToSpeech.LANG_NOT_SUPPORTED -> Timber.e("Language not supported")
            else -> {
                engine.speak("", TextToSpeech.QUEUE_FLUSH, null)
                isTTSInitialized = true
                // if this request came from speak, speak it now
                lastTextToSpeak?.let {
                    speak(it)
                    lastTextToSpeak = null
                }
            }
        }
    }

    fun shutdown() {
        if (tts != null && isTTSInitialized) {
            try {
                tts?.shutdown()
                Timber.d("Shutdown %s", tts)
                tts = null
                isTTSInitialized = false
            } catch (e: VerifyError) {
                Timber.e(e)
            }
        }
    }
}
