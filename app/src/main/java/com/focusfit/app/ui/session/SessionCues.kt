package com.focusfit.app.ui.session

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Sounds for guided sessions, so they can be followed without looking at the phone:
 * short beeps on the last 3 seconds, a long one when a timer ends, and an optional spoken
 * "Next: …" through the phone's own (offline) text-to-speech.
 */
class SessionCues(private val context: Context) {

    var beeps = true
    var voice = false
        set(value) {
            field = value
            if (value) ensureTts()
        }

    private val tones: ToneGenerator? = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 80) }.getOrNull()
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    fun countdown() {
        if (beeps) tones?.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
    }

    fun timerEnd() {
        if (beeps) tones?.startTone(ToneGenerator.TONE_PROP_BEEP2, 400)
    }

    fun say(text: String) {
        if (!voice) return
        ensureTts()
        if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "focusfit-cue")
    }

    private fun ensureTts() {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            val engine = tts ?: return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                if (engine.isLanguageAvailable(Locale.getDefault()) >= TextToSpeech.LANG_AVAILABLE) engine.language = Locale.getDefault()
                engine.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                ttsReady = true
            }
        }
    }

    fun release() {
        tones?.release()
        tts?.shutdown()
        tts = null
        ttsReady = false
    }
}
