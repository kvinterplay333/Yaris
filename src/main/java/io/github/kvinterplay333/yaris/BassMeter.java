package io.github.kvinterplay333.yaris;

import javax.sound.sampled.AudioFormat;

/** Shared 10 ms envelopes for playback and preset calibration, before output gain. */
final class BassMeter {
    private final int channels;
    private final int frames;
    private final double alpha;
    private double low;

    BassMeter(AudioFormat format) {
        channels = format.getChannels();
        frames = Math.round(format.getSampleRate() * .01f);
        alpha = 1 - Math.exp(-2 * Math.PI * 150 / format.getSampleRate());
    }

    byte[] buffer() { return new byte[frames * channels * 2]; }

    float measure(byte[] pcm, int length) {
        int count = length / (2 * channels);
        if (count == 0) return 0;
        double sum = 0;
        for (int i = 0, p = 0; i < count; i++) {
            double mono = 0;
            for (int ch = 0; ch < channels; ch++, p += 2) {
                mono += (short) ((pcm[p] & 255) | (pcm[p + 1] << 8)) / 32768.0;
            }
            low += alpha * (mono / channels - low);
            sum += low * low;
        }
        return (float) Math.min(1, Math.sqrt(sum / count) * 4);
    }
}
