package io.github.kvinterplay333.yaris;
public final class ModelGeometry {
    private ModelGeometry() {}
    @FunctionalInterface public interface TriangleSink {
        void triangle(float ax,float ay,float az,float bx,float by,float bz,float cx,float cy,float cz,float nx,float ny,float nz,int color,ObjMesh.Surface surface);
    }
    public static void emit(ObjMesh mesh,ModelMotion.Instance instance,TriangleSink sink) {
        if(mesh==null||instance.scale()<=0)return;
        double angle=Math.toRadians(instance.rotation());
        float cos=(float)Math.cos(angle),sin=(float)Math.sin(angle);
        var cfg=YarisClient.settings;
        var motion="yaris".equals(cfg.effectMode)?VisualMotion.sample(System.nanoTime()/1e9,YarisClient.AUDIO.bass(),cfg.intensity,cfg.speed,cfg.shake,cfg.squash,0):new VisualMotion.Transform(0,0,0,0,1,1,1);
        for(var face:mesh.triangles()) {
            float[] a=transform(mesh.vertices().get(face.a()),instance,cos,sin,motion);
            float[] b=transform(mesh.vertices().get(face.b()),instance,cos,sin,motion);
            float[] c=transform(mesh.vertices().get(face.c()),instance,cos,sin,motion);
            float ux=b[0]-a[0],uy=b[1]-a[1],uz=b[2]-a[2];
            float vx=c[0]-a[0],vy=c[1]-a[1],vz=c[2]-a[2];
            float nx=uy*vz-uz*vy,ny=uz*vx-ux*vz,nz=ux*vy-uy*vx;
            float len=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
            if(len>1e-8f)sink.triangle(a[0],a[1],a[2],b[0],b[1],b[2],c[0],c[1],c[2],nx/len,ny/len,nz/len,face.color(),face.surface());
        }
    }
    private static float[] transform(ObjMesh.Vertex v,ModelMotion.Instance i,float c,float s,VisualMotion.Transform t) {
        return new float[]{(float)i.x()+i.scale()*(v.x()*t.scaleX()*c-v.z()*t.scaleZ()*s),(float)i.y()+i.scale()*v.y()*t.scaleY(),(float)i.z()+i.scale()*(v.x()*t.scaleX()*s+v.z()*t.scaleZ()*c)};
    }
}
