package io.github.kvinterplay333.yaris;
public final class ModelScene {
    private static ModelMotion MOTION=new ModelMotion();
    private static final long START=System.nanoTime();
    private ModelScene(){}
    public static void reset() { MOTION = new ModelMotion(); }
    public static void render(ModelGeometry.TriangleSink sink) {
        var s=YarisClient.settings;
        var mesh=YarisClient.mesh;
        if(!s.enabled||mesh==null||mesh.triangles().isEmpty())return;
        double time=(System.nanoTime()-START)/1e9;
        int budget=200000;
        for(var instance:MOTION.sample(time,YarisClient.AUDIO.bass(),s)){
            if(mesh.triangles().size()>budget)break;
            ModelGeometry.emit(mesh,instance,sink);
            budget-=mesh.triangles().size();
        }
    }
}
