package dev.anilbeesetti.nextplayer.feature.player.service

import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TunneledAudioFallbackTest {
    @Test
    fun downmixesOnlyMultichannelAudioTrackInitializationFailureDuringTunneling() {
        assertTrue(
            TunneledAudioFallback.shouldDownmix(
                PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                tunnelingEnabled = true,
                format = audioFormat(channelCount = 6),
            ),
        )
    }

    @Test
    fun doesNotDownmixStereoOrNonAudioFormats() {
        assertFalse(
            TunneledAudioFallback.shouldDownmix(
                PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                tunnelingEnabled = true,
                format = audioFormat(channelCount = 2),
            ),
        )
        assertFalse(
            TunneledAudioFallback.shouldDownmix(
                PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                tunnelingEnabled = true,
                Format.Builder()
                    .setSampleMimeType(MimeTypes.VIDEO_H264)
                    .setChannelCount(6)
                    .build(),
            ),
        )
    }

    @Test
    fun doesNotDownmixOutsideTunnelingOrForOtherFailures() {
        assertFalse(
            TunneledAudioFallback.shouldDownmix(
                PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                tunnelingEnabled = false,
                format = audioFormat(channelCount = 6),
            ),
        )
        assertFalse(
            TunneledAudioFallback.shouldDownmix(
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                tunnelingEnabled = true,
                format = audioFormat(channelCount = 6),
            ),
        )
        assertFalse(
            TunneledAudioFallback.shouldDownmix(
                PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                tunnelingEnabled = true,
                format = null,
            ),
        )
    }

    private fun audioFormat(channelCount: Int) = Format.Builder()
        .setSampleMimeType(MimeTypes.AUDIO_RAW)
        .setChannelCount(channelCount)
        .setSampleRate(48_000)
        .build()
}
