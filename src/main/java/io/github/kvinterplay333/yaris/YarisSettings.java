package io.github.kvinterplay333.yaris;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.io.*;
import java.util.*;
public final class YarisSettings {
    private static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    public boolean enabled=false, shake=true, squash=true, loop=true;
    public float intensity=.5f, speed=1, volume=.7f;
    public float saturation=1;
    public boolean autoTrackPreset=true;
    public Map<String,TrackPreset> trackPresets=new LinkedHashMap<>();
    public String effectMode="classic";
    public float bassGain=1, bassFloor=0, widthStrength=.65f, heightStrength=.55f, rollStrength=3;
    public String song="", model="", modelMode="floating";
    public int modelCount=12;
    public int modelColor=0xB464FF;
    public boolean wireframe=false;
    public float modelScale=1, radius=5, lifetime=3, sensitivity=.5f;
    public Set<String> targets=new HashSet<>(Set.of("mobs"));
    private transient boolean preserveFile;

    static YarisSettings afterLoadFailure() {
        var settings = new YarisSettings();
        settings.preserveFile = true;
        return settings;
    }

    public static YarisSettings load(Path path) throws IOException {
        if(!Files.exists(path)) { var s=new YarisSettings(); s.save(path); return s; }
        try(var reader=Files.newBufferedReader(path)) {
            var s=JSON.fromJson(reader,YarisSettings.class);
            if(s==null) throw new IOException("Empty config");
            s.validate();
            return s;
        } catch(com.google.gson.JsonParseException | IllegalStateException | NumberFormatException e) { throw new IOException("Invalid config",e); }
    }
    private static float clamp(float x,float min,float max,float fallback){return Float.isFinite(x)?Math.max(min,Math.min(max,x)):fallback;}
    public void validate(){
        if(trackPresets==null)trackPresets=new LinkedHashMap<>();
        trackPresets.entrySet().removeIf(e->e.getKey()==null||e.getValue()==null);
        if(effectMode==null||!Set.of("classic","bounce","stretch","pulse","twist","yaris").contains(effectMode))effectMode="classic";
        bassGain=clamp(bassGain,.25f,4,1);bassFloor=clamp(bassFloor,0,.8f,0);
        widthStrength=clamp(widthStrength,0,1.5f,.65f);heightStrength=clamp(heightStrength,0,.9f,.55f);rollStrength=clamp(rollStrength,0,30,3);
        saturation=clamp(saturation,0,5,1);intensity=clamp(intensity,0,1,.5f);speed=clamp(speed,.1f,5,1);volume=clamp(volume,0,1,.7f);
        modelScale=clamp(modelScale,.05f,10,1);radius=clamp(radius,.1f,50,5);lifetime=clamp(lifetime,.1f,30,3);sensitivity=clamp(sensitivity,0,1,.5f);
        modelCount=Math.max(1,Math.min(128,modelCount));
        if(song==null)song="";if(model==null)model="";
        if(modelMode==null||!Set.of("floating","orbit","particles").contains(modelMode))modelMode="floating";
        if(targets==null)targets=new HashSet<>(Set.of("mobs"));
        targets.remove(null);
        targets.retainAll(Set.of("world","blocks","mobs","players","items","camera","hand","hud"));
        if (targets.remove("camera")) targets.add("world");
    }
    public void save(Path path) throws IOException {
        path = path.toAbsolutePath();
        Files.createDirectories(path.getParent());
        if (preserveFile && !Files.notExists(path)) {
            Path backup = path.resolveSibling("config-" + UUID.randomUUID() + ".bak");
            Files.copy(path, backup);
            System.err.println("[Yaris] Previous config preserved in " + backup.getFileName());
            preserveFile = false;
        }
        validate();
        Path temp=Files.createTempFile(path.getParent(),"yaris-",".tmp");
        try {
            try(var writer=Files.newBufferedWriter(temp)) { JSON.toJson(this,writer); }
            try { Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
            catch(AtomicMoveNotSupportedException e){Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);}
            preserveFile = false;
        } catch (com.google.gson.JsonIOException | IllegalArgumentException e) {
            throw new IOException("Не удалось записать настройки", e);
        } finally {Files.deleteIfExists(temp);}
    }
}
