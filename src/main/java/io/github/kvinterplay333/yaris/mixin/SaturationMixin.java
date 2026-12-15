package io.github.kvinterplay333.yaris.mixin;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import io.github.kvinterplay333.yaris.YarisClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GameRenderer.class)
public abstract class SaturationMixin {
    @Shadow @Final private CrossFrameResourcePool resourcePool;
    @Inject(method="render",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V",shift=At.Shift.AFTER),require=0)
    private void yarisSaturation(CallbackInfo ci){
        Minecraft mc=Minecraft.getInstance();
        if(!YarisClient.settings.enabled)return;
        int level=Math.max(0,Math.min(50,Math.round(YarisClient.settings.saturation*10)));
        if(mc.level==null||level==10)return;
        var chain=mc.getShaderManager().getPostChain(Identifier.fromNamespaceAndPath("yaris","saturation_"+level),LevelTargetBundle.MAIN_TARGETS);
        if(chain!=null)chain.process(mc.getMainRenderTarget(),resourcePool);
    }
}
