package org.tasks.notifications

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class AudioManager @Inject constructor(@ApplicationContext context: Context) {
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager

    fun notificationsMuted(): Boolean =
        audioManager.getStreamVolume(android.media.AudioManager.STREAM_NOTIFICATION) == 0
}
