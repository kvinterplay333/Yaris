package io.github.kvinterplay333.yaris;

import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.file.Path;

/** Only the client thread reads or writes jobs, settings and notifications. */
final class TrackAnalysis {
    private static String running = "";
    private static String notice = "";
    private static boolean failed;

    private TrackAnalysis() {}

    static boolean busy() { return !running.isEmpty(); }
    static boolean failed() { return failed; }
    static String notice() { return busy() ? "Анализ · " + running : notice; }
    static void dismiss() { notice = ""; failed = false; }

    static void start(String named) throws IOException {
        if (busy()) throw new IOException("Анализ уже выполняется");
        var settings = YarisClient.settings;
        var songs = YarisClient.songs();
        String selected = named.isEmpty() || named.equals(TrackPreset.detect(settings.song))
                ? settings.song : songs.stream().filter(n -> named.equals(TrackPreset.detect(n)))
                .findFirst().orElseThrow(() -> new IOException("Нет файла песни в Sounds"));
        if (selected.isBlank()) throw new IOException("Сначала выбери песню");
        Path folder = YarisClient.ROOT.resolve("Sounds");
        Path file = LocalAssets.resolve(folder, selected);
        String reference = songs.stream().filter(n -> TrackPreset.DEALER.equals(TrackPreset.detect(n)))
                .findFirst().orElse("");
        Path dealer = reference.isEmpty() ? null : LocalAssets.resolve(folder, reference);
        TrackPreset previous = settings.trackPresets.get(selected);
        TrackPreset effects = TrackPreset.capture(settings);
        var snapshot = new YarisSettings();
        effects.apply(snapshot);
        var client = Minecraft.getInstance();
        dismiss();
        running = selected;
        Thread.ofPlatform().daemon().name("Yaris track analysis").start(() -> {
            try {
                var result = TrackAnalyzer.recommend(file, dealer, snapshot);
                client.execute(() -> finish(selected, previous, effects, result));
            } catch (Exception e) {
                client.execute(() -> {
                    running = "";
                    failed = true;
                    notice = "Ошибка анализа · " + e.getMessage();
                });
            }
        });
    }

    private static void finish(String selected, TrackPreset previous, TrackPreset effects, TrackAnalyzer.Result result) {
        running = "";
        var settings = YarisClient.settings;
        if (settings.trackPresets.get(selected) != previous) {
            notice = "Пресет изменён вручную · оставлен без изменений";
            return;
        }
        boolean apply = settings.song.equals(selected) && effects.equals(TrackPreset.capture(settings));
        settings.trackPresets.put(selected, result.preset());
        if (apply) result.preset().apply(settings);
        try {
            YarisClient.save();
            var stats = result.stats();
            String bpm = stats.bpm() > 0 ? Math.round(stats.bpm()) + " BPM" : "Темп неизвестен";
            notice = (apply ? "Применено" : "Сохранено") + " · " + bpm + " · Бас "
                    + Math.round(stats.bass90() * 100) + "%" + (result.calibrated() ? " · Dealer" : "");
        } catch (IOException e) {
            failed = true;
            notice = "Не удалось сохранить · " + e.getMessage();
        }
    }
}
