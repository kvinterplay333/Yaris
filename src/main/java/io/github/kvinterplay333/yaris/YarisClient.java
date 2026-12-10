package io.github.kvinterplay333.yaris;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.io.IOException;
public final class YarisClient implements ClientModInitializer {
    public static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("Yaris");
    @Override public void onInitializeClient() {
        try {
            Files.createDirectories(ROOT.resolve("Sounds"));
            Files.createDirectories(ROOT.resolve("Models"));
        } catch (IOException e) {
            throw new IllegalStateException("Cannot initialize Yaris directories", e);
        }
    }
}
