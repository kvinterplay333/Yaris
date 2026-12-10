package io.github.kvinterplay333.yaris;
import java.nio.file.*;
import java.io.*;
import java.util.*;
public record ObjMesh(List<Vertex> vertices, List<Triangle> triangles) {
    public record Vertex(float x,float y,float z) {}
    public record Triangle(int a,int b,int c,int color) { public Triangle(int a,int b,int c){this(a,b,c,-1);} }
    public static ObjMesh load(Path file) throws IOException {
        if(Files.size(file)>8_000_000) throw new IOException("OBJ exceeds 8 MB");
        var vertices=new ArrayList<Vertex>();
        var triangles=new ArrayList<Triangle>();
        var materials=new HashMap<String,Integer>();
        int color=-1;
        try(var reader=Files.newBufferedReader(file)) {
            String line;
            while((line=reader.readLine())!=null) {
                String[] p=line.split("#",2)[0].trim().split("\\s+");
                if(p[0].equals("mtllib")&&p.length>=2){loadMaterials(file,p[1],materials);}
                else if(p[0].equals("usemtl")&&p.length>=2){color=materials.getOrDefault(p[1],-1);}
                else if(p[0].equals("v") && p.length>=4) {
                    float x=Float.parseFloat(p[1]),y=Float.parseFloat(p[2]),z=Float.parseFloat(p[3]);
                    if(!Float.isFinite(x)||!Float.isFinite(y)||!Float.isFinite(z)) throw new IOException("Invalid vertex");
                    vertices.add(new Vertex(x,y,z));
                } else if(p[0].equals("f") && p.length>=4) {
                    int first=index(p[1],vertices.size());
                    for(int i=2;i<p.length-1;i++) {
                        triangles.add(new Triangle(first,index(p[i],vertices.size()),index(p[i+1],vertices.size()),color));
                        if(triangles.size()>100000) throw new IOException("Too many triangles");
                    }
                }
                if(vertices.size()>100000) throw new IOException("Too many vertices");
            }
        } catch(NumberFormatException e) { throw new IOException("Invalid OBJ",e); }
        if(triangles.isEmpty()) throw new IOException("Empty mesh");
        return new ObjMesh(List.copyOf(vertices),List.copyOf(triangles));
    }
    private static void loadMaterials(Path obj,String name,Map<String,Integer> materials) throws IOException {
        Path folder=obj.toAbsolutePath().normalize().getParent(), file=folder.resolve(name).normalize();
        if(!folder.equals(file.getParent())||!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)||Files.size(file)>2_000_000)return;
        String material="";
        try(var reader=Files.newBufferedReader(file)){
            String line;
            while((line=reader.readLine())!=null){
                String[] p=line.split("#",2)[0].trim().split("\\s+");
                if(p[0].equals("newmtl")&&p.length>=2)material=p[1];
                else if(p[0].equals("Kd")&&p.length>=4&&!material.isEmpty()){
                    materials.put(material,(channel(p[1])<<16)|(channel(p[2])<<8)|channel(p[3]));
                }
            }
        }
    }
    private static int channel(String s){return Math.round(255*Math.max(0,Math.min(1,Float.parseFloat(s))));}
    private static int index(String s,int size) throws IOException {
        int n=Integer.parseInt(s.split("/",-1)[0]);
        int i=n<0?size+n:n-1;
        if(i<0||i>=size) throw new IOException("Invalid face index");
        return i;
    }
}
