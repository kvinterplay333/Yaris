package io.github.kvinterplay333.yaris;
import com.google.gson.*;
import java.nio.*;
import java.nio.file.*;
import java.io.*;
import java.util.*;
public final class GlbMesh {
    public static ObjMesh load(Path path) throws IOException {
        try{return loadChecked(path);}catch(RuntimeException e){throw new IOException("Invalid GLB/glTF model",e);}
    }
    private static ObjMesh loadChecked(Path path) throws IOException {
        if(Files.size(path)>32*1024*1024)throw new IOException("GLB too large");
        if(path.toString().toLowerCase(Locale.ROOT).endsWith(".gltf")) return loadGltf(path);
        ByteBuffer b=ByteBuffer.wrap(Files.readAllBytes(path)).order(ByteOrder.LITTLE_ENDIAN);
        if(b.getInt()!=0x46546c67||b.getInt()!=2||b.getInt()!=b.capacity())throw new IOException("Invalid GLB");
        int n=b.getInt();
        if(b.getInt()!=0x4e4f534a||n<0||n>b.remaining())throw new IOException("Invalid JSON chunk");
        byte[] json=new byte[n];b.get(json);
        JsonObject root=JsonParser.parseString(new String(json,java.nio.charset.StandardCharsets.UTF_8).trim()).getAsJsonObject();
        int len=b.getInt();
        if(b.getInt()!=0x004e4942||len<0||len>b.remaining())throw new IOException("Missing binary chunk");
        ByteBuffer data=b.slice().order(ByteOrder.LITTLE_ENDIAN);data.limit(len);
        return decode(root,data);
    }
    private static ObjMesh loadGltf(Path path) throws IOException {
        JsonObject root=JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        var buffers=root.getAsJsonArray("buffers");
        if(buffers.size()!=1)throw new IOException("Only single-buffer glTF supported");
        String uri=buffers.get(0).getAsJsonObject().get("uri").getAsString();
        byte[] bytes;
        if(uri.startsWith("data:")&&uri.contains(";base64,")) bytes=Base64.getDecoder().decode(uri.substring(uri.indexOf(",")+1));
        else {
            Path folder=path.toAbsolutePath().normalize().getParent();
            Path bin=folder.resolve(uri).normalize();
            if(!folder.equals(bin.getParent())||!Files.isRegularFile(bin,LinkOption.NOFOLLOW_LINKS)||Files.size(bin)>32*1024*1024)throw new IOException("Invalid glTF buffer");
            bytes=Files.readAllBytes(bin);
        }
        if(bytes.length>32*1024*1024)throw new IOException("Buffer too large");
        return decode(root,ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN));
    }
    private static ObjMesh decode(JsonObject root,ByteBuffer data) throws IOException {
        var vertices=new ArrayList<ObjMesh.Vertex>();var triangles=new ArrayList<ObjMesh.Triangle>();
        for(var mesh:root.getAsJsonArray("meshes"))for(var element:mesh.getAsJsonObject().getAsJsonArray("primitives")){
            var p=element.getAsJsonObject();
            int color=-1;
            java.awt.image.BufferedImage image=null;
            if(p.has("material")&&root.has("materials")){
                var mat=root.getAsJsonArray("materials").get(p.get("material").getAsInt()).getAsJsonObject();
                if(mat.has("pbrMetallicRoughness")){var m=mat.getAsJsonObject("pbrMetallicRoughness");if(m.has("baseColorTexture"))image=texture(root,data,m.getAsJsonObject("baseColorTexture").get("index").getAsInt());if(m.has("baseColorFactor")){var v=m.getAsJsonArray("baseColorFactor");color=(channel(v.get(0).getAsFloat())<<16)|(channel(v.get(1).getAsFloat())<<8)|channel(v.get(2).getAsFloat());}}
            }
            if(num(p,"mode",4)!=4)continue;
            var pos=access(root,p.getAsJsonObject("attributes").get("POSITION").getAsInt());
            if(num(pos,"componentType",0)!=5126||!pos.get("type").getAsString().equals("VEC3"))throw new IOException("Unsupported positions");
            int count=num(pos,"count",0),base=vertices.size();
            if(count<0||count>100000-base)throw new IOException("Too many vertices");
            int start=offset(root,pos),stride=stride(root,pos,12);
            checkRange(data,start,stride,count,12);
            for(int i=0;i<count;i++){int k=start+i*stride;float x=data.getFloat(k),y=data.getFloat(k+4),z=data.getFloat(k+8);if(!Float.isFinite(x)||!Float.isFinite(y)||!Float.isFinite(z))throw new IOException("Invalid vertex");vertices.add(new ObjMesh.Vertex(x,y,z));}
            float[][] uv=null;
            if(image!=null&&p.getAsJsonObject("attributes").has("TEXCOORD_0")){
                var t=access(root,p.getAsJsonObject("attributes").get("TEXCOORD_0").getAsInt());
                if(num(t,"componentType",0)==5126&&num(t,"count",0)==count&&t.get("type").getAsString().equals("VEC2")){
                    int o=offset(root,t),st=stride(root,t,8);checkRange(data,o,st,count,8);uv=new float[count][2];for(int j=0;j<count;j++){uv[j][0]=data.getFloat(o+j*st);uv[j][1]=data.getFloat(o+j*st+4);}
                }
            }
            var ids=new ArrayList<Integer>();
            if(p.has("indices")){
                var ix=access(root,p.get("indices").getAsInt());int type=num(ix,"componentType",0),size=type==5121?1:type==5123?2:type==5125?4:0;
                int total=num(ix,"count",0);if(size==0||total<0||total>300000)throw new IOException("Unsupported indices");
                int off=offset(root,ix),step=stride(root,ix,size);
                checkRange(data,off,step,total,size);
                for(int i=0;i<total;i++){int k=off+i*step;int v=size==1?Byte.toUnsignedInt(data.get(k)):size==2?Short.toUnsignedInt(data.getShort(k)):data.getInt(k);if(v<0||v>=count)throw new IOException("Invalid index");ids.add(v);}
            }else for(int i=0;i<count;i++)ids.add(i);
            for(int i=0;i+2<ids.size();i+=3){if(triangles.size()>=100000)throw new IOException("Too many triangles");triangles.add(new ObjMesh.Triangle(base+ids.get(i),base+ids.get(i+1),base+ids.get(i+2),sample(image,uv,ids.get(i),ids.get(i+1),ids.get(i+2),color),surface(image,uv,ids.get(i),ids.get(i+1),ids.get(i+2))));}
        }
        if(triangles.isEmpty())throw new IOException("Empty mesh");
        return new ObjMesh(List.copyOf(vertices),List.copyOf(triangles));
    }
    private static void checkRange(ByteBuffer data,int offset,int stride,int count,int size)throws IOException{
        if(offset<0||stride<size||count<0||(long)offset+Math.max(0,count-1L)*stride+(count==0?0:size)>data.limit())throw new IOException("Invalid accessor range");
    }
    private static java.awt.image.BufferedImage texture(JsonObject root,ByteBuffer data,int index){
        try{
            var t=root.getAsJsonArray("textures").get(index).getAsJsonObject();
            var im=root.getAsJsonArray("images").get(t.get("source").getAsInt()).getAsJsonObject();
            byte[] bytes;
            if(im.has("bufferView")){
                var v=root.getAsJsonArray("bufferViews").get(im.get("bufferView").getAsInt()).getAsJsonObject();
                int o=num(v,"byteOffset",0),n=num(v,"byteLength",0);
                if(o<0||n<=0||n>8000000||(long)o+n>data.limit())return null;
                bytes=new byte[n];data.duplicate().position(o).get(bytes);
            }else{
                String uri=im.get("uri").getAsString();if(!uri.startsWith("data:")||!uri.contains(";base64,")||uri.length()>11000000)return null;
                bytes=Base64.getDecoder().decode(uri.substring(uri.indexOf(',')+1));
            }
            try(var stream=javax.imageio.ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))){
                var readers=javax.imageio.ImageIO.getImageReaders(stream);if(!readers.hasNext())return null;
                var r=readers.next();try{r.setInput(stream);return r.getWidth(0)<=2048&&r.getHeight(0)<=2048?r.read(0):null;}finally{r.dispose();}
            }
        }catch(Exception e){return null;}
    }
    private static ObjMesh.Surface surface(java.awt.image.BufferedImage image,float[][] uv,int a,int b,int c){if(image==null||uv==null)return null;return new ObjMesh.Surface(image,new ObjMesh.UV(uv[a][0],uv[a][1]),new ObjMesh.UV(uv[b][0],uv[b][1]),new ObjMesh.UV(uv[c][0],uv[c][1]));}
    private static int sample(java.awt.image.BufferedImage image,float[][] uv,int a,int b,int c,int fallback){
        if(image==null||uv==null)return fallback;
        double u=(uv[a][0]+uv[b][0]+uv[c][0])/3.0,v=(uv[a][1]+uv[b][1]+uv[c][1])/3.0;
        if(!Double.isFinite(u)||!Double.isFinite(v))return fallback;
        return image.getRGB((int)((u-Math.floor(u))*image.getWidth()),(int)((v-Math.floor(v))*image.getHeight()))&0xffffff;
    }
    private static int channel(float v){return Math.round(255*Math.max(0,Math.min(1,v)));}
    private static int num(JsonObject o,String k,int d){return o.has(k)?o.get(k).getAsInt():d;}
    private static JsonObject access(JsonObject r,int i){return r.getAsJsonArray("accessors").get(i).getAsJsonObject();}
    private static JsonObject view(JsonObject r,JsonObject a){return r.getAsJsonArray("bufferViews").get(a.get("bufferView").getAsInt()).getAsJsonObject();}
    private static int offset(JsonObject r,JsonObject a){return Math.addExact(num(view(r,a),"byteOffset",0),num(a,"byteOffset",0));}
    private static int stride(JsonObject r,JsonObject a,int d){return num(view(r,a),"byteStride",d);}
}
