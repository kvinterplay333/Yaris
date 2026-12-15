package io.github.kvinterplay333.yaris.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.kvinterplay333.yaris.*;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Inject(method="applyItemArmTransform",at=@At("TAIL"),require=0)
    private void yarisHand(PoseStack pose,HumanoidArm arm,float equip,CallbackInfo ci){
        var s=YarisClient.settings;
        if(!s.enabled||s.targets==null||!s.targets.contains("hand"))return;
        var t=VisualMotion.sample(System.nanoTime()/1e9,YarisClient.AUDIO.bass(),s.intensity,s.speed,s.shake,s.squash,0);
        pose.translate(t.x(),t.y(),t.z());
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(t.yaw()));
        pose.scale(t.scaleX(),t.scaleY(),t.scaleZ());
    }
}
