package io.github.kvinterplay333.yaris;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class AudioTest {
    @TempDir Path temp;

    private Path wave(int seconds, boolean silence) throws IOException {
        var path = temp.resolve("synthetic.wav");
        var format = new AudioFormat(8000, 16, 2, true, false);
        byte[] pcm = new byte[seconds * 8000 * 4];
        if (!silence) {
            for (int i = 0; i < pcm.length / 4; i++) {
                if (i % 4000 >= 1200) continue;
                short value = (short) (7000 * Math.sin(i * 2 * Math.PI * 80 / 8000));
                for (int offset : new int[]{4*i, 4*i+2}) {
                    pcm[offset] = (byte) value;
                    pcm[offset+1] = (byte) (value >> 8);
                }
            }
        }
        try (var stream = new AudioInputStream(new ByteArrayInputStream(pcm), format, pcm.length / 4)) {
            AudioSystem.write(stream, AudioFileFormat.Type.WAVE, path.toFile());
        }
        return path;
    }

    @Test void measuresAndCalibratesSyntheticBeat() throws Exception {
        var song = wave(6, false);
        var result = TrackAnalyzer.recommend(song, song, new YarisSettings());
        assertTrue(result.calibrated());
        assertEquals(6, result.stats().seconds());
        assertEquals(120, result.stats().bpm(), 1);
        assertEquals(.75f, result.preset().gain(), .001f);
        assertEquals(.5f, result.preset().speed(), .001f);
    }

    @Test void rejectsSilenceAndShortAudio() throws Exception {
        var shortTrack = wave(1, false);
        assertThrows(IOException.class, () -> TrackAnalyzer.analyze(shortTrack));
        var silence = wave(5, true);
        assertThrows(IOException.class, () -> TrackAnalyzer.analyze(silence));
    }

    @Test void oppositeChannelsCancelBeforeFiltering() {
        var meter = new BassMeter(new AudioFormat(44100, 16, 2, true, false));
        byte[] buffer = meter.buffer();
        for (int i=0; i<buffer.length; i+=4) {
            buffer[i+1] = 100;
            buffer[i+3] = -100;
        }
        assertEquals(0, meter.measure(buffer, buffer.length));
    }

    private SourceDataLine output(Consumer<byte[]> write) {
        return (SourceDataLine) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{SourceDataLine.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "write" -> { write.accept((byte[]) args[0]); yield args[2]; }
                    case "isOpen" -> true;
                    default -> null;
                });
    }

    private static void waitForEnd(AudioEngine audio) throws Exception {
        for (int i=0; i<300 && audio.playing(); i++) Thread.sleep(10);
        assertFalse(audio.playing(), "Playback did not finish");
        assertEquals(0, audio.bass());
    }

    @Test void volumeAndRepeatChangeWithoutReopening() throws Exception {
        var opens = new AtomicInteger();
        var writes = new AtomicInteger();
        var muted = new AtomicInteger();
        var first = new CountDownLatch(1);
        var resume = new CountDownLatch(1);
        try (var audio = new AudioEngine(format -> {
            opens.incrementAndGet();
            return output(bytes -> {
                if (writes.incrementAndGet() == 1) {
                    first.countDown();
                    try { resume.await(3, TimeUnit.SECONDS); }
                    catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                } else if (java.util.Arrays.equals(bytes, new byte[bytes.length])) muted.incrementAndGet();
            });
        })) {
            audio.play(wave(1, false), true, 1);
            assertTrue(first.await(3, TimeUnit.SECONDS));
            audio.setLoop(false);
            audio.setVolume(0);
            resume.countDown();
            waitForEnd(audio);
            assertEquals("", audio.error());
            assertEquals(1, opens.get());
            assertEquals(100, writes.get());
            assertEquals(99, muted.get());
        }
    }

    @Test void emptyFileDoesNotLoopForever() throws Exception {
        try (var audio = new AudioEngine(format -> output(bytes -> {}))) {
            audio.play(wave(0, true), true, 1);
            waitForEnd(audio);
            assertFalse(audio.error().isBlank());
            audio.close();
            assertEquals("", audio.error());
        }
    }

    @Test void pausedWorkerCannotClearTheNextTrack() throws Exception {
        var opens = new AtomicInteger();
        var firstOpen = new CountDownLatch(1);
        var secondWrite = new CountDownLatch(1);
        var resume = new CountDownLatch(1);
        var oldExited = new CountDownLatch(1);
        try (var audio = new AudioEngine(format -> {
            if (opens.incrementAndGet()==1) {
                Thread old = Thread.currentThread();
                Thread.startVirtualThread(() -> {
                    try { old.join(); }
                    catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                    oldExited.countDown();
                });
                firstOpen.countDown();
                return output(bytes -> fail("Paused track wrote PCM data"));
            }
            return output(bytes -> {
                secondWrite.countDown();
                try { resume.await(3, TimeUnit.SECONDS); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            });
        })) {
            Path song = wave(1,false);
            audio.pause(true);
            audio.play(song,false,1);
            assertTrue(firstOpen.await(3,TimeUnit.SECONDS));
            audio.play(song,false,1);
            audio.pause(false);
            assertTrue(secondWrite.await(3,TimeUnit.SECONDS));
            assertTrue(oldExited.await(3,TimeUnit.SECONDS));
            assertTrue(audio.playing());
            assertTrue(audio.bass()>0);
            resume.countDown();
            waitForEnd(audio);
            assertEquals("",audio.error());
        }
    }
}
