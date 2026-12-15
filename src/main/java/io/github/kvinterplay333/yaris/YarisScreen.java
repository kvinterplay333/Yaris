package io.github.kvinterplay333.yaris;

import io.github.kvinterplay333.yaris.StudioLayout.Box;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.*;

import static io.github.kvinterplay333.yaris.StudioArt.*;
import static io.github.kvinterplay333.yaris.StudioArt.Icon.*;

public final class YarisScreen extends Screen {
    private enum Page {
        MUSIC_TAB("Музыка", MUSIC), EFFECTS("Эффекты", FX), TARGETS("Цели", TARGET),
        MODELS("Модели", CUBE), PRESETS("Пресеты", PRESET);

        final String label;
        final Icon icon;
        Page(String label, Icon icon) { this.label = label; this.icon = icon; }
    }

    private enum Picker { SONG, MODEL }
    @FunctionalInterface private interface Draw { void paint(StudioArt art, boolean hot); }
    @FunctionalInterface private interface Command { void run(int direction) throws IOException; }
    @FunctionalInterface private interface Change { void run() throws IOException; }
    private record Control(Box box, Supplier<String> hint, Draw draw, Command click, DoubleConsumer slide) {
        boolean adjustable() { return slide != null || click instanceof Step; }
    }
    @FunctionalInterface private interface Step extends Command {}

    private static final String[] TARGETS = {"world", "blocks", "mobs", "players", "items", "hand", "hud"};
    private static final String[] TARGET_NAMES = {"Мир и камера", "Блок-сущности", "Мобы", "Игроки", "Предметы", "Рука", "Интерфейс"};
    private static final int[] COLORS = {0xb464ff, 0x6ceac6, 0xffffff, 0xff4040, 0x40ff80, 0x409fff, 0xffd040};
    private final Screen parent;
    private final YarisSettings s = YarisClient.settings;
    private final List<Control> controls = new ArrayList<>();
    private final float[] levels = new float[78];
    private int cursor, focus = -1, offset;
    private Page page = Page.MUSIC_TAB;
    private Picker picker;
    private List<String> files = List.of();
    private StudioLayout layout;
    private Control drag;
    private boolean dirty, failed;
    private String message = "";
    private long messageUntil;

    public YarisScreen(Screen parent) {
        super(Component.literal("Yaris"));
        this.parent = parent;
    }

    @Override protected void init() {
        layout = StudioLayout.fit(width, height);
        drag = null;
        commit();
        rebuild();
    }

    private void rebuild() {
        if (drag!=null) { drag=null; commit(); }
        controls.clear();
        focus = -1;
        Box power = layout.power();
        add(power, "Включить музыку и эффекты", (a,h) -> {
            a.card(power, s.enabled ? (h ? 0xff9affdc : MINT) : (h ? HOVER : TILE));
            a.rect(power.x()+7, power.cy()-2, 4, 4, s.enabled ? DARK : MUTED);
            a.text(s.enabled ? "Включено" : "Выключено", power.x()+16, power.cy(), s.enabled ? DARK : WHITE);
        }, change(YarisClient::toggle));
        icon(layout.close(), CLOSE, "Закрыть · Esc", d -> onClose(), false);

        Page[] pages = Page.values();
        for (int i=0; i<pages.length; i++) {
            Page tab = pages[i];
            Box b = layout.tabs().column(i, pages.length);
            add(b, tab.label + " · " + (i+1), (a,h) -> {
                boolean active = tab == page;
                a.card(b, active ? 0xff38335d : h ? HOVER : 0xff191e30);
                boolean showIcon = layout.width()>=394 && b.w() >= a.width(tab.label)+23;
                int color = active ? WHITE : h ? WHITE : MUTED;
                if (showIcon) {
                    int left = b.cx() - (a.width(tab.label)+13)/2;
                    a.glyph(tab.icon, left+3, b.cy(), 1, active ? LILAC : MUTED);
                    a.text(tab.label, left+13, b.cy(), color);
                } else {
                    String label = a.width(tab.label)>b.w()-8 && tab==Page.EFFECTS ? "Эффект" : tab.label;
                    a.center(b, label, color);
                }
                if (active) a.rect(b.x()+5, b.bottom()-2, b.w()-10, 2, LILAC);
            }, d -> open(tab));
        }
        if (picker != null) buildFiles();
        else switch (page) {
            case MUSIC_TAB -> music();
            case EFFECTS -> effects();
            case TARGETS -> targets();
            case MODELS -> models();
            case PRESETS -> presets();
        }
    }

