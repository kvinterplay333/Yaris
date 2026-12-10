package io.github.kvinterplay333.yaris;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import java.util.*;
public final class YarisScreen extends Screen {
    private final Screen parent;
    private String status="";
    public YarisScreen(Screen parent) { super(Component.literal("Yaris")); this.parent=parent; }
    private void button(String label,int row,Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label),b->{
            try { action.run(); YarisClient.save(); } catch(Exception e) { status=e.getMessage(); }
            rebuildWidgets();
        }).bounds(width/2-105,24+row*23,210,20).build());
    }
    private void run(IOAction action) { try { action.run(); status=""; } catch(Exception e) { status=String.valueOf(e.getMessage()); } }
    private interface IOAction { void run() throws Exception; }
    private String next(List<String> list,String current) { return list.isEmpty()?"":list.get((list.indexOf(current)+1)%list.size()); }
    @Override protected void init() {
        var s=YarisClient.settings;
        button("Yaris: "+s.enabled,0,()->run(YarisClient::toggle));
        button("WAV: "+s.song,1,()->run(()->{s.song=next(YarisClient.songs(),s.song);if(s.enabled)YarisClient.playSelected();}));
        button("OBJ: "+s.model,2,()->run(()->{String n=next(YarisClient.models(),s.model);if(!n.isEmpty())YarisClient.loadModel(n);}));
        button("Camera: "+s.targets.contains("camera"),3,()->{if(!s.targets.remove("camera"))s.targets.add("camera");});
        button("Shake: "+s.shake,4,()->s.shake=!s.shake);
        button("Intensity: "+Math.round(s.intensity*100)+"%",5,()->s.intensity=s.intensity>=.99f?.1f:Math.min(1,s.intensity+.1f));
        button("Loop: "+s.loop,6,()->{s.loop=!s.loop;if(s.enabled)run(YarisClient::playSelected);});
        button("Volume: "+Math.round(s.volume*100)+"%",7,()->{s.volume=s.volume>=.99f?0:Math.min(1,s.volume+.1f);if(s.enabled)run(YarisClient::playSelected);});
        button(status.isEmpty()?"Done":status,8,this::onClose);
    }
    @Override public void onClose() { if(minecraft!=null)minecraft.setScreen(parent); }
}
