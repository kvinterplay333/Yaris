package io.github.kvinterplay333.yaris;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.*;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AssetsTest {
    @TempDir Path temp;

    private Path gltf(int viewLength, int localOffset) throws Exception {
        Files.write(temp.resolve("triangle.bin"), new byte[48]);
        return Files.writeString(temp.resolve("triangle.gltf"), """
                {
                    "asset":{"version":"2.0"},
                    "buffers":[{"uri":"triangle.bin","byteLength":48}],
                    "bufferViews":[{"buffer":0,"byteOffset":4,"byteLength":%d}],
                    "accessors":[{"bufferView":0,"byteOffset":%d,"componentType":5126,"count":3,"type":"VEC3"}],
                    "meshes":[{"primitives":[{"attributes":{"POSITION":0}}]}]
                }
                """.formatted(viewLength,localOffset));
    }

    @Test void acceptsFullViewButNeverReadsIntoNextView() throws Exception {
        var mesh = GlbMesh.load(gltf(36,0));
        assertEquals(3, mesh.vertices().size());
        assertEquals(1, mesh.triangles().size());
        assertThrows(IOException.class, () -> GlbMesh.load(gltf(32,0)));
        assertThrows(IOException.class, () -> GlbMesh.load(gltf(36,-4)));
        assertThrows(IOException.class, () -> GlbMesh.load(gltf(36,4)));
    }

    @Test void objTriangulatesAndRejectsBadCoordinates() throws Exception {
        String quad = """
                v 0 0 0
                v 1 0 0
                v 1 1 0
                v 0 1 0
                f -4 -3 -2 -1
                """;
        Path file = temp.resolve("quad.obj");
        assertEquals(2, ObjMesh.load(Files.writeString(file,quad)).triangles().size());
        assertThrows(IOException.class, () -> ObjMesh.load(Files.writeString(file,quad+"vt NaN 0")));
        assertThrows(IOException.class, () -> ObjMesh.load(Files.writeString(file,quad+"f 1 2 9")));
    }

    @Test void particleLimitAppliesAcrossHitsAndAfterReducingCount() {
        var motion = new ModelMotion();
        var s = new YarisSettings();
        s.modelMode="particles";
        s.modelCount=3;
        assertEquals(3, motion.sample(0,1,s).size());
        motion.sample(.1,0,s);
        assertEquals(3, motion.sample(.2,1,s).size());
        s.modelCount=1;
        assertEquals(1, motion.sample(.3,1,s).size());
        s.sensitivity=0;
        assertTrue(motion.sample(4,0,s).isEmpty());
        assertTrue(new ModelMotion().sample(0,0,s).isEmpty());
    }

    @Test void settingsMigrateCameraAndCleanInvalidTargets() throws Exception {
        Path config = temp.resolve("config.json");
        var s = YarisSettings.load(Files.writeString(config, """
                {"song":"Песня.wav","targets":["camera",null,"missing"],"modelCount":9999,"volume":-2}
                """));
        assertEquals(Set.of("world"), s.targets);
        assertEquals(128, s.modelCount);
        assertEquals(0, s.volume);
        s.trackPresets.put(s.song, TrackPreset.capture(s));
        s.targets.clear();
        s.save(config);
        var saved = YarisSettings.load(config);
        TrackPreset.applyForSong(saved);
        assertEquals(Set.of("world"),saved.targets);
    }

    @Test void badConfigIsPreservedBeforeFirstWrite() throws Exception {
        Path file = Files.writeString(temp.resolve("config.json"), "{bad");
        assertThrows(IOException.class, () -> YarisSettings.load(file));
        var s = YarisSettings.afterLoadFailure();
        s.save(file);
        s.volume=.95f;
        s.save(file);
        assertEquals(.95f, YarisSettings.load(file).volume);
        try (var files = Files.list(temp)) {
            var backups = files.filter(p -> p.toString().endsWith(".bak")).toList();
            assertEquals(1,backups.size());
            assertEquals("{bad",Files.readString(backups.getFirst()));
        }
    }

    @Test void deletedFileIsNoLongerOfferedOrResolved() throws Exception {
        var file = Files.writeString(temp.resolve("sound.WaV"), "");
        assertEquals(file, LocalAssets.resolve(temp,"sound.WaV"));
        assertEquals(1, LocalAssets.list(temp,Set.of(".wav")).size());
        Files.delete(file);
        assertThrows(IOException.class, () -> LocalAssets.resolve(temp,"sound.WaV"));
        assertTrue(LocalAssets.list(temp,Set.of(".wav")).isEmpty());
    }
}