    private void open(Page tab) {
        page = tab;
        picker = null;
        files = List.of();
        rebuild();
    }

    private void add(Box box, String hint, Draw draw, Command click) {
        controls.add(new Control(box, () -> hint, draw, click, null));
    }

    private Command change(Change action) {
        return direction -> {
            dirty = true;
            action.run();
        };
    }

    private void icon(Box b, Icon icon, String hint, Command click, boolean accent) {
        add(b, hint, (a,h) -> {
            a.card(b, accent ? h ? 0xff92f8de : MINT : h ? HOVER : TILE);
            a.glyph(icon, b.cx(), b.cy(), (icon==BACK || icon==NEXT) && b.w()>=30 ? 2 : 1, accent ? DARK : WHITE);
        }, click);
    }

    private void button(Box b, String label, String hint, int color, Command click) {
        add(b, hint, (a,h) -> {
            a.card(b, h ? HOVER : color == LILAC ? 0xff30294e : TILE);
            a.center(b, label, color);
        }, click);
    }

    private void toggle(Box b, String label, String hint, BooleanSupplier value, Change action) {
        add(b, hint, (a,h) -> a.toggle(b, label, value.getAsBoolean(), h), change(action));
    }

    private void choice(Box b, String label, String hint, Supplier<String> value, Command click) {
        add(b, hint, (a,h) -> {
            a.card(b, h ? HOVER : TILE);
            String v = a.fit(value.get(), b.w()-34-a.width(label));
            int right = b.right()-21-a.width(v);
            a.text(a.fit(label, right-b.x()-12), b.x()+8, b.cy(), MUTED);
            a.text(v, right, b.cy(), WHITE);
            a.glyph(NEXT, b.right()-10, b.cy(), 1, LILAC);
        }, click);
    }

    private void cycle(Box b, String label, String hint, List<String> values, List<String> names,
                       Supplier<String> get, Consumer<String> set) {
        choice(b, label, hint, () -> names.get(Math.max(0,values.indexOf(get.get()))), (Step) d -> {
            set.accept(values.get(Math.floorMod(values.indexOf(get.get()) + d, values.size())));
            dirty = true;
        });
    }

    private void slider(Box b, String label, String hint, float min, float max, float step,
                        Supplier<Float> get, Consumer<Float> set, Function<Float,String> format) {
        Consumer<Float> update = value -> {
            float v = Math.clamp(Math.round(value * 1000) / 1000f, min, max);
            if (get.get() != v) {
                set.accept(v);
                dirty = true;
            }
        };
        controls.add(new Control(b, () -> hint, (a,h) -> {
            float v = get.get();
            a.slider(b, label, format.apply(v), (v-min)/(max-min), h);
        }, d -> update.accept(get.get()+d*step),
                x -> update.accept(StudioLayout.sliderValue(x,b,min,max,step))));
    }

    private static String percent(float n) { return Math.round(n*100) + "%"; }
    private static String number(float n) {
        int scaled = Math.round(n*100);
        if (scaled % 100 == 0) return Integer.toString(scaled/100);
        if (scaled % 10 == 0) return Float.toString(scaled/100f);
        return String.format(Locale.ROOT, "%.2f", n);
    }
    private static String title(String file) {
        int dot = file.lastIndexOf('.');
        return dot > 0 ? file.substring(0, dot) : file;
    }

