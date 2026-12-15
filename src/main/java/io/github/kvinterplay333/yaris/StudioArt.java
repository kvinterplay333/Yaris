package io.github.kvinterplay333.yaris;

import io.github.kvinterplay333.yaris.StudioLayout.Box;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Locale;

final class StudioArt {
    static final int PANEL = 0xff111423, TILE = 0xff1d2336, HOVER = 0xff2a3350;
    static final int WHITE = 0xfff1f3ff, MUTED = 0xffadb7d3, MINT = 0xff6ceac6;
    static final int LILAC = 0xffb8a0ff, VIOLET = 0xff8f72f9, ROSE = 0xffff9da9;
    static final int DARK = 0xff101523, EDGE = 0xff363d58;

    enum Icon {
        MUSIC(31,17,17,17,55,119,96), FX(8,8,42,127,42,8,8), TARGET(28,34,73,85,73,34,28),
        CUBE(8,54,99,93,73,42,28), PRESET(127,65,93,65,93,65,127),
        CLOSE(0,34,20,8,20,34,0), BACK(66,70,78,94,78,70,66), NEXT(33,49,57,61,57,49,33),
        PLAY(32,48,56,60,56,48,32), PAUSE(54,54,54,54,54,54,54), CHECK(0,1,2,68,40,16,0),
        DOWN(0,0,65,34,20,8,0), UP(0,8,20,34,65,0,0), PLUS(0,8,8,62,8,8,0);

        final int[] rows;
        Icon(int... rows) { this.rows = rows; }
    }

    private final GuiGraphics g;
    private final Font font;
    StudioArt(GuiGraphics g, Font font) { this.g = g; this.font = font; }

    void rect(int x, int y, int w, int h, int color) {
        if (w > 0 && h > 0) g.fill(x, y, x + w, y + h, color);
    }

    void card(Box box, int color) {
        int x = box.x(), y = box.y(), w = box.w(), h = box.h();
        rect(x+2, y, w-4, 1, color);
        rect(x+1, y+1, w-2, 1, color);
        rect(x, y+2, w, h-4, color);
        rect(x+1, y+h-2, w-2, 1, color);
        rect(x+2, y+h-1, w-4, 1, color);
    }

    void glyph(Icon icon, int cx, int cy, int scale, int color) {
        for (int row = 0; row < 7; row++) {
            int bits = icon.rows[row];
            for (int col = 0; col < 7; col++) {
                if ((bits & (64 >> col)) != 0)
                    rect(cx - 7*scale/2 + col*scale, cy - 7*scale/2 + row*scale, scale, scale, color);
            }
        }
    }

    int width(String text) { return font.width(text); }
    String fit(String text, int pixels) {
        if (pixels <= 0) return "";
        if (width(text) <= pixels) return text;
        int dots = width("...");
        if (pixels <= dots) return font.plainSubstrByWidth(text, pixels);
        return font.plainSubstrByWidth(text, pixels - dots) + "...";
    }

    void text(String label, int x, int cy, int color) {
        g.drawString(font, label, x, cy - font.lineHeight/2, color, false);
    }

    void center(Box box, String label, int color) {
        String clipped = fit(label, box.w() - 8);
        text(clipped, box.cx() - width(clipped)/2, box.cy(), color);
    }

    void toggle(Box box, String label, boolean on, boolean hot) {
        card(box, hot ? HOVER : TILE);
        text(fit(label, box.w()-40), box.x()+8, box.cy(), WHITE);
        var track = new Box(box.right()-29, box.cy()-5, 21, 10);
        card(track, on ? MINT : 0xff515c76);
        card(new Box(track.x()+(on ? 13 : 2), track.y()+2, 6, 6), on ? DARK : WHITE);
    }

    void slider(Box box, String label, String value, float fraction, boolean hot) {
        card(box, hot ? HOVER : TILE);
        int x = box.x()+8, y = box.bottom()-6;
        int cy = box.cy()-3, w = box.w()-16;
        int amount = Math.round(w * Math.clamp(fraction, 0, 1));
        text(fit(label, w - width(value) - 4), x, cy, WHITE);
        text(value, x + w - width(value), cy, MINT);
        rect(x, y, w, 2, 0xff464f6b);
        rect(x, y, amount, 2, hot ? MINT : VIOLET);
        rect(x + amount - 2, y-2, 4, 6, hot ? WHITE : LILAC);
    }

    void background(int w, int h, StudioLayout layout, float[] levels, int cursor) {
        g.fillGradient(0, 0, w, h, 0x94111425, 0xe0080914);
        Box b = layout.panel();
        card(new Box(b.x()-2, b.y()+2, b.w()+4, b.h()+2), 0x50050913);
        card(b, EDGE);
        card(b.inset(1), PANEL);
        int x = b.x()+11, cy = b.y()+16;
        int[] bars = {6, 12, 18, 9, 14};
        for (int i=0; i<bars.length; i++)
            rect(x+i*4, cy-bars[i]/2, 3, bars[i], i<3 ? MINT : LILAC);
        text("Y A R I S", x+26, cy, WHITE);

        int start = x+34+width("Y A R I S");
        int count = Math.min(levels.length, (layout.power().x()-start-8)/3);
        start += (layout.power().x()-8-start-count*3)/2;
        for (int i=0; i<count; i++) {
            float level = levels[Math.floorMod(cursor-count+i, levels.length)];
            int height = 1 + 2*Math.round(level*8);
            int color = height == 1 ? EDGE : level > .74f ? MINT : i%3==0 ? LILAC : VIOLET;
            rect(start+i*3, cy-height/2, 2, height, color);
        }
    }

    void album(Box box, String heading, String title, boolean hot) {
        card(box, hot ? 0xff44396a : 0xff30294e);
        int size = Math.min(54, box.h()-12);
        var cover = new Box(box.x()+6, box.cy()-size/2, size, size);
        card(cover, VIOLET);
        int radius = size/2 - 3;
        // A small vinyl label, drawn in scanlines to stay crisp at integer GUI scales.
        for (int dy = -radius; dy <= radius; dy++) {
            int dx = (int)Math.sqrt(radius*radius - dy*dy);
            rect(cover.cx()-dx,cover.cy()+dy,2*dx+1,1,0xff19182e);
        }
        for (int i=0; i<3; i++) {
            int r = radius-3-i*2;
            rect(cover.cx()-r,cover.cy()-3,1,6,0xff4c446a);
            rect(cover.cx()+r,cover.cy()-3,1,6,0xff4c446a);
        }
        card(new Box(cover.cx()-6,cover.cy()-6,13,13), MINT);
        rect(cover.cx()-1,cover.cy()-1,3,3,DARK);
        rect(cover.right()-10,cover.y()+4,6,2,WHITE);
        rect(cover.right()-6,cover.y()+6,2,8,WHITE);
        rect(cover.right()-8,cover.y()+14,3,3,WHITE);
        int x = cover.right()+8, w = box.right()-x-8;
        text(fit(heading.toUpperCase(Locale.ROOT), w), x, box.cy()-7, MINT);
        text(fit(title, w), x, box.cy()+6, WHITE);
    }
}
