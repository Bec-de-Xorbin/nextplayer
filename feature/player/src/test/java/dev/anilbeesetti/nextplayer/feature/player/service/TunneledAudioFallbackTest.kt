package dev.anilbeesetti.nextplayer.feature.player.service

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(UnstableApi::class)
class TunneledAudioFallbackTest {
    @Test
    fun stereoDownmixProcessorIsPassThroughUntilFallbackIsEnabled() {
        val fallback = TunneledAudioFallback()
        val sixChannelPcm = AudioProcessor.AudioFormat(
            48_000,
            6,
            C.ENCODING_PCM_16BIT,
        )

        assertEquals(6, fallback.audioProcessor.configure(sixChannelPcm).channelCount)

        fallback.setStereoDownmix(enabled = true)

        assertEquals(2, fallback.audioProcessor.configure(sixChannelPcm).channelCount)
        assertEquals(
            2,
            fallback.audioProcessor.configure(
                AudioProcessor.AudioFormat(
                    48_000,
                    8,
                    C.ENCODING_PCM_16BIT,
                ),
            ).channelCount,
        )
    }

    @Test
    fun downmixesOnlyMultichannelAudioTrackInitializationFailureDuringTunneling() {
        assertTrue(
            TunneledAudioFallback.shouldDownmix(
                PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                tunnelingEnabled = true,
                format = audioFormat(channelCount = 6),
            ),
        )
        assertTrue(
            TunneledAudioFallback.shouldDownmix(
                PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                tunnelingEnabled = true,
                format = Format.Builder()
                    .setSampleMimeType(MimeTypes.AUDIO_AC3)
                    .setChannelCount(6)
                    .build(),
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
                format = Format.Builder()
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