    private void music() {
        Box hero = layout.row(0,2,5);
        int side = Math.min(34, hero.h()-10);
        Box song = new Box(hero.x(), hero.y(), hero.w()-3*side-12, hero.h());
        controls.add(new Control(song, () -> s.song.isBlank() ? "Выбрать файл из Yaris/Sounds" : s.song,
                (a,h) -> a.album(song, YarisClient.manualPause() ? "На паузе" : YarisClient.AUDIO.playing() ? "Сейчас играет" : "Медиатека",
                        s.song.isBlank() ? "Выбрать трек" : title(s.song), h),
                d -> browse(Picker.SONG), null));
        int x = song.right()+4, y = hero.cy()-side/2;
        icon(new Box(x,y,side,side), BACK, "Предыдущий трек", d -> skip(-1), false);
        Box play = new Box(x+side+4,y,side,side);
        add(play, "Воспроизведение или пауза", (a,h) -> {
            a.card(play,h ? 0xffa0ffdf : MINT);
            a.glyph(YarisClient.AUDIO.playing() && !YarisClient.manualPause() ? PAUSE : PLAY, play.cx(), play.cy(), 2, DARK);
        }, d -> {
            if (s.song.isBlank()) { browse(Picker.SONG); return; }
            if (!s.enabled) { s.enabled = true; dirty = true; }
            YarisClient.togglePlayback();
        });
        icon(new Box(x+2*side+8,y,side,side), NEXT, "Следующий трек", d -> skip(1), false);
        Box row = layout.row(2);
        int volumeWidth = row.w()*2/3-2;
        slider(new Box(row.x(),row.y(),volumeWidth,row.h()), "Громкость", "Громкость без изменения силы эффектов",
                0,1,.01f, () -> s.volume, v -> {
                    s.volume = v;
                    YarisClient.AUDIO.setVolume(v);
                }, YarisScreen::percent);
        toggle(new Box(row.x()+volumeWidth+4,row.y(),row.w()-volumeWidth-4,row.h()),
                "Повтор", "Повторять текущий трек", () -> s.loop, () -> {
                    s.loop = !s.loop;
                    YarisClient.AUDIO.setLoop(s.loop);
                });
        slider(layout.half(3,0), "Интенсивность", "Сила кача и жмыха", 0,1,.01f,
                () -> s.intensity, v -> s.intensity=v, YarisScreen::percent);
        slider(layout.half(3,1), "Насыщенность", "Цвет мира · 0 чёрно-белый · 1 обычный · 5 яркий", 0,5,.1f,
                () -> s.saturation, v -> s.saturation=v, YarisScreen::number);
        toggle(layout.half(4,0), "Кач", "Наклон в такт басу", () -> s.shake, () -> s.shake=!s.shake);
        toggle(layout.half(4,1), "Жмых", "Сжимать и растягивать объекты в такт басу", () -> s.squash, () -> s.squash=!s.squash);
    }

    private void effects() {
        cycle(layout.row(0), "Режим эффекта", "Форма деформации · ПКМ для обратного выбора",
                List.of("classic","bounce","stretch","pulse","twist","yaris"),
                List.of("Классический","Пружина","Растяжение","Пульсация","Скручивание","Bouncy Yaris"),
                () -> s.effectMode, v -> s.effectMode=v);
        slider(layout.half(1,0), "Усиление баса", "Усилить отклик на тихие удары", .25f,4,.05f,
                () -> s.bassGain, v -> s.bassGain=v, YarisScreen::number);
        slider(layout.half(1,1), "Порог баса", "Игнорировать слабые звуки", 0,.8f,.01f,
                () -> s.bassFloor, v -> s.bassFloor=v, YarisScreen::percent);
        slider(layout.half(2,0), "Ширина", "Изменение ширины", 0,1.5f,.01f,
                () -> s.widthStrength, v -> s.widthStrength=v, YarisScreen::percent);
        slider(layout.half(2,1), "Высота", "Изменение высоты", 0,.9f,.01f,
                () -> s.heightStrength, v -> s.heightStrength=v, YarisScreen::percent);
        slider(layout.half(3,0), "Наклон", "Амплитуда кача в градусах", 0,30,1,
                () -> s.rollStrength, v -> s.rollStrength=v, v -> Math.round(v)+"°");
        speed(layout.half(3,1));
        button(layout.half(4,0), "Bouncy Yaris", "Упругий отскок · сохранить цели и цвет мира", LILAC, change(() -> {
            var current = TrackPreset.capture(s);
            TrackPreset.BUILTIN.get(TrackPreset.DEALER).apply(s);
            s.saturation = current.saturation();
            s.targets = new java.util.HashSet<>(current.targets());
        }));
        button(layout.half(4,1), "Сброс эффектов", "Вернуть базовые параметры, сохранив цели", WHITE, change(() -> {
            var targets = s.targets;
            TrackPreset.capture(new YarisSettings()).apply(s);
            s.targets = targets;
        }));
    }

    private void speed(Box b) {
        slider(b, "Скорость", "Общая скорость эффектов и моделей", .1f,5,.05f,
                () -> s.speed, v -> s.speed=v, YarisScreen::number);
    }

