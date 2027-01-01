package dev.anilbeesetti.nextplayer.feature.player.service

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.util.UnstableApi

@UnstableApi
internal class TunneledAudioFallback {
    val audioProcessor = ChannelMixingAudioProcessor()

    init {
        setStereoDownmix(enabled = false)
    }

    fun setStereoDownmix(enabled: Boolean) {
        for (channelCount in 1..MAX_CHANNEL_COUNT) {
            audioProcessor.putChannelMixingMatrix(
                if (enabled && channelCount > 2) {
                    stereoMixingMatrix(channelCount)
                } else {
                    identityMatrix(channelCount)
                },
            )
        }
    }

    companion object {
        private const val MAX_CHANNEL_COUNT = 32

        fun shouldDownmix(
            errorCode: Int,
            tunnelingEnabled: Boolean,
            format: Format?,
        ): Boolean = tunnelingEnabled &&
            errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED &&
            format?.let {
                MimeTypes.getTrackType(it.sampleMimeType) == C.TRACK_TYPE_AUDIO &&
                    it.channelCount > 2
            } == true

        private fun identityMatrix(channelCount: Int): ChannelMixingMatrix {
            val coefficients = FloatArray(channelCount * channelCount)
            for (channel in 0 until channelCount) {
                coefficients[channel * channelCount + channel] = 1f
            }
            return ChannelMixingMatrix(channelCount, channelCount, coefficients)
        }

        private fun stereoMixingMatrix(channelCount: Int): ChannelMixingMatrix {
            if (channelCount <= 6) {
                return ChannelMixingMatrix.createForConstantPower(
                    channelCount,
                    2,
                )
            }

            val coefficients = FloatArray(channelCount * 2)
            for (inputChannel in 0 until channelCount) {
                val gain = when (inputChannel) {
                    0, 1 -> 1f
                    2 -> 0.707f
                    3 -> 0.5f
                    else -> 0.5f
                }
                val outputChannel = when (inputChannel) {
                    0 -> 0
                    1 -> 1
                    2, 3 -> -1
                    else -> (inputChannel - 4) % 2
                }
                if (outputChannel == -1) {
                    coefficients[inputChannel * 2] = gain
                    coefficients[inputChannel * 2 + 1] = gain
                } else {
                    coefficients[inputChannel * 2 + outputChannel] = gain
                }
            }
            return ChannelMixingMatrix(channelCount, 2, coefficients)
        }
    }
}
