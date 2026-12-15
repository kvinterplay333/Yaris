package io.github.kvinterplay333.yaris;
import java.util.*;
public final class ModelMotion {
    public record Instance(double x,double y,double z,float rotation,float scale) {}
    private record Particle(double birth,double angle,double height) {}
    private final List<Particle> particles=new ArrayList<>();
    private boolean above;
    public List<Instance> sample(double time,float bass,YarisSettings s) {
        int count=Math.max(0,Math.min(128,s.modelCount));
        double radius=Math.max(0,Math.min(64,s.radius));
        float scale=Math.max(.01f,Math.min(10,s.modelScale))*("yaris".equals(s.effectMode)?1:1+bass*.5f);
        var out=new ArrayList<Instance>();
        if("particles".equals(s.modelMode)) {
            boolean hit=bass>0 && bass>=s.sensitivity;
            double life=Math.max(.1,Math.min(30,s.lifetime));
            particles.removeIf(p->time-p.birth>=life||time<p.birth);
            if(hit&&!above) for(int i=0;i<Math.min(count,8)&&particles.size()<count;i++) particles.add(new Particle(time,Math.random()*Math.PI*2,Math.random()*2));
            above=hit;
            if (particles.size()>count) particles.subList(count,particles.size()).clear();
            for(var p:particles) {
                double age=time-p.birth;
                out.add(new Instance(Math.cos(p.angle)*radius*age/life,p.height+age,Math.sin(p.angle)*radius*age/life,(float)(age*90),scale*(float)(1-age/life)));
            }
        } else {
            particles.clear(); above=false;
            for(int i=0;i<count;i++) {
                double a=time*s.speed+i*Math.PI*2/Math.max(1,count);
                double y="orbit".equals(s.modelMode)?1.5:1.5+Math.sin(a*1.7+i)*1.2;
                out.add(new Instance(Math.cos(a)*radius,y,Math.sin(a)*radius,(float)Math.toDegrees(a),scale));
            }
        }
        return List.copyOf(out);
    }
}