    private void targets() {
        toggle(layout.row(0), "Все цели", "Включить или выключить все цели",
                () -> s.targets.containsAll(List.of(TARGETS)), () -> {
            if (s.targets.containsAll(List.of(TARGETS))) s.targets.clear();
            else s.targets.addAll(List.of(TARGETS));
        });
        for (int i=0; i<TARGETS.length; i++) {
            String id = TARGETS[i];
            String hint = switch (id) {
                case "blocks" -> "Сундуки и другие объекты с отдельным рендером";
                case "world" -> "Изменять проекцию всего мира";
                default -> "Кач и жмых · " + TARGET_NAMES[i];
            };
            toggle(layout.half(1+i/2,i%2), TARGET_NAMES[i], hint, () -> s.targets.contains(id),
                    () -> { if (!s.targets.remove(id)) s.targets.add(id); });
        }
        button(layout.half(4,1), "К эффектам", "Настроить движение", LILAC, d -> open(Page.EFFECTS));
    }

    private Box modelRow(int i) { return layout.row(i,1,6); }

    private void models() {
        choice(modelRow(0), "Модель", "Выбрать или убрать модель из Yaris/Models",
                () -> !YarisClient.loading().isEmpty() ? "Загрузка · " + YarisClient.loading()
                        : s.model.isEmpty() ? "Выбрать файл" : s.model, d -> browse(Picker.MODEL));
        cycle(modelRow(1).column(0,2), "Режим", "Парение, орбита или частицы",
                List.of("floating","orbit","particles"), List.of("Парение","Орбита","Частицы"),
                () -> s.modelMode, v -> { s.modelMode=v; ModelScene.reset(); });
        toggle(modelRow(1).column(1,2), "Каркас", "Рисовать рёбра полигонов", () -> s.wireframe, () -> s.wireframe=!s.wireframe);
        slider(modelRow(2).column(0,2), "Количество", "Максимальное число моделей и частиц", 1,128,1,
                () -> (float)s.modelCount, v -> s.modelCount=Math.round(v), YarisScreen::number);
        Box b = modelRow(2).column(1,2);
        add(b, "Цвет каркаса и граней без материала", (a,h) -> {
            a.card(b, h ? HOVER : TILE);
            String rgb = String.format(Locale.ROOT, "#%06X", s.modelColor & 0xffffff);
            a.text("Цвет", b.x()+8, b.cy(), WHITE);
            a.text(rgb, b.right()-24-a.width(rgb), b.cy(), MUTED);
            a.card(new Box(b.right()-18, b.cy()-5,10,10), 0xff000000 | s.modelColor);
        }, (Step) d -> {
            int i=0;
            while (i<COLORS.length && COLORS[i]!=s.modelColor) i++;
            s.modelColor = COLORS[i == COLORS.length ? 0 : Math.floorMod(i+d,COLORS.length)];
            dirty = true;
        });
        slider(modelRow(3).column(0,2), "Размер", "Масштаб всех моделей", .05f,10,.05f,
                () -> s.modelScale, v -> s.modelScale=v, YarisScreen::number);
        slider(modelRow(3).column(1,2), "Радиус", "Расстояние от игрока в блоках", .1f,50,.1f,
                () -> s.radius, v -> s.radius=v, YarisScreen::number);
        speed(modelRow(4).column(0,2));
        slider(modelRow(4).column(1,2), "Время жизни", "Время жизни частиц в секундах", .1f,30,.1f,
                () -> s.lifetime, v -> s.lifetime=v, v -> number(v)+" с");
        slider(modelRow(5), "Порог частиц", "Создать частицы при пересечении порога баса", 0,1,.01f,
                () -> s.sensitivity, v -> s.sensitivity=v, YarisScreen::percent);
    }

