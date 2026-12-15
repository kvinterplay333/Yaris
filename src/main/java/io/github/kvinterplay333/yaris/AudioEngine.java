package io.github.kvinterplay333.yaris;

import javax.sound.sampled.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

public final class AudioEngine implements AutoCloseable {
    @FunctionalInterface
    interface OutputFactory {
        SourceDataLine open(AudioFormat format) throws LineUnavailableException;
    }

    private record Beat(long time, float strength, float peak) {}
    private static final Beat SILENT = new Beat(0, 0, 0);
    private final OutputFactory outputs;
    private volatile float bass, volume;
    private volatile Beat beat = SILENT;
    private float beatAverage, previousBass;
    private volatile boolean paused, playing, loop;
    private volatile String error = "";
    private Thread worker;
    private SourceDataLine output;

    public AudioEngine() { this(AudioEngine::openOutput); }
    AudioEngine(OutputFactory outputs) { this.outputs = outputs; }

    public String error() { return error; }
    public float bass() { return paused ? 0 : bass; }
    public boolean playing() { return playing; }
    public void setVolume(float value) { volume = Math.max(0, Math.min(1, value)); }
    public void setLoop(boolean value) { loop = value; }

    private void resetMeter() {
        bass = beatAverage = previousBass = 0;
        beat = SILENT;
    }

    // Only the current decoder may publish audio state, including on failure or EOF.
    private boolean active() { return Thread.currentThread() == worker; }

    private synchronized boolean publish(float value) throws InterruptedException {
        if (!awaitResume()) return false;
        bass = value;
        long now = System.nanoTime();
        beatAverage += .045f * (value - beatAverage);
        if ((beat.time == 0 || now - beat.time > 145_000_000L) && value > .10f
                && value > beatAverage * 1.14f + .025f && value - previousBass > .018f) {
            beat = new Beat(now, Math.min(1, .35f + value * .85f), value);
        }
        previousBass = value;
        return true;
    }

    public float bounce(float speed, float floor) {
        Beat b = beat;
        if (paused || !playing || b.time == 0 || b.peak <= floor) return 0;
        double age = (System.nanoTime() - b.time) / 1e9 * Math.max(.25f, speed);
        if (age < 0 || age > .48) return 0;
        return (float) (b.strength * Math.exp(-age * 7) * Math.cos(age * 2 * Math.PI / .29));
    }

    public synchronized void pause(boolean value) {
        paused = value;
        if (value) resetMeter();
        if (output != null && output.isOpen()) {
            if (value) output.stop();
            else output.start();
        }
        notifyAll();
    }

    private synchronized boolean awaitResume() throws InterruptedException {
        while (active() && paused) wait();
        return active();
    }

    private static boolean mp3(Path path) {
        return path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp3");
    }

    static AudioInputStream open(Path path) throws Exception {
        return mp3(path)
                ? new javazoom.spi.mpeg.sampled.file.MpegAudioFileReader().getAudioInputStream(path.toFile())
                : AudioSystem.getAudioInputStream(path.toFile());
    }

    static AudioFormat pcmFormat(AudioFormat source) throws IOException {
        float rate = source.getSampleRate();
        int channels = source.getChannels();
        if (!Float.isFinite(rate) || rate < 8000 || rate > 192000 || channels < 1 || channels > 8)
            throw new IOException("Неподдерживаемый формат аудио");
        return new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, rate, 16, channels, 2 * channels, rate, false);
    }

    static AudioInputStream decode(Path path, AudioFormat format, AudioInputStream input) {
        return mp3(path)
                ? new javazoom.spi.mpeg.sampled.convert.MpegFormatConversionProvider().getAudioInputStream(format, input)
                : AudioSystem.getAudioInputStream(format, input);
    }

    private static SourceDataLine openOutput(AudioFormat f) throws LineUnavailableException {
        var info = new DataLine.Info(SourceDataLine.class, f);
        try {
            var line = AudioSystem.getSourceDataLine(f);
            try {
                int frames = Math.max(256, Math.round(f.getFrameRate() / 10));
                line.open(f, frames * f.getFrameSize());
                return line;
            } catch (Exception e) {
                line.close();
            }
        } catch (Exception e) {
            System.err.println("[Yaris] Default audio output: " + e);
        }
        for (var m : AudioSystem.getMixerInfo()) {
            try {
                var mixer = AudioSystem.getMixer(m);
                if (!mixer.isLineSupported(info)) continue;
                var line = (SourceDataLine) mixer.getLine(info);
                try {
                    line.open(f);
                    return line;
                } catch (Exception e) {
                    line.close();
                }
            } catch (Exception e) {
                System.err.println("[Yaris] Audio mixer " + m.getName() + ": " + e);
            }
        }
        throw new LineUnavailableException("Нет устройства воспроизведения PCM");
    }

    public synchronized void play(Path file, boolean repeat, float gain) {
        close();
        setVolume(gain);
        setLoop(repeat);
        playing = true;
        worker = new Thread(() -> run(file), "Yaris audio");
        worker.setDaemon(true);
        worker.start();
    }

    private void run(Path file) {
        try {
            do {
                try (var input = open(file)) {
                    var format = pcmFormat(input.getFormat());
                    try (var pcm = decode(file, format, input); var line = outputs.open(format)) {
                        synchronized (this) {
                            if (!active()) return;
                            output = line;
                            if (!paused) line.start();
                        }
                        var meter = new BassMeter(format);
                        byte[] buffer = meter.buffer();
                        boolean empty = true;
                        while (awaitResume()) {
                            int n = pcm.readNBytes(buffer, 0, buffer.length);
                            if (n == 0) break;
                            empty = false;
                            if (!publish(meter.measure(buffer, n))) return;
                            scale(buffer, n, volume);
                            int offset = 0;
                            while (offset < n && awaitResume()) {
                                int written = line.write(buffer, offset, n-offset);
                                if (written <= 0) {
                                    if (!line.isOpen()) return;
                                    if (paused) continue;
                                    throw new IOException("Нет данных на аудиовыходе");
                                }
                                offset += written;
                            }
                        }
                        if (empty) throw new IOException("Пустой аудиофайл");
                        if (awaitResume()) line.drain();
                    }
                }
            } while (loop && awaitResume());
        } catch (Exception e) {
            synchronized (this) {
                if (active()) {
                    error = "Аудио · " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
                    System.err.println("[Yaris] " + e);
                }
            }
        } finally {
            synchronized (this) {
                if (active()) {
                    worker = null;
                    output = null;
                    resetMeter();
                    playing = false;
                }
            }
        }
    }

    private static void scale(byte[] buffer, int n, float gain) {
        if (gain == 1) return;
        for (int i = 0; i + 1 < n; i += 2) {
            short sample = (short) ((buffer[i] & 255) | (buffer[i + 1] << 8));
            short scaled = (short) (sample * gain);
            buffer[i] = (byte) scaled;
            buffer[i + 1] = (byte) (scaled >> 8);
        }
    }

    @Override public synchronized void close() {
        var old = worker;
        worker = null;
        playing = false;
        error = "";
        resetMeter();
        notifyAll();
        if (old != null) old.interrupt();
        if (output != null) {
            output.close();
            output = null;
        }
    }
}
