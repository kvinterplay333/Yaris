package io.github.kvinterplay333.yaris;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
public final class WorldModels {
    public static void register() {
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> {
            var mc=Minecraft.getInstance();
            if(mc.player==null||!YarisClient.settings.enabled||YarisClient.mesh==null)return;
            var pose=context.matrices();
            var camera=mc.gameRenderer.getMainCamera().position();
            pose.pushPose();
            try {
                pose.translate(mc.player.getX()-camera.x,mc.player.getY()-camera.y,mc.player.getZ()-camera.z);
                var consumer=context.consumers().getBuffer(RenderTypes.debugQuads());
                ModelScene.render((ax,ay,az,bx,by,bz,cx,cy,cz,nx,ny,nz)->{
                    int shade=(int)(150+85*Math.abs(ny));
                    consumer.addVertex(pose.last(),ax,ay,az).setColor(shade,90,255,255);
                    consumer.addVertex(pose.last(),bx,by,bz).setColor(shade,90,255,255);
                    consumer.addVertex(pose.last(),cx,cy,cz).setColor(shade,90,255,255);
                    consumer.addVertex(pose.last(),cx,cy,cz).setColor(shade,90,255,255);
                });
            } finally { pose.popPose(); }
        });
    }
    private static void edge(com.mojang.blaze3d.vertex.VertexConsumer v,com.mojang.blaze3d.vertex.PoseStack.Pose p,float x,float y,float z,float a,float b,float c){
        float dx=a-x,dy=b-y,dz=c-z;
        float len=(float)Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(len<.00001f)return;
        v.addVertex(p,x,y,z).setColor(180,100,255,255).setNormal(p,dx/len,dy/len,dz/len).setLineWidth(2);
        v.addVertex(p,a,b,c).setColor(180,100,255,255).setNormal(p,dx/len,dy/len,dz/len).setLineWidth(2);
    }
}
