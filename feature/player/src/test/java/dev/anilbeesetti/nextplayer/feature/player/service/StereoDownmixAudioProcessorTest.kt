package dev.anilbeesetti.nextplayer.feature.player.service

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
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
}
