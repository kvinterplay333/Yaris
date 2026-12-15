package io.github.kvinterplay333.yaris;
public final class VisualMotion {
    public record Transform(float x,float y,float z,float yaw,float scaleX,float scaleY,float scaleZ) {}
    public static Transform sample(double seconds,float bass,float intensity,float speed,boolean shake,boolean squash,int index) {
        var s=YarisClient.settings;
        float a=Math.max(0,Math.min(1,(bass-s.bassFloor)*s.bassGain))*Math.max(0,Math.min(1,intensity));
        float wave=(float)Math.sin(seconds*speed*8+index*1.618)*a;
        float x=1,y=1,z=1,roll=shake?wave*s.rollStrength:0;
        if(squash){
            switch(s.effectMode){
                case "yaris" -> {
                    float beat=YarisClient.AUDIO.bounce(speed,s.bassFloor)*Math.max(0,Math.min(1,intensity))*Math.min(2,s.bassGain);
                    x=z=1+beat*s.widthStrength*1.35f;
                    y=1-beat*s.heightStrength*1.25f;
                    roll=shake?beat*s.rollStrength*.6f:0;
                }
                case "bounce" -> {float b=wave;x=z=1+b*s.widthStrength*.6f;y=1-b*s.heightStrength;}
                case "stretch" -> {x=z=1-a*s.heightStrength;y=1+a*s.widthStrength;}
                case "pulse" -> {x=y=z=1+a*s.widthStrength;}
                case "twist" -> {x=1+a*s.widthStrength;z=1-a*s.heightStrength;y=1-a*s.heightStrength*.5f;if(shake)roll+=wave*s.rollStrength;}
                default -> {x=z=1+a*s.widthStrength;y=1-a*s.heightStrength;}
            }
        }
        return new Transform(0,0,0,Math.max(-60,Math.min(60,roll)),Math.max(.1f,Math.min(8,x)),Math.max(.1f,Math.min(8,y)),Math.max(.1f,Math.min(8,z)));
    }
}
