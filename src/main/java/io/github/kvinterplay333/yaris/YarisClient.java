package io.github.kvinterplay333.yaris;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class YarisClient implements ClientModInitializer {
    public static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("Yaris");
    public static final AudioEngine AUDIO = new AudioEngine();
    public static YarisSettings settings = new YarisSettings();
    public static ObjMesh mesh;
    private static boolean inWorld, paused, pending, manualPause;
    private static String playbackError = "", modelError = "", loading = "", configError = "";
    private static final ExecutorService IMPORTS = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("Yaris model loader").factory());
    private static volatile int request;

    @Override public void onInitializeClient() {
        try {
            Files.createDirectories(ROOT.resolve("Sounds"));
            Files.createDirectories(ROOT.resolve("Models"));
            settings = YarisSettings.load(ROOT.resolve("config.json"));
            if (!settings.model.isBlank()) loadModel(settings.model);
        } catch (IOException e) {
            settings = YarisSettings.afterLoadFailure();
            configError = "Настройки · " + e.getMessage();
            System.err.println("[Yaris] " + e);
        }

        var open = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.yaris.open",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Y,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("yaris", "controls"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.consumeClick()) {
                if (client.screen == null && client.level != null) client.setScreen(new YarisScreen(null));
            }
            if (client.level == null) {
                if (inWorld) {
                    AUDIO.close();
                    ModelScene.reset();
                }
                inWorld = pending = manualPause = false;
                return;
            }
            boolean pause = client.screen instanceof PauseScreen || client.isPaused();
            if (!inWorld) {
                inWorld = true;
                pending = settings.enabled;
                paused = pause;
                AUDIO.pause(pause || manualPause);
            }
            if (paused != pause) {
                paused = pause;
                AUDIO.pause(pause || manualPause);
            }
            if (pending && !pause) {
                try { playSelected(); }
                catch (IOException e) { System.err.println("[Yaris] " + e); }
            }
        });
        WorldModels.register();
        Runtime.getRuntime().addShutdownHook(new Thread(AUDIO::close));
    }

    public static List<String> songs() throws IOException {
        return LocalAssets.list(ROOT.resolve("Sounds"), Set.of(".wav", ".mp3", ".ogg"));
    }

    public static List<String> models() throws IOException {
        return LocalAssets.list(ROOT.resolve("Models"), Set.of(".obj", ".glb", ".gltf"));
    }

    public static void save() throws IOException {
        settings.save(ROOT.resolve("config.json"));
        configError = "";
    }

    static String error() {
        if (!configError.isEmpty()) return configError;
        if (!modelError.isEmpty()) return modelError;
        if (!playbackError.isEmpty()) return playbackError;
        return AUDIO.error();
    }

    static String loading() { return loading; }

    /** Parse off the render thread. A newer selection or unloading invalidates an older result. */
    public static void loadModel(String name) {
        int id = ++request;
        loading = name;
        modelError = "";
        if (name.isEmpty()) {
            installModel(name, null);
            return;
        }
        var client = Minecraft.getInstance();
        IMPORTS.execute(() -> {
            if (request != id) return;
            try {
                Path file = LocalAssets.resolve(ROOT.resolve("Models"), name);
                ObjMesh result = name.toLowerCase(Locale.ROOT).endsWith(".obj")
                        ? ObjMesh.load(file) : GlbMesh.load(file);
                client.execute(() -> {
                    if (id == request) installModel(name, result);
                });
            } catch (Exception e) {
                client.execute(() -> {
                    if (id != request) return;
                    loading = "";
                    modelError = "Модель · " + name + " · " + e.getMessage();
                });
            }
        });
    }

    private static void installModel(String name, ObjMesh result) {
        loading = "";
        mesh = result;
        ModelTextures.begin(mesh);
        ModelScene.reset();
        if (name.equals(settings.model)) return;
        settings.model = name;
        try { save(); }
        catch (IOException e) { configError = "Не удалось сохранить · " + e.getMessage(); }
    }

    static boolean manualPause() { return manualPause; }

    static void togglePlayback() throws IOException {
        if (!AUDIO.playing()) {
            playSelected();
            return;
        }
        manualPause = !manualPause;
        AUDIO.pause(paused || manualPause);
    }

    public static void playSelected() throws IOException {
        if (manualPause) {
            manualPause = false;
            AUDIO.close();
            AUDIO.pause(paused);
        }
        pending = false;
        playbackError = "";
        if (!settings.enabled || settings.song.isBlank()) {
            AUDIO.close();
            return;
        }
        if (!inWorld || paused) {
            pending = true;
            return;
        }
        try {
            AUDIO.play(LocalAssets.resolve(ROOT.resolve("Sounds"), settings.song), settings.loop, settings.volume);
        } catch (IOException | InvalidPathException e) {
            AUDIO.close();
            playbackError = "Нет файла в Sounds · " + settings.song;
            throw new IOException(playbackError, e);
        }
    }

    public static void toggle() throws IOException {
        settings.enabled = !settings.enabled;
        if (!settings.enabled) ModelScene.reset();
        playSelected();
    }
}
