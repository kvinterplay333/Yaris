package io.github.kvinterplay333.yaris.mixin;
import io.github.kvinterplay333.yaris.*;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(GameRenderer.class)
public abstract class ProjectionMixin {
 @Inject(method="getProjectionMatrix",at=@At("RETURN"),cancellable=true,require=0)
 private void yarisProjection(CallbackInfoReturnable<Matrix4f> cir){
  var s=YarisClient.settings;
  if(!s.enabled||!s.squash||!(s.targets.contains("camera")||s.targets.contains("world")))return;
  var t=VisualMotion.sample(System.nanoTime()/1e9,YarisClient.AUDIO.bass(),s.intensity,s.speed,false,true,0);
  cir.setReturnValue(new Matrix4f(cir.getReturnValue()).scaleLocal(t.scaleX(),t.scaleY(),1));
 }
}