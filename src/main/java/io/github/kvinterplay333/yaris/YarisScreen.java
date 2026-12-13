package io.github.kvinterplay333.yaris;
import net.minecraft.client.gui.screens.Screen;

import net.minecraft.network.chat.Component;
import java.util.*;
public final class YarisScreen extends Screen {
    private final Screen parent;
    private String status="";
    private int page=0;
    private static final java.util.concurrent.atomic.AtomicBoolean ANALYZING=new java.util.concurrent.atomic.AtomicBoolean();
    private void analyzeTrack(String named){
        if(!ANALYZING.compareAndSet(false,true)){status="Анализ уже выполняется";return;}
        try{
            var s=YarisClient.settings;
            String song=s.song;
            var songs=YarisClient.songs();
            if(!named.isEmpty()&&!named.equals(TrackPreset.detect(song))){
                song=songs.stream().filter(n->named.equals(TrackPreset.detect(n))).findFirst().orElseThrow(()->new IllegalStateException("Нет файла песни в Sounds"));
            }
            if(song.isBlank())throw new IllegalStateException("Сначала выбери песню");
            final String selected=song;
            var file=LocalAssets.resolve(YarisClient.ROOT.resolve("Sounds"),selected);
            String dealerName=songs.stream().filter(n->TrackPreset.DEALER.equals(TrackPreset.detect(n))).findFirst().orElse("");
            var dealer=dealerName.isBlank()?null:LocalAssets.resolve(YarisClient.ROOT.resolve("Sounds"),dealerName);
            var snapshot=new YarisSettings();snapshot.saturation=s.saturation;snapshot.targets=new HashSet<>(s.targets);
            var mc=net.minecraft.client.Minecraft.getInstance();
            status="Анализ баса и темпа...";
            Thread thread=new Thread(()->{
                try{
                    var result=TrackAnalyzer.recommend(file,dealer,snapshot);
                    mc.execute(()->{
                        try{
                            var cfg=YarisClient.settings;
                            cfg.trackPresets.put(selected,result.preset());
                            if(cfg.song.equals(selected))result.preset().apply(cfg);
                            YarisClient.save();
                            status=(result.stats().bpm()>0?"~"+Math.round(result.stats().bpm())+" BPM":"Темп не определён")+"; бас "+Math.round(result.stats().bass90()*100)+"%; "+(result.calibrated()?"Dealer":"без эталона")+"; сохранено";
                            init();
                        }catch(Exception e){status=String.valueOf(e.getMessage());}finally{ANALYZING.set(false);}
                    });
                }catch(Exception e){mc.execute(()->{status="Ошибка анализа: "+e.getMessage();ANALYZING.set(false);});}
            },"Yaris track analysis");
            thread.setDaemon(true);thread.start();
        }catch(Exception e){status=String.valueOf(e.getMessage());ANALYZING.set(false);}
    }
    private record Tile(String label,int row,Runnable action){}
    private final List<Tile> tiles=new ArrayList<>();
    private int tileHeight(){return Math.max(10,Math.min(24,(height-64)/12));}
    private int tileY(int row){return 43+row*tileHeight();}
    public YarisScreen(Screen parent) { super(Component.literal("Yaris")); this.parent=parent; }
    private void button(String label,int row,Runnable action) {
        tiles.add(new Tile(label.replace(": true",": Вкл").replace(": false",": Выкл"),row,action));
    }
    private static String targetName(String t){return switch(t){case "world"->"Весь мир";case "blocks"->"Блоки";case "mobs"->"Мобы";case "players"->"Игроки";case "items"->"Предметы";case "camera"->"Камера";case "hand"->"Рука";case "hud"->"Интерфейс";default->t;};}
    private static String modeName(String t){return switch(t){case "floating"->"Парение";case "orbit"->"Орбита";case "particles"->"Частицы";default->t;};}
    private static String effectName(String mode){return switch(mode){case "yaris"->"Bouncy Yaris";case "bounce"->"Пружина";case "stretch"->"Растяжение";case "pulse"->"Пульсация";case "twist"->"Скручивание";default->"Классический";};}
    private static String hint(String label){
        String key=label.split(":",2)[0];
        return switch(key){
            case "Yaris"->"Включает музыку и эффекты";
            case "Музыка"->"Выбор трека из папки Sounds";
            case "Модель"->"Выбор 3D-модели из папки Models";
            case "Цели эффектов"->"Выбор объектов для кача и жмыха";
            case "Кач"->"Покачивание под музыку";
            case "Жмых"->"Шире и ниже при ударе баса";
            case "Интенсивность"->"Сила жмыха и кача";
            case "Насыщенность мира"->"0 — чёрно-белый мир, 1 — обычный, 5 — яркие цвета";
            case "Повтор"->"Повторять выбранную музыку";
            case "Громкость"->"Громкость музыки";
            case "Размер"->"Масштаб 3D-моделей";
            case "Радиус"->"Расстояние появления моделей";
            case "Скорость"->"Скорость анимации";
            case "Время жизни"->"Время существования частиц";
            case "Чувствительность"->"Порог реакции частиц на бас";
            case "Каркас"->"Показывать рёбра полигонов";
            case "Цвет модели"->"Цвет модели без материала";
            case "Режим моделей"->"Парение, орбита или частицы";
            case "Количество моделей"->"Число отображаемых моделей";
            case "Настройки моделей"->"Размер, радиус и другие параметры";
            case "Эффекты"->"Режим жмыха и настройка баса";
            case "Режим эффекта"->"Форма деформации объектов";
            case "Усиление баса"->"Усиливает реакцию на тихие удары";
            case "Порог баса"->"Игнорировать слабые звуки";
            case "Ширина"->"Сила растяжения по ширине";
            case "Высота"->"Сила изменения высоты";
            case "Наклон"->"Амплитуда кача в градусах";
            case "Все цели"->"Включить или выключить все цели";
            case "Пресет Bouncy Yaris"->"Резкий жмых и упругий отскок под бит";
            case "Сброс эффектов"->"Вернуть исходные параметры жмыха";
            case "Автонастройка трека"->"Анализ PCM, баса и темпа; сохранение в config.json";
            case "Пресеты треков"->"Готовые и собственные настройки под музыку";
            case "Автопресет"->"Подбирать пресет при выборе песни";
            case "Сохранить для трека"->"Запомнить эффекты текущей песни в config.json";
            case "Загрузить для трека"->"Применить сохранённые настройки песни";
            case "Удалить свой пресет"->"Удалить настройки песни, оставить заводской пресет";
            case "Назад"->"Вернуться в главное меню";
            default->"Включить или выключить эффект для этой цели";
        };
    }
    private void run(IOAction action) { try { action.run(); status=""; } catch(Exception e) { status=String.valueOf(e.getMessage()); } }
    private interface IOAction { void run() throws Exception; }
    private String next(List<String> list,String current) { return list.isEmpty()?"":list.get((list.indexOf(current)+1)%list.size()); }
    @Override protected void init() {
        tiles.clear();
        var s=YarisClient.settings;
        if(page==1){
            String[] targets={"world","blocks","mobs","players","items","camera","hand","hud"};
            for(int i=0;i<targets.length;i++){String t=targets[i];button(targetName(t)+": "+s.targets.contains(t),i,()->{if(!s.targets.remove(t))s.targets.add(t);});}
            button("Все цели",8,()->{if(s.targets.size()==targets.length)s.targets.clear();else s.targets.addAll(Arrays.asList(targets));});
            button("Эффекты",9,()->page=3);
            button("Назад",10,()->page=0);return;
        }
        if(page==3){
            button("Режим эффекта: "+effectName(s.effectMode),0,()->s.effectMode=next(List.of("classic","bounce","stretch","pulse","twist","yaris"),s.effectMode));
            button("Усиление баса: "+String.format("%.2f",s.bassGain),1,()->s.bassGain=s.bassGain>=4?.25f:s.bassGain+.25f);
            button("Порог баса: "+Math.round(s.bassFloor*100)+"%",2,()->s.bassFloor=s.bassFloor>=.79f?0:Math.min(.8f,s.bassFloor+.05f));
            button("Ширина: "+Math.round(s.widthStrength*100)+"%",3,()->s.widthStrength=s.widthStrength>=1.49f?0:Math.min(1.5f,s.widthStrength+.1f));
            button("Высота: "+Math.round(s.heightStrength*100)+"%",4,()->s.heightStrength=s.heightStrength>=.89f?0:Math.min(.9f,s.heightStrength+.1f));
            button("Наклон: "+Math.round(s.rollStrength)+"°",5,()->s.rollStrength=s.rollStrength>=30?0:Math.min(30,s.rollStrength+3));
            button("Скорость: "+s.speed,6,()->s.speed=s.speed>=3?.25f:s.speed+.25f);
            button("Пресет Bouncy Yaris",7,()->{s.effectMode="yaris";s.squash=true;s.shake=true;s.intensity=.4f;s.bassGain=.75f;s.bassFloor=0;s.widthStrength=.85f;s.heightStrength=.65f;s.rollStrength=0;s.speed=.5f;});
            button("Сброс эффектов",8,()->{s.effectMode="classic";s.bassGain=1;s.bassFloor=0;s.widthStrength=.65f;s.heightStrength=.55f;s.rollStrength=3;s.speed=1;});
            button("Насыщенность мира: "+String.format(java.util.Locale.ROOT,"%.1f",s.saturation),9,()->{});
            button("Назад",10,()->page=1);
            button("Пресеты треков",11,()->page=4);return;
        }
        if(page==4){
            button("Ты горишь как огонь 2",0,()->analyzeTrack(TrackPreset.FIRE));
            button("Иван Золо — Бургер 2 бургер 3",1,()->analyzeTrack(TrackPreset.BURGER));
            button("Niko B — Why’s this dealer?",2,()->TrackPreset.BUILTIN.get(TrackPreset.DEALER).apply(s));
            button("Автопресет: "+s.autoTrackPreset,3,()->s.autoTrackPreset=!s.autoTrackPreset);
            button("Сохранить для трека",4,()->run(()->{if(s.song.isBlank())throw new IllegalStateException("Сначала выбери песню");s.trackPresets.put(s.song,TrackPreset.capture(s));}));
            button("Загрузить для трека",5,()->run(()->{var p=s.trackPresets.get(s.song);if(p==null)p=TrackPreset.BUILTIN.get(TrackPreset.detect(s.song));if(p==null)throw new IllegalStateException("Нет пресета для этой песни");p.apply(s);}));
            button("Удалить свой пресет",6,()->s.trackPresets.remove(s.song));
            button("Автонастройка трека",7,()->analyzeTrack(""));
            button("Назад",10,()->page=3);return;
        }
        if(page==2){
            button("Размер: "+s.modelScale,0,()->s.modelScale=s.modelScale>=3?.25f:s.modelScale+.25f);
            button("Радиус: "+s.radius,1,()->s.radius=s.radius>=20?1:s.radius+1);
            button("Скорость: "+s.speed,2,()->s.speed=s.speed>=3?.25f:s.speed+.25f);
            button("Время жизни: "+s.lifetime,3,()->s.lifetime=s.lifetime>=10?1:s.lifetime+1);
            button("Чувствительность: "+Math.round(s.sensitivity*100)+"%",4,()->s.sensitivity=s.sensitivity>=.99f?.1f:Math.min(1,s.sensitivity+.1f));
            button("Каркас: "+s.wireframe,5,()->s.wireframe=!s.wireframe);
            button("Цвет модели: #"+String.format("%06X",s.modelColor&0xFFFFFF),6,()->{
                int[] colors={0xB464FF,0xFFFFFF,0xFF4040,0x40FF80,0x409FFF,0xFFD040};
                int i=0;while(i<colors.length&&colors[i]!=s.modelColor)i++;
                s.modelColor=colors[(i+1)%colors.length];
            });
            button("Назад",10,()->page=0);return;
        }
        button("Yaris: "+s.enabled,0,()->run(YarisClient::toggle));
        button("Музыка: "+s.song,1,()->run(()->{s.song=next(YarisClient.songs(),s.song);TrackPreset.applyForSong(s);if(s.enabled)YarisClient.playSelected();}));
        button("Модель: "+s.model,2,()->run(()->{String n=next(YarisClient.models(),s.model);if(!n.isEmpty())YarisClient.loadModel(n);}));
        button("Цели эффектов",3,()->page=1);
        button("Кач: "+s.shake,4,()->s.shake=!s.shake);
        button("Интенсивность: "+Math.round(s.intensity*100)+"%",5,()->s.intensity=s.intensity>=.99f?0:Math.min(1,s.intensity+.1f));
        button("Повтор: "+s.loop,6,()->{s.loop=!s.loop;if(s.enabled)run(YarisClient::playSelected);});
        button("Громкость: "+Math.round(s.volume*100)+"%",7,()->{s.volume=s.volume>=.99f?0:Math.min(1,s.volume+.1f);if(s.enabled)run(YarisClient::playSelected);});
        button("Жмых: "+s.squash,8,()->s.squash=!s.squash);
        button("Режим моделей: "+modeName(s.modelMode),9,()->s.modelMode=s.modelMode.equals("floating")?"orbit":s.modelMode.equals("orbit")?"particles":"floating");
        button("Количество моделей: "+s.modelCount,10,()->s.modelCount=s.modelCount>=64?4:s.modelCount+4);
        button("Настройки моделей",11,()->page=2);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void render(net.minecraft.client.gui.GuiGraphics graphics,int mouseX,int mouseY,float partialTick){
        int left=width/2-125,right=width/2+125;
        graphics.fill(0,0,width,height,0xA0100C19);
        graphics.fill(left,5,right,height-5,0xFF171320);
        graphics.fill(left,5,right,7,0xFFB464FF);
        graphics.drawString(font,"Y A R I S",left+12,14,0xFFE0BCFF);
        graphics.drawString(font,page==0?"УПРАВЛЕНИЕ":page==1?"ЦЕЛИ":page==3?"ЭФФЕКТЫ":page==4?"ПРЕСЕТЫ":"МОДЕЛИ",right-60,14,0xFF9C90AD);
        graphics.fill(left+12,30,right-12,34,0xFF30253E);
        graphics.fill(left+12,30,left+12+(int)((right-left-24)*Math.max(0,Math.min(1,YarisClient.AUDIO.bass()))),34,0xFFB464FF);
        String help="Наведи курсор на настройку";
        for(Tile tile:tiles){
            int y=tileY(tile.row());boolean hover=mouseX>=left+12&&mouseX<right-12&&mouseY>=y&&mouseY<y+tileHeight()-2;
            if(hover)help=hint(tile.label());
            graphics.fill(left+12,y,right-12,y+tileHeight()-2,hover?0xFF50356A:0xFF292237);
            graphics.fill(left+12,y,left+14,y+tileHeight()-2,hover?0xFFE0BCFF:0xFF7951A8);
            if(page==3&&tile.row()==9){int start=left+14;int end=start+Math.round((right-left-26)*YarisClient.settings.saturation/5f);graphics.fill(start,y,Math.max(start,end),y+tileHeight()-2,0xFF684096);}
            graphics.drawString(font,font.plainSubstrByWidth(tile.label(),right-left-40),left+20,y+Math.max(0,(tileHeight()-10)/2),0xFFF2E9FF);
        }
        graphics.drawCenteredString(font,font.plainSubstrByWidth(help,Math.max(1,width-12)),width/2,height-20,0xFFE0BCFF);
        String message=status.isEmpty()?YarisClient.AUDIO.error():status;
        if(!message.isEmpty())graphics.drawCenteredString(font,font.plainSubstrByWidth(message,Math.max(1,width-12)),width/2,height-10,0xFFFF7777);
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){
        if(event.button()==0&&event.x()>=width/2-113&&event.x()<width/2+113){
            for(Tile tile:List.copyOf(tiles)){int y=tileY(tile.row());if(event.y()>=y&&event.y()<y+tileHeight()-2){try{if(page==3&&tile.row()==9){double fraction=(event.x()-(width/2-113))/225.0;YarisClient.settings.saturation=Math.round(Math.max(0,Math.min(1,fraction))*50)/10f;}else tile.action().run();YarisClient.save();}catch(Exception e){status=String.valueOf(e.getMessage());}init();return true;}}
        }
        return super.mouseClicked(event,doubleClick);
    }
    @Override public void onClose() { if(minecraft!=null)minecraft.setScreen(parent); }
}
