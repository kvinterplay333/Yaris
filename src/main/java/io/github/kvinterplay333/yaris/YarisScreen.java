package io.github.kvinterplay333.yaris;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import java.util.*;
public final class YarisScreen extends Screen {
    private final Screen parent;
    private String status="";
    private int page=0;
    public YarisScreen(Screen parent) { super(Component.literal("Yaris")); this.parent=parent; }
    private void button(String label,int row,Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label),b->{
            try { action.run(); YarisClient.save(); } catch(Exception e) { status=e.getMessage(); }
            rebuildWidgets();
        }).bounds(width/2-105,12+row*Math.max(12,Math.min(23,(height-24)/12)),210,Math.max(11,Math.min(20,(height-24)/12-1))).build());
    }
    private void run(IOAction action) { try { action.run(); status=""; } catch(Exception e) { status=String.valueOf(e.getMessage()); } }
    private interface IOAction { void run() throws Exception; }
    private String next(List<String> list,String current) { return list.isEmpty()?"":list.get((list.indexOf(current)+1)%list.size()); }
    @Override protected void init() {
        var s=YarisClient.settings;
        if(page==1){
            String[] targets={"world","blocks","mobs","players","items","camera","hand","hud"};
            for(int i=0;i<targets.length;i++){String t=targets[i];button(t+": "+s.targets.contains(t),i,()->{if(!s.targets.remove(t))s.targets.add(t);});}
            button("Back",10,()->page=0);return;
        }
        if(page==2){
            button("Scale: "+s.modelScale,0,()->s.modelScale=s.modelScale>=3?.25f:s.modelScale+.25f);
            button("Radius: "+s.radius,1,()->s.radius=s.radius>=20?1:s.radius+1);
            button("Speed: "+s.speed,2,()->s.speed=s.speed>=3?.25f:s.speed+.25f);
            button("Lifetime: "+s.lifetime,3,()->s.lifetime=s.lifetime>=10?1:s.lifetime+1);
            button("Sensitivity: "+Math.round(s.sensitivity*100)+"%",4,()->s.sensitivity=s.sensitivity>=.99f?.1f:Math.min(1,s.sensitivity+.1f));
            button("Wireframe: "+s.wireframe,5,()->s.wireframe=!s.wireframe);
            button("Model color: #"+String.format("%06X",s.modelColor&0xFFFFFF),6,()->{
                int[] colors={0xB464FF,0xFFFFFF,0xFF4040,0x40FF80,0x409FFF,0xFFD040};
                int i=0;while(i<colors.length&&colors[i]!=s.modelColor)i++;
                s.modelColor=colors[(i+1)%colors.length];
            });
            button("Back",10,()->page=0);return;
        }
        button("Yaris: "+s.enabled,0,()->run(YarisClient::toggle));
        button("Music: "+s.song,1,()->run(()->{s.song=next(YarisClient.songs(),s.song);if(s.enabled)YarisClient.playSelected();}));
        button("Model: "+s.model,2,()->run(()->{String n=next(YarisClient.models(),s.model);if(!n.isEmpty())YarisClient.loadModel(n);}));
        button("Effect targets",3,()->page=1);
        button("Shake: "+s.shake,4,()->s.shake=!s.shake);
        button("Intensity: "+Math.round(s.intensity*100)+"%",5,()->s.intensity=s.intensity>=.99f?.1f:Math.min(1,s.intensity+.1f));
        button("Loop: "+s.loop,6,()->{s.loop=!s.loop;if(s.enabled)run(YarisClient::playSelected);});
        button("Volume: "+Math.round(s.volume*100)+"%",7,()->{s.volume=s.volume>=.99f?0:Math.min(1,s.volume+.1f);if(s.enabled)run(YarisClient::playSelected);});
        button("Squash: "+s.squash,8,()->s.squash=!s.squash);
        button("Model mode: "+s.modelMode,9,()->s.modelMode=s.modelMode.equals("floating")?"orbit":s.modelMode.equals("orbit")?"particles":"floating");
        button("Models: "+s.modelCount,10,()->s.modelCount=s.modelCount>=64?4:s.modelCount+4);
        button("Advanced model settings",11,()->page=2);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void render(net.minecraft.client.gui.GuiGraphics graphics,int mouseX,int mouseY,float partialTick){
        super.render(graphics,mouseX,mouseY,partialTick);
        String message=status.isEmpty()?YarisClient.AUDIO.error():status;
        if(!message.isEmpty())graphics.drawCenteredString(font,font.plainSubstrByWidth(message,Math.max(1,width-12)),width/2,height-10,0xFFFF7777);
    }
    @Override public void onClose() { if(minecraft!=null)minecraft.setScreen(parent); }
}
