package io.github.kvinterplay333.yaris.mixin;
import io.github.kvinterplay333.yaris.YarisClient;
import io.github.kvinterplay333.yaris.VisualMotion;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(Camera.class)
public abstract class CameraMixin {
    @ModifyVariable(method="setRotation(FF)V",at=@At("HEAD"),argsOnly=true,ordinal=0,require=0)
    private float yarisYaw(float original) {
        var s=YarisClient.settings;
        if(!s.enabled||!s.shake||s.targets==null||!(s.targets.contains("camera")||s.targets.contains("world"))) return original;
        return original+VisualMotion.sample(System.nanoTime()/1e9,YarisClient.AUDIO.bass(),s.intensity,s.speed,true,false,0).yaw();
    }
}
