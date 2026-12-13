package io.github.kvinterplay333.yaris;
import java.util.*;
public record TrackPreset(String mode,float intensity,float speed,float gain,float floor,float width,float height,float roll,float saturation,boolean shake,boolean squash,Set<String> targets) {
    public static final String DEALER="Niko B — Why’s this dealer?", FIRE="Ты горишь как огонь 2", BURGER="Иван Золо — Бургер 2 бургер 3";
    public static final Map<String,TrackPreset> BUILTIN=Map.of(
        DEALER,new TrackPreset("yaris",.4f,.5f,.75f,0,.85f,.65f,0,1,true,true,Set.of("world","mobs","players")),
        FIRE,new TrackPreset("yaris",.8f,.9f,1.25f,.05f,.75f,.5f,3,1.5f,true,true,Set.of("world","mobs","players")),
        BURGER,new TrackPreset("yaris",1,1.25f,1.7f,.04f,1.05f,.75f,5,2,true,true,Set.of("world","mobs","players","items"))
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
