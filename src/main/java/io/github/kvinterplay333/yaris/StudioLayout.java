package io.github.kvinterplay333.yaris;

/** Geometry shared by rendering, mouse picking and keyboard focus. */
record StudioLayout(int x, int y, int width, int height) {
    static final int GAP = 4;
    static final int ROWS = 5;

    record Box(int x, int y, int w, int h) {
        int right() { return x + w; }
        int bottom() { return y + h; }
        int cx() { return x + w / 2; }
        int cy() { return y + h / 2; }
        boolean contains(double px, double py) {
            return px >= x && px < right() && py >= y && py < bottom();
        }
        Box inset(int n) { return new Box(x+n, y+n, w-2*n, h-2*n); }
        Box column(int index, int count) {
            int left = (w + GAP) * index / count;
            int right = (w + GAP) * (index + 1) / count - GAP;
            return new Box(x + left, y, right - left, h);
        }
    }

    static StudioLayout fit(int screenWidth, int screenHeight) {
        int w = Math.min(458, screenWidth - (screenWidth < 360 ? 10 : 24));
        int h = Math.min(312, screenHeight - (screenHeight < 270 ? 10 : 24));
        return new StudioLayout((screenWidth - w)/2, (screenHeight - h)/2, w, h);
    }

    Box panel() { return new Box(x, y, width, height); }
    Box power() { return new Box(x + width - 113, y + 7, 80, 18); }
    Box close() { return new Box(x + width - 28, y + 7, 18, 18); }
    Box tabs() { return new Box(x + 10, y + 31, width - 20, 20); }
    Box body() { return new Box(x + 10, y + 58, width - 20, height - 84); }
    Box footer() { return new Box(x + 10, y + height - 21, width - 20, 16); }

    Box row(int index, int span, int count) {
        Box body = body();
        int top = (body.h + GAP) * index / count;
        int bottom = (body.h + GAP) * (index + span) / count - GAP;
        return new Box(body.x, body.y + top, body.w, bottom - top);
    }

    Box row(int index) { return row(index, 1, ROWS); }
    Box half(int index, int column) { return row(index).column(column, 2); }
    int listRows() { return Math.max(2, (body().h + GAP) / 24); }

    static float sliderValue(double mouseX, Box box, float min, float max, float step) {
        double fraction = (mouseX - box.x - 8) / Math.max(1, box.w - 16);
        double value = min + Math.clamp(fraction, 0, 1) * (max - min);
        return Math.clamp((float) (min + Math.round((value - min) / step) * step), min, max);
    }
}
