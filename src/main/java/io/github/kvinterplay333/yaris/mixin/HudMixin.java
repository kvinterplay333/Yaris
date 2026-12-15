package io.github.kvinterplay333.yaris.mixin;
import io.github.kvinterplay333.yaris.*;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Gui.class)
public abstract class HudMixin {
    @Inject(method="render",at=@At("HEAD"),require=0)
    private void yarisHudStart(GuiGraphics graphics,DeltaTracker delta,CallbackInfo ci){
        graphics.pose().pushMatrix();
        var s=YarisClient.settings;
        if(!s.enabled||s.targets==null||!s.targets.contains("hud"))return;
        var t=VisualMotion.sample(System.nanoTime()/1e9,YarisClient.AUDIO.bass(),s.intensity,s.speed,s.shake,s.squash,0);
        float x=graphics.guiWidth()/2f,y=graphics.guiHeight()/2f;
        graphics.pose().translate(x+t.x()*12,y+t.y()*12);
        graphics.pose().rotate((float)Math.toRadians(t.yaw()));
        graphics.pose().scale(t.scaleX(),t.scaleY());
        graphics.pose().translate(-x,-y);
    }
    @Inject(method="render",at=@At("RETURN"),require=0)
    private void yarisHudEnd(GuiGraphics graphics,DeltaTracker delta,CallbackInfo ci){graphics.pose().popMatrix();}
}
