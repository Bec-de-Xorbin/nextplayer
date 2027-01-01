package dev.anilbeesetti.nextplayer.feature.player.service

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioSink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
class StereoDownmixAudioProcessorTest {
    @Test
    fun enabledDownmixMixesSixChannelPcmIntoStereo() {
        val downmix = StereoDownmixAudioProcessor().apply { setEnabled(enabled = true) }
        val inputFormat = AudioProcessor.AudioFormat(
            /* sampleRate= */ 48_000,
            /* channelCount= */ 6,
            C.ENCODING_PCM_16BIT,
        )

        assertEquals(2, downmix.processor.configure(inputFormat).channelCount)
        downmix.processor.flush()
        downmix.processor.queueInput(
            ByteBuffer.allocateDirect(12)
                .order(ByteOrder.nativeOrder())
                .apply {
                    repeat(6) { putShort(1_000) }
                    flip()
                },
        )

        val output = downmix.processor.output
        assertEquals(4, output.remaining())
        assertTrue(output.getShort() > 1_000)
        assertTrue(output.getShort() > 1_000)
    }

    @Test
    fun disabledDownmixLeavesMultichannelPcmUnchanged() {
        val downmix = StereoDownmixAudioProcessor()
        val inputFormat = AudioProcessor.AudioFormat(
            /* sampleRate= */ 48_000,
            /* channelCount= */ 6,
            C.ENCODING_PCM_16BIT,
        )

        downmix.processor.configure(inputFormat)

        assertFalse(downmix.processor.isActive)
    }

    @Test
    fun enabledSinkDelegatesFormatSupportWithoutRewritingFormats() {
        val processor = StereoDownmixAudioProcessor().apply { setEnabled(enabled = true) }
        val delegate = mock(AudioSink::class.java)
        val sink = StereoDownmixAudioSink(delegate, processor)
        val formats = listOf(
            Format.Builder()
                .setSampleMimeType(MimeTypes.AUDIO_AAC)
                .setChannelCount(6)
                .build(),
            Format.Builder()
                .setSampleMimeType(MimeTypes.AUDIO_RAW)
                .setChannelCount(6)
                .build(),
        )

        formats.forEach { format ->
            `when`(delegate.supportsFormat(format)).thenReturn(true)
            `when`(delegate.getFormatSupport(format))
                .thenReturn(AudioSink.SINK_FORMAT_SUPPORTED_WITH_TRANSCODING)

            assertTrue(sink.supportsFormat(format))
            assertEquals(
                AudioSink.SINK_FORMAT_SUPPORTED_WITH_TRANSCODING,
                sink.getFormatSupport(format),
            )

            verify(delegate).supportsFormat(format)
            verify(delegate).getFormatSupport(format)
        }

        sink.configure(formats.last(), 0, null)

        verify(delegate).configure(formats.last(), 0, null)
    }
}
