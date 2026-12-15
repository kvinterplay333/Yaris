package io.github.kvinterplay333.yaris;
import java.nio.file.*;
import java.io.*;
import java.util.*;
public record ObjMesh(List<Vertex> vertices, List<Triangle> triangles) {
    public record Vertex(float x,float y,float z) {}
    public record UV(float u,float v) {}
    public record Surface(java.awt.image.BufferedImage image,UV a,UV b,UV c) {}
    public record Triangle(int a,int b,int c,int color,Surface surface) { public Triangle(int a,int b,int c){this(a,b,c,-1,null);} public Triangle(int a,int b,int c,int color){this(a,b,c,color,null);} }
    public static ObjMesh load(Path file) throws IOException {
        if(Files.size(file)>8_000_000) throw new IOException("OBJ exceeds 8 MB");
        var vertices=new ArrayList<Vertex>();
        var triangles=new ArrayList<Triangle>();
        var libraries=new HashSet<String>();
        var materials=new HashMap<String,Integer>();
        var textures=new HashMap<String,java.awt.image.BufferedImage>();
        var uv=new ArrayList<float[]>();
        String material="";
        int color=-1;
        try(var reader=Files.newBufferedReader(file)) {
            String line;
            while((line=reader.readLine())!=null) {
                String[] p=line.split("#",2)[0].trim().split("\\s+");
                if(p[0].equals("mtllib")&&p.length>=2&&libraries.add(p[1])){
                    if(libraries.size()>16) throw new IOException("Too many material libraries");
                    loadMaterials(file,p[1],materials,textures);
                }
                else if(p[0].equals("usemtl")&&p.length>=2){material=p[1];color=materials.getOrDefault(material,-1);}
                else if(p[0].equals("vt")&&p.length>=3){if(uv.size()>=100000)throw new IOException("Too many UVs");float u=Float.parseFloat(p[1]),v=Float.parseFloat(p[2]);
                    if(!Float.isFinite(u)||!Float.isFinite(v)) throw new IOException("Invalid UV");
                    uv.add(new float[]{u,v});}
                else if(p[0].equals("v") && p.length>=4) {
                    float x=Float.parseFloat(p[1]),y=Float.parseFloat(p[2]),z=Float.parseFloat(p[3]);
                    if(!Float.isFinite(x)||!Float.isFinite(y)||!Float.isFinite(z)) throw new IOException("Invalid vertex");
                    vertices.add(new Vertex(x,y,z));
                } else if(p[0].equals("f") && p.length>=4) {
                    int first=index(p[1],vertices.size());
                    for(int i=2;i<p.length-1;i++) {
                        triangles.add(new Triangle(first,index(p[i],vertices.size()),index(p[i+1],vertices.size()),sample(textures.get(material),uv,p[1],p[i],p[i+1],color),surface(textures.get(material),uv,p[1],p[i],p[i+1])));
                        if(triangles.size()>100000) throw new IOException("Too many triangles");
                    }
                }
                if(vertices.size()>100000) throw new IOException("Too many vertices");
            }
        } catch(NumberFormatException e) { throw new IOException("Invalid OBJ",e); }
        if(triangles.isEmpty()) throw new IOException("Empty mesh");
        return new ObjMesh(List.copyOf(vertices),List.copyOf(triangles));
    }
    private static void loadMaterials(Path obj,String name,Map<String,Integer> materials,Map<String,java.awt.image.BufferedImage> textures) throws IOException {
        Path folder=obj.toAbsolutePath().normalize().getParent(), file=folder.resolve(name).normalize();
        if(!folder.equals(file.getParent())||!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)||Files.size(file)>2_000_000)return;
        String material="";
        try(var reader=Files.newBufferedReader(file)){
            String line;
            while((line=reader.readLine())!=null){
                String[] p=line.split("#",2)[0].trim().split("\\s+");
                if(p[0].equals("newmtl")&&p.length>=2)material=p[1];
                else if(p[0].equals("map_Kd")&&p.length==2&&!material.isEmpty()&&textures.size()<16&&!textures.containsKey(material)){
                    Path image=folder.resolve(p[1]).normalize();
                    if(folder.equals(image.getParent())&&Files.isRegularFile(image,LinkOption.NOFOLLOW_LINKS)&&Files.size(image)<8_000_000){
                        try(var stream=javax.imageio.ImageIO.createImageInputStream(image.toFile())){var readers=javax.imageio.ImageIO.getImageReaders(stream);if(readers.hasNext()){var r=readers.next();try{r.setInput(stream);if(r.getWidth(0)<=2048&&r.getHeight(0)<=2048)textures.put(material,r.read(0));}finally{r.dispose();}}}
                    }
                }
                else if(p[0].equals("Kd")&&p.length>=4&&!material.isEmpty()){
                    materials.put(material,(channel(p[1])<<16)|(channel(p[2])<<8)|channel(p[3]));
                }
            }
        }
    }
    private static Surface surface(java.awt.image.BufferedImage image,List<float[]> uv,String a,String b,String c){
        if(image==null)return null;try{return new Surface(image,texcoord(uv,a),texcoord(uv,b),texcoord(uv,c));}catch(RuntimeException e){return null;}
    }
    private static UV texcoord(List<float[]> uv,String token){int i=Integer.parseInt(token.split("/",-1)[1]);float[] t=uv.get(i<0?uv.size()+i:i-1);return new UV(t[0],1-t[1]);}
    private static int sample(java.awt.image.BufferedImage image,List<float[]> uv,String a,String b,String c,int fallback){
        if(image==null)return fallback;
        try{
            float u=0,v=0;
            for(String token:new String[]{a,b,c}){String[] p=token.split("/",-1);int i=Integer.parseInt(p[1]);float[] t=uv.get(i<0?uv.size()+i:i-1);u+=t[0]/3;v+=t[1]/3;}
            int x=(int)((u-Math.floor(u))*image.getWidth()),y=image.getHeight()-1-(int)((v-Math.floor(v))*image.getHeight());
            return image.getRGB(x,y)&0xffffff;
        }catch(RuntimeException e){return fallback;}
    }
    private static int channel(String s){return Math.round(255*Math.max(0,Math.min(1,Float.parseFloat(s))));}
    private static int index(String s,int size) throws IOException {
        int n=Integer.parseInt(s.split("/",-1)[0]);
        int i=n<0?size+n:n-1;
        if(i<0||i>=size) throw new IOException("Invalid face index");
        return i;
    }
}
