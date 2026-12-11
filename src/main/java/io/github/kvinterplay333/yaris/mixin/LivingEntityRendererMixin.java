package io.github.kvinterplay333.yaris.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.kvinterplay333.yaris.*;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
@Mixin(EntityRenderDispatcher.class)
public abstract class LivingEntityRendererMixin {
 @Redirect(method="submit",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V"),require=0)
 private <S extends EntityRenderState> void yarisSubmit(EntityRenderer<?,S> renderer,S state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){
  var s=YarisClient.settings;
  String target=state instanceof AvatarRenderState?"players":state instanceof LivingEntityRenderState?"mobs":state instanceof ItemEntityRenderState?"items":"";
  if(!s.enabled||!s.targets.contains(target)){renderer.submit(state,pose,collector,camera);return;}
  var t=VisualMotion.sample(System.nanoTime()/1e9,YarisClient.AUDIO.bass(),s.intensity,s.speed,s.shake,s.squash,0);
  pose.pushPose();
  try{
   pose.mulPose(Axis.ZP.rotationDegrees(t.yaw()));
   pose.scale(t.scaleX(),t.scaleY(),t.scaleZ());
   renderer.submit(state,pose,collector,camera);
  }finally{pose.popPose();}
 }
}
