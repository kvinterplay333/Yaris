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
    private static boolean inWorld;
    private static boolean paused;
    private static boolean pending;
    @Override public void onInitializeClient() {
        try {
            Files.createDirectories(ROOT.resolve("Sounds"));
            Files.createDirectories(ROOT.resolve("Models"));
            System.out.println("[Yaris] Config directory: "+ROOT.toAbsolutePath());
            settings=YarisSettings.load(ROOT.resolve("config.json"));
            if(!settings.model.isBlank()) loadModel(settings.model);

        } catch(Exception e) { e.printStackTrace(); }
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(client.level==null){if(inWorld)AUDIO.close();inWorld=false;pending=false;return;}
            boolean pause=client.screen instanceof net.minecraft.client.gui.screens.PauseScreen || client.isPaused();
            if(!inWorld){inWorld=true;pending=settings.enabled;paused=pause;AUDIO.pause(pause);}
            if(paused!=pause){paused=pause;AUDIO.pause(pause);}
            if(pending&&!pause){pending=false;try{playSelected();}catch(IOException e){e.printStackTrace();}}
        });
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
        if(!inWorld||paused){pending=true;return;}
        if(!settings.song.isBlank()) AUDIO.play(LocalAssets.resolve(ROOT.resolve("Sounds"),settings.song),settings.loop,settings.volume);
    }
    public static void toggle() throws IOException {
        settings.enabled=!settings.enabled;
        if(settings.enabled) playSelected(); else {pending=false;AUDIO.close();}
        save();
    }
}
