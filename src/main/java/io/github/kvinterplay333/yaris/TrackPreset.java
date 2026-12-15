package io.github.kvinterplay333.yaris;
import java.util.*;
public record TrackPreset(String mode,float intensity,float speed,float gain,float floor,float width,float height,float roll,float saturation,boolean shake,boolean squash,Set<String> targets) {
    public TrackPreset {
        if (targets != null) {
            targets = new HashSet<>(targets);
            targets.remove(null);
            if (targets.remove("camera")) targets.add("world");
            targets = Set.copyOf(targets);
        }
        if (!Float.isFinite(intensity)) intensity=.5f;
        if (!Float.isFinite(speed)) speed=1;
        if (!Float.isFinite(gain)) gain=1;
        if (!Float.isFinite(floor)) floor=0;
        if (!Float.isFinite(width)) width=.65f;
        if (!Float.isFinite(height)) height=.55f;
        if (!Float.isFinite(roll)) roll=3;
        if (!Float.isFinite(saturation)) saturation=1;
    }

    public static final String DEALER="Niko B — Why’s this dealer?", FIRE="Ты горишь как огонь 2", BURGER="Иван Золо — Бургер 2 бургер 3";
    public static final Map<String,TrackPreset> BUILTIN=Map.of(
        DEALER,new TrackPreset("yaris",.4f,.5f,.75f,0,.85f,.65f,0,1,true,true,Set.of("world","mobs","players"))
    );
    public static TrackPreset capture(YarisSettings s){
        return new TrackPreset(s.effectMode,s.intensity,s.speed,s.bassGain,s.bassFloor,s.widthStrength,s.heightStrength,s.rollStrength,s.saturation,s.shake,s.squash,new HashSet<>(s.targets));
    }
    public void apply(YarisSettings s){
        s.effectMode=mode;s.intensity=intensity;s.speed=speed;s.bassGain=gain;s.bassFloor=floor;
        s.widthStrength=width;s.heightStrength=height;s.rollStrength=roll;s.saturation=saturation;
        s.shake=shake;s.squash=squash;if(targets!=null)s.targets=new HashSet<>(targets);s.validate();
    }
    public static String detect(String file){
        if(file==null)return "";
        String n=java.text.Normalizer.normalize(file,java.text.Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]","");
        if(n.contains("whysthisdealer")||n.contains("whysthatdealer")||n.contains("bouncingyaris")||n.contains("bouncyyaris"))return DEALER;
        if(n.contains("тыгоришькакогонь2")||n.contains("tygorishkakogon2"))return FIRE;
        if(n.contains("бургер2бургер3")||n.contains("burger2burger3"))return BURGER;
        return "";
    }
    public static void applyForSong(YarisSettings s){
        if(!s.autoTrackPreset||s.song.isBlank())return;
        TrackPreset preset=s.trackPresets.get(s.song);
        if(preset==null)preset=BUILTIN.get(detect(s.song));
        if(preset!=null)preset.apply(s);
    }
}
