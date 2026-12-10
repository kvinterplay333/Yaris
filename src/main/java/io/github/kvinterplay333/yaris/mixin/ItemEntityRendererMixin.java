package io.github.kvinterplay333.yaris.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.kvinterplay333.yaris.*;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
    @org.spongepowered.asm.mixin.injection.Redirect(method="submit",at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V"),require=0)
    private void yarisPose(PoseStack pose){
        pose.pushPose();
        var s=YarisClient.settings;
        if(!s.enabled||s.targets==null||!s.targets.contains("items"))return;
        var t=VisualMotion.sample(System.nanoTime()/1e9,YarisClient.AUDIO.bass(),s.intensity,s.speed,s.shake,s.squash,0);
        pose.translate(t.x(),t.y(),t.z());
        pose.scale(t.scaleX(),t.scaleY(),t.scaleZ());
    }
}
