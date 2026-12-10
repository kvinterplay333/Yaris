package io.github.kvinterplay333.yaris.mixin;
import io.github.kvinterplay333.yaris.*;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
@Mixin(LevelRenderer.class)
public abstract class TerrainMixin {
    @ModifyVariable(method="prepareChunkRenders",at=@At("HEAD"),argsOnly=true,ordinal=0,require=0)
    private Matrix4fc yarisTerrain(Matrix4fc original){
        var s=YarisClient.settings;
        if(!s.enabled||!(s.targets.contains("blocks")||s.targets.contains("world")))return original;
        var t=VisualMotion.sample(System.nanoTime()/1e9,YarisClient.AUDIO.bass(),s.intensity,s.speed,s.shake,s.squash,0);
        return new Matrix4f(original).translate(t.x(),t.y(),t.z()).scale(t.scaleX(),t.scaleY(),t.scaleZ());
    }
}
