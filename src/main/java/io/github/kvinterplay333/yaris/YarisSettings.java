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
    public String song="", model="", modelMode="floating";
    public int modelCount=12;
    public float modelScale=1, radius=5, lifetime=3, sensitivity=.5f;
    public Set<String> targets=new HashSet<>(Set.of("mobs"));
    public static YarisSettings load(Path path) throws IOException {
        if(!Files.exists(path)) { var s=new YarisSettings(); s.save(path); return s; }
        try(var reader=Files.newBufferedReader(path)) {
            var s=JSON.fromJson(reader,YarisSettings.class);
            if(s==null) throw new IOException("Empty config");
            return s;
        } catch(com.google.gson.JsonParseException e) { throw new IOException("Invalid config",e); }
    }
    public void save(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        try(var writer=Files.newBufferedWriter(path)) { JSON.toJson(this,writer); }
    }
}
