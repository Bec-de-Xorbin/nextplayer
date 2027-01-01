package dev.anilbeesetti.nextplayer.feature.player.service

import androidx.media3.common.Format
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioOffloadSupport
import androidx.media3.exoplayer.audio.AudioSink

@UnstableApi
internal class StereoDownmixAudioProcessor {
    val processor = ChannelMixingAudioProcessor()

    @Volatile
    var enabled: Boolean = false
        private set

    init {
        setEnabled(enabled = false)
    }

    fun setEnabled(enabled: Boolean) {
        for (inputChannelCount in 1..MAX_CHANNEL_COUNT) {
            val matrix = when {
                !enabled || inputChannelCount <= 2 -> identityMatrix(inputChannelCount)
                inputChannelCount <= 6 ->
                    ChannelMixingMatrix.createForConstantPower(
                        inputChannelCount,
                        /* outputChannelCount= */ 2,
                    )
                else -> createSurroundDownmixMatrix(inputChannelCount)
            }
            processor.putChannelMixingMatrix(matrix)
        }
        this.enabled = enabled
    }

    private fun identityMatrix(channelCount: Int): ChannelMixingMatrix {
        val coefficients = FloatArray(channelCount * channelCount)
        for (channel in 0 until channelCount) {
            coefficients[channel * channelCount + channel] = 1f
        }
        return ChannelMixingMatrix(channelCount, channelCount, coefficients)
    }

    private fun createSurroundDownmixMatrix(inputChannelCount: Int): ChannelMixingMatrix {
        val coefficients = FloatArray(inputChannelCount * 2)
        coefficients[0] = 1f
        coefficients[3] = 1f
        coefficients[4] = 0.7071f
        coefficients[5] = 0.7071f
        coefficients[6] = 0.5f
        coefficients[7] = 0.5f
        for (channel in 4 until inputChannelCount) {
            if (inputChannelCount == 7 && channel == 6) {
                coefficients[channel * 2] = 0.5f
                coefficients[channel * 2 + 1] = 0.5f
            } else {
                coefficients[channel * 2 + channel % 2] = 0.5f
            }
        }
        return ChannelMixingMatrix(inputChannelCount, 2, coefficients)
    }

    private companion object {
        const val MAX_CHANNEL_COUNT = 32
    }
}

@UnstableApi
internal class StereoDownmixAudioSink(
    private val delegate: AudioSink,
    private val downmixProcessor: StereoDownmixAudioProcessor,
) : AudioSink by delegate {
    override fun getFormatOffloadSupport(format: Format): AudioOffloadSupport =
        if (downmixProcessor.enabled) {
            AudioOffloadSupport.DEFAULT_UNSUPPORTED
        } else {
            delegate.getFormatOffloadSupport(format)
        }
}
