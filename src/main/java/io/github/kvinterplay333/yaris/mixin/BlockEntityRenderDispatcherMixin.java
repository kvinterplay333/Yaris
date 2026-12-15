package io.github.kvinterplay333.yaris.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.kvinterplay333.yaris.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @Redirect(method="submit",at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",ordinal=0),require=0)
    private void yarisBlock(PoseStack pose){
        pose.pushPose();
        var s=YarisClient.settings;
        if(!s.enabled||s.targets==null||!s.targets.contains("blocks"))return;
        var t=VisualMotion.sample(System.nanoTime()/1e9,YarisClient.AUDIO.bass(),s.intensity,s.speed,s.shake,s.squash,0);
        pose.translate(.5+t.x(),.5+t.y(),.5+t.z());
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(t.yaw()));
        pose.scale(t.scaleX(),t.scaleY(),t.scaleZ());
        pose.translate(-.5,-.5,-.5);
    }
}
