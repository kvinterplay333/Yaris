package io.github.kvinterplay333.yaris;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;

/** Guard optional mixin injection points against silent mapping drift. */
class RenderHookTest {
    private static ClassNode read(String owner) throws IOException {
        var node = new ClassNode();
        try (var stream = RenderHookTest.class.getResourceAsStream("/net/minecraft/client/renderer/" + owner + ".class")) {
            assertNotNull(stream);
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return node;
    }

    private static void checkCall(String owner, String method, String callee, String call) throws IOException {
        for (var candidate : read(owner).methods) {
            if (!candidate.name.equals(method)) continue;
            for (var instruction : candidate.instructions) {
                if (instruction instanceof MethodInsnNode invoke && invoke.owner.endsWith("/" + callee)
                        && invoke.name.equals(call)) return;
            }
        }
        fail(owner + "." + method + " missing " + callee + "." + call);
    }

    @Test void blockEntityTransform() throws Exception {
        var methods = read("blockentity/BlockEntityRenderDispatcher").methods;
        assertTrue(methods.stream().anyMatch(m -> m.name.equals("submit")
                && m.desc.contains("Lcom/mojang/blaze3d/vertex/PoseStack;")),
                () -> methods.stream().map(m -> m.name + m.desc).toList().toString());
    }
    @Test void handAndProjection() throws Exception {
        assertTrue(read("ItemInHandRenderer").methods.stream().anyMatch(m -> m.name.equals("applyItemArmTransform")
                && m.desc.equals("(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V")));
        assertTrue(read("GameRenderer").methods.stream().anyMatch(m -> m.name.equals("getProjectionMatrix")
                && m.desc.endsWith(")Lorg/joml/Matrix4f;")));
    }
    @Test void livingAndItemTransforms() throws Exception {
        checkCall("entity/EntityRenderDispatcher", "submit", "EntityRenderer", "submit");
    }
    @Test void postProcessing() throws Exception {
        checkCall("GameRenderer", "render", "LevelRenderer", "doEntityOutline");
    }
}
