package io.github.kvinterplay333.yaris;
public final class VisualMotion {
    public record Transform(float x,float y,float z,float yaw,float scaleX,float scaleY,float scaleZ) {}
    public static Transform sample(double seconds,float bass,float intensity,float speed,boolean shake,boolean squash,int index) {
        double phase=seconds*speed*8+index*1.618;
        float a=Math.max(0,Math.min(1,bass))*Math.max(0,Math.min(1,intensity));
        float wave=(float)Math.sin(phase)*a;
        return new Transform(shake?wave*.2f:0,shake?Math.abs(wave)*.15f:0,0,shake?wave*15:0,squash?1+wave*.4f:1,squash?1-wave*.35f:1,squash?1+wave*.4f:1);
    }
}