    private void presets() {
        choice(layout.row(0), "Трек", "Выбрать песню для пресета",
                () -> s.song.isBlank() ? "Выбрать файл" : title(s.song), d -> browse(Picker.SONG));
        toggle(layout.half(1,0), "Автопресет", "Загружать пресет при выборе песни",
                () -> s.autoTrackPreset, () -> s.autoTrackPreset=!s.autoTrackPreset);
        button(layout.half(1,1), "Анализ трека", "Оценить темп и бас, сохранить настройки", LILAC, d -> TrackAnalysis.start(""));
        button(layout.row(2).column(0,3), "Сохранить", "Запомнить текущие настройки для песни", WHITE, change(() -> {
            if (s.song.isBlank()) throw new IOException("Сначала выбери песню");
            s.trackPresets.put(s.song, TrackPreset.capture(s));
            notifyUser("Пресет сохранён", false);
        }));
        button(layout.row(2).column(1,3), "Загрузить", "Свой пресет или заводской, если своего нет", WHITE, change(() -> {
            var preset = s.trackPresets.getOrDefault(s.song, TrackPreset.BUILTIN.get(TrackPreset.detect(s.song)));
            if (preset==null) throw new IOException("Нет пресета для этой песни");
            preset.apply(s);
            notifyUser("Пресет применён", false);
        }));
        button(layout.row(2).column(2,3), "Удалить", "Удалить только свой пресет этой песни", ROSE, change(() -> {
            if (s.trackPresets.remove(s.song)==null) throw new IOException("Своего пресета нет");
            notifyUser("Пресет удалён", false);
        }));
        button(layout.row(3), TrackPreset.DEALER, "Применить заводскую калибровку Dealer", LILAC,
                change(() -> { TrackPreset.BUILTIN.get(TrackPreset.DEALER).apply(s); notifyUser("Dealer применён", false); }));
        button(layout.half(4,0), "Анализ · Огонь 2", TrackPreset.FIRE, WHITE, d -> TrackAnalysis.start(TrackPreset.FIRE));
        button(layout.half(4,1), "Анализ · Бургер", TrackPreset.BURGER, WHITE, d -> TrackAnalysis.start(TrackPreset.BURGER));
    }

    private void skip(int direction) throws IOException {
        var songs = YarisClient.songs();
        if (songs.isEmpty()) {
            selectSong("");
            throw new IOException("Добавь WAV, MP3 или OGG в Yaris/Sounds");
        }
        int index = songs.indexOf(s.song);
        if (index < 0 && direction < 0) index = 0;
        selectSong(songs.get(Math.floorMod(index+direction, songs.size())));
    }

    private void selectSong(String name) throws IOException {
        s.song = name;
        dirty = true;
        TrackPreset.applyForSong(s);
        YarisClient.playSelected();
    }

    private void browse(Picker type) throws IOException {
        var names = new ArrayList<>(type == Picker.SONG ? YarisClient.songs() : YarisClient.models());
        names.addFirst("");
        files = names;
        picker = type;
        offset = Math.max(0, names.indexOf(type == Picker.SONG ? s.song : s.model)-1);
        rebuild();
    }

    private int capacity() { return layout.listRows()-1; }
    private void scroll(int amount) {
        int next = Math.clamp(offset+amount, 0, Math.max(0,files.size()-capacity()));
        if (next != offset) {
            offset = next;
            rebuild();
        }
    }

    private void buildFiles() {
        int rows = layout.listRows();
        offset = Math.min(offset, Math.max(0, files.size()-capacity()));
        boolean songs = picker == Picker.SONG;
        Box top = layout.row(0,1,rows);
        button(new Box(top.x(), top.y(), 54, top.h()), "Назад", "Вернуться · Esc", LILAC, d -> open(page));
        Box info = new Box(top.x()+58,top.y(),top.w()-114,top.h());
        String folder = songs ? "Sounds" : "Models";
        String help = "Файлы из config/Yaris/" + folder;
        String range = (offset+1)+"–"+Math.min(files.size(),offset+capacity())+" / "+files.size();
        button(info, folder + "   " + range, help + " · обновить", MUTED, d -> browse(picker));
        icon(new Box(top.right()-52,top.y(),24,top.h()), UP, "Предыдущая страница", d -> scroll(-capacity()), false);
        icon(new Box(top.right()-24,top.y(),24,top.h()), DOWN, "Следующая страница", d -> scroll(capacity()), false);
        for (int i=0; i<capacity() && i+offset<files.size(); i++) {
            String name = files.get(offset+i);
            String label = name.isEmpty() ? songs ? "Без музыки" : "Без модели" : name;
            Box b = layout.row(i+1,1,rows);
            add(b, name.isEmpty() ? help : name, (a,h) -> {
                boolean chosen = name.equals(songs ? s.song : s.model);
                a.card(b, h ? HOVER : chosen ? 0xff233a40 : TILE);
                if (chosen) a.glyph(CHECK, b.x()+12, b.cy(), 1, MINT);
                a.text(a.fit(label,b.w()-32), b.x()+24, b.cy(), chosen ? MINT : WHITE);
            }, d -> {
                if (songs) selectSong(name);
                else YarisClient.loadModel(name);
                open(page);
            });
        }
        if (files.size()==1)
            notifyUser(songs ? "Добавь WAV, MP3 или OGG в Yaris/Sounds" : "Добавь OBJ, GLB или glTF в Yaris/Models", false);
    }

    private void notifyUser(String label, boolean error) {
        failed = error;
        message = label;
        messageUntil = System.nanoTime() + (error ? 6_000_000_000L : 3_000_000_000L);
    }

