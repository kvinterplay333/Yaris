package io.github.kvinterplay333.yaris;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;
public final class YarisClient implements ClientModInitializer {
    public static final Path ROOT=FabricLoader.getInstance().getConfigDir().resolve("Yaris");
    public static final AudioEngine AUDIO=new AudioEngine();
    public static YarisSettings settings=new YarisSettings();
    public static ObjMesh mesh;
    @Override public void onInitializeClient() {
        try {
            Files.createDirectories(ROOT.resolve("Sounds"));
            Files.createDirectories(ROOT.resolve("Models"));
            System.out.println("[Yaris] Config directory: "+ROOT.toAbsolutePath());
            settings=YarisSettings.load(ROOT.resolve("config.json"));
            if(!settings.model.isBlank()) loadModel(settings.model);
            if(settings.enabled) playSelected();
        } catch(Exception e) { e.printStackTrace(); }
        WorldModels.register();
        Runtime.getRuntime().addShutdownHook(new Thread(AUDIO::close));
    }
    public static List<String> songs() throws IOException { return LocalAssets.list(ROOT.resolve("Sounds"),Set.of(".wav",".mp3",".ogg")); }
    public static List<String> models() throws IOException { return LocalAssets.list(ROOT.resolve("Models"),Set.of(".obj",".glb",".gltf")); }
    public static void save() throws IOException { settings.save(ROOT.resolve("config.json")); }
    public static void loadModel(String name) throws IOException {
        Path file=LocalAssets.resolve(ROOT.resolve("Models"),name);
        mesh=name.toLowerCase(java.util.Locale.ROOT).endsWith(".obj")?ObjMesh.load(file):GlbMesh.load(file);
        settings.model=name;
    }
    public static void playSelected() throws IOException {
        if(!settings.song.isBlank()) AUDIO.play(LocalAssets.resolve(ROOT.resolve("Sounds"),settings.song),settings.loop,settings.volume);
    }
    public static void toggle() throws IOException {
        settings.enabled=!settings.enabled;
        if(settings.enabled) playSelected(); else AUDIO.close();
        save();
    }
}
