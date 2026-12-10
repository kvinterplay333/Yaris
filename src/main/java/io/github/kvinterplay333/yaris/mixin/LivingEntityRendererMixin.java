package io.github.kvinterplay333.yaris.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.kvinterplay333.yaris.*;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method="submit",at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",shift=At.Shift.AFTER,ordinal=0),require=0)
    private void yarisScale(LivingEntityRenderState state,PoseStack pose,net.minecraft.client.renderer.SubmitNodeCollector collector,net.minecraft.client.renderer.state.CameraRenderState camera,CallbackInfo ci) {
        var s=YarisClient.settings;
        if(!s.enabled||s.targets==null||!s.targets.contains(state instanceof AvatarRenderState?"players":"mobs")) return;
        var t=VisualMotion.sample(System.nanoTime()/1e9,YarisClient.AUDIO.bass(),s.intensity,s.speed,s.shake,s.squash,0);
        pose.translate(t.x(),t.y(),t.z());
        pose.scale(t.scaleX(),t.scaleY(),t.scaleZ());
    }
}