    private void commit() {
        if (!dirty) return;
        try {
            YarisClient.save();
            dirty = false;
        } catch (IOException e) {
            notifyUser("Ошибка сохранения · " + e.getMessage(), true);
        }
    }

    private void activate(Control control, int direction) {
        message = "";
        TrackAnalysis.dismiss();
        try { control.click.run(direction); }
        catch (IOException e) { notifyUser(e.getMessage(), true); }
        commit();
    }

    @Override public void tick() {
        levels[cursor] = YarisClient.AUDIO.bass();
        cursor = (cursor+1) % levels.length;
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        var art = new StudioArt(graphics,font);
        art.background(width,height,layout,levels,cursor);
        String help = "Tab · выбор    1–5 · вкладки    Esc · назад";
        for (int i=0; i<controls.size(); i++) {
            var control = controls.get(i);
            boolean keyboard = i==focus;
            boolean hot = keyboard || (focus<0 && (drag==null ? control.box.contains(mouseX,mouseY) : control==drag));
            if (hot) help = control.hint.get();
            if (keyboard) art.card(control.box.inset(-1), LILAC);
            control.draw.paint(art,hot);
        }
        int color = MUTED;
        if (!message.isEmpty() && System.nanoTime() < messageUntil) {
            help = message;
            color = failed ? ROSE : MINT;
        } else if (!TrackAnalysis.notice().isEmpty()) {
            help = TrackAnalysis.notice();
            color = TrackAnalysis.failed() ? ROSE : MINT;
        } else if (!YarisClient.error().isEmpty()) {
            help = YarisClient.error();
            color = ROSE;
        }
        art.center(layout.footer(), help, color);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() > 1 || drag != null) return false;
        focus = -1;
        for (var c : controls) {
            if (!c.box.contains(event.x(),event.y())) continue;
            if (event.button()==0 && c.slide!=null) {
                TrackAnalysis.dismiss();
                message = "";
                drag = c;
                c.slide.accept(event.x());
            } else if (event.button()==0 || c.adjustable()) {
                activate(c,event.button()==0 ? 1 : -1);
            }
            return true;
        }
        return false;
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (drag==null || event.button()!=0) return false;
        drag.slide.accept(event.x());
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (drag==null || event.button()!=0) return false;
        drag.slide.accept(event.x());
        drag = null;
        commit();
        return true;
    }

    @Override public void mouseMoved(double x, double y) { focus = -1; }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (picker==null || vertical==0) return false;
        scroll(vertical>0 ? -1 : 1);
        return true;
    }

    @Override public boolean keyPressed(KeyEvent key) {
        int code = key.key();
        if (code==GLFW.GLFW_KEY_ESCAPE) {
            if (picker!=null) open(page);
            else onClose();
            return true;
        }
        if (code>=GLFW.GLFW_KEY_1 && code<=GLFW.GLFW_KEY_5) {
            open(Page.values()[code-GLFW.GLFW_KEY_1]);
            return true;
        }
        if (code==GLFW.GLFW_KEY_TAB || code==GLFW.GLFW_KEY_DOWN || code==GLFW.GLFW_KEY_UP) {
            boolean back = code==GLFW.GLFW_KEY_UP || (key.modifiers() & GLFW.GLFW_MOD_SHIFT)!=0;
            focus = back && focus<0 ? controls.size()-1 : Math.floorMod(focus+(back ? -1 : 1), controls.size());
            return true;
        }
        if (picker!=null && (code==GLFW.GLFW_KEY_PAGE_UP || code==GLFW.GLFW_KEY_PAGE_DOWN)) {
            scroll(code==GLFW.GLFW_KEY_PAGE_UP ? -capacity() : capacity());
            return true;
        }
        if (focus>=0) {
            var c = controls.get(focus);
            if (code==GLFW.GLFW_KEY_ENTER || code==GLFW.GLFW_KEY_SPACE) {
                activate(c,1);
                return true;
            }
            if (c.adjustable() && (code==GLFW.GLFW_KEY_LEFT || code==GLFW.GLFW_KEY_RIGHT)) {
                activate(c,code==GLFW.GLFW_KEY_LEFT ? -1 : 1);
                return true;
            }
        }
        return super.keyPressed(key);
    }

    @Override public void removed() { commit(); }
    @Override public void onClose() {
        commit();
        if (minecraft!=null) minecraft.setScreen(parent);
    }
}
