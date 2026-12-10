package io.github.kvinterplay333.yaris;
import java.awt.image.BufferedImage;
import java.util.IdentityHashMap;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
public final class ModelTextures {
    private static final IdentityHashMap<BufferedImage,Identifier> textures=new IdentityHashMap<>();
    private static ObjMesh current;
    private static int next;
    public static void begin(ObjMesh mesh){
        if(current==mesh)return;
        var manager=Minecraft.getInstance().getTextureManager();
        for(var id:textures.values())manager.release(id);
        textures.clear();current=mesh;
    }
    public static Identifier get(BufferedImage image){
        if(textures.containsKey(image))return textures.get(image);
        if(textures.size()>=16)return null;
        NativeImage pixels=new NativeImage(image.getWidth(),image.getHeight(),false);
        for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)pixels.setPixel(x,y,image.getRGB(x,y));
        var id=Identifier.fromNamespaceAndPath("yaris","model/"+next++);
        var texture=new DynamicTexture(()->id.toString(),pixels);
        Minecraft.getInstance().getTextureManager().register(id,texture);
        textures.put(image,id);return id;
    }
}
