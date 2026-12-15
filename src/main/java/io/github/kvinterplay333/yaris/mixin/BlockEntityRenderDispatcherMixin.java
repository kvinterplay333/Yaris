package io.github.kvinterplay333.yaris.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.kvinterplay333.yaris.VisualMotion;
import io.github.kvinterplay333.yaris.YarisClient;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @ModifyVariable(method = "submit", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private PoseStack yarisBlock(PoseStack original) {
        var s = YarisClient.settings;
        if (!s.enabled || !s.targets.contains("blocks")) return original;
        var t = VisualMotion.sample(System.nanoTime()/1e9, YarisClient.AUDIO.bass(),
                s.intensity, s.speed, s.shake, s.squash, 0);
        if (t.yaw() == 0 && t.scaleX() == 1 && t.scaleY() == 1 && t.scaleZ() == 1) return original;
        // A private stack keeps the transform local even if the renderer exits early.
        var pose = new PoseStack();
        pose.mulPose(original.last().pose());
        pose.translate(.5, .5, .5);
        pose.mulPose(Axis.ZP.rotationDegrees(t.yaw()));
        pose.scale(t.scaleX(), t.scaleY(), t.scaleZ());
        pose.translate(-.5, -.5, -.5);
        return pose;
    }
}
