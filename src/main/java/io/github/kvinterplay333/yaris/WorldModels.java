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
                var s=YarisClient.settings;
                ModelTextures.begin(YarisClient.mesh);
                var lines=s.wireframe?context.consumers().getBuffer(RenderTypes.lines()):null;
                ModelScene.render((ax,ay,az,bx,by,bz,cx,cy,cz,nx,ny,nz,color,surface)->{
                    if(lines!=null){edge(lines,pose.last(),ax,ay,az,bx,by,bz);edge(lines,pose.last(),bx,by,bz,cx,cy,cz);edge(lines,pose.last(),cx,cy,cz,ax,ay,az);return;}
                    if(surface!=null){var tex=ModelTextures.get(surface.image());if(tex!=null){var out=context.consumers().getBuffer(RenderTypes.entityTranslucent(tex));vertex(out,pose.last(),ax,ay,az,nx,ny,nz,surface.a());vertex(out,pose.last(),bx,by,bz,nx,ny,nz,surface.b());vertex(out,pose.last(),cx,cy,cz,nx,ny,nz,surface.c());vertex(out,pose.last(),cx,cy,cz,nx,ny,nz,surface.c());return;}}
                    // A texture change can end the previous shared buffer.
                    var consumer=context.consumers().getBuffer(RenderTypes.debugQuads());
                    int rgb=color<0?s.modelColor:color;
                    float shade=.6f+.4f*Math.abs(ny);
                    int r=(int)(((rgb>>16)&255)*shade),g=(int)(((rgb>>8)&255)*shade),b=(int)((rgb&255)*shade);
                    consumer.addVertex(pose.last(),ax,ay,az).setColor(r,g,b,255);
                    consumer.addVertex(pose.last(),bx,by,bz).setColor(r,g,b,255);
                    consumer.addVertex(pose.last(),cx,cy,cz).setColor(r,g,b,255);
                    consumer.addVertex(pose.last(),cx,cy,cz).setColor(r,g,b,255);
                });
            } finally { pose.popPose(); }
        });
    }
    private static void vertex(com.mojang.blaze3d.vertex.VertexConsumer v,com.mojang.blaze3d.vertex.PoseStack.Pose p,float x,float y,float z,float nx,float ny,float nz,ObjMesh.UV uv){v.addVertex(p,x,y,z).setColor(255,255,255,255).setUv(uv.u(),uv.v()).setOverlay(655360).setLight(15728880).setNormal(p,nx,ny,nz);}
    private static void edge(com.mojang.blaze3d.vertex.VertexConsumer v,com.mojang.blaze3d.vertex.PoseStack.Pose p,float x,float y,float z,float a,float b,float c){
        float dx=a-x,dy=b-y,dz=c-z;
        float len=(float)Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(len<.00001f)return;
        v.addVertex(p,x,y,z).setColor((YarisClient.settings.modelColor>>16)&255,(YarisClient.settings.modelColor>>8)&255,YarisClient.settings.modelColor&255,255).setNormal(p,dx/len,dy/len,dz/len).setLineWidth(2);
        v.addVertex(p,a,b,c).setColor((YarisClient.settings.modelColor>>16)&255,(YarisClient.settings.modelColor>>8)&255,YarisClient.settings.modelColor&255,255).setNormal(p,dx/len,dy/len,dz/len).setLineWidth(2);
    }
}
