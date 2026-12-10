package io.github.kvinterplay333.yaris.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.kvinterplay333.yaris.*;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method="scale",at=@At("TAIL"),require=0)
    private void yarisScale(LivingEntityRenderState state,PoseStack pose,CallbackInfo ci) {
        var s=YarisClient.settings;
        if(!s.enabled||s.targets==null||!s.targets.contains(state instanceof PlayerRenderState?"players":"mobs")) return;
        var t=VisualMotion.sample(System.nanoTime()/1e9,YarisClient.AUDIO.bass(),s.intensity,s.speed,s.shake,s.squash,0);
        pose.translate(t.x(),t.y(),t.z());
        pose.scale(t.scaleX(),t.scaleY(),t.scaleZ());
    }
}
