package io.github.kvinterplay333.yaris;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;

/** Guard optional mixin injection points against silent mapping drift. */
class RenderHookTest {
    private static void checkCall(String owner, String method, String callee, String call) throws IOException {
        var node = new ClassNode();
        try (var stream = RenderHookTest.class.getResourceAsStream("/net/minecraft/client/renderer/" + owner + ".class")) {
            assertNotNull(stream);
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        for (var candidate : node.methods) {
            if (!candidate.name.equals(method)) continue;
            for (var instruction : candidate.instructions) {
                if (instruction instanceof MethodInsnNode invoke && invoke.owner.endsWith("/" + callee)
                        && invoke.name.equals(call)) return;
            }
        }
        fail(owner + "." + method + " missing " + callee + "." + call);
    }

    @Test void blockEntityTransform() throws Exception {
        checkCall("blockentity/BlockEntityRenderDispatcher", "submit", "PoseStack", "pushPose");
    }
    @Test void livingAndItemTransforms() throws Exception {
        checkCall("entity/EntityRenderDispatcher", "submit", "EntityRenderer", "submit");
    }
    @Test void postProcessing() throws Exception {
        checkCall("GameRenderer", "render", "LevelRenderer", "doEntityOutline");
    }
}
