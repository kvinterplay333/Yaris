package io.github.kvinterplay333.yaris.mixin;
import io.github.kvinterplay333.yaris.YarisScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.lwjgl.glfw.GLFW;
@Mixin(KeyboardHandler.class)
public abstract class KeyboardMixin {
    @Inject(method="keyPress",at=@At("TAIL"),require=0)
    private void yarisKey(CallbackInfo ci) {
        var mc=Minecraft.getInstance();
        if(mc.screen==null && mc.level!=null && GLFW.glfwGetKey(mc.getWindow().handle(),GLFW.GLFW_KEY_Y)==GLFW.GLFW_PRESS)
            mc.setScreen(new YarisScreen(null));
    }
}
