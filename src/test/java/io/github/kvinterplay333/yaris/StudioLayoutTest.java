package io.github.kvinterplay333.yaris;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StudioLayoutTest {
    @Test void rowsAndFooterStayApart() {
        for (int w : new int[]{320, 360, 427, 640, 1920}) {
            for (int h = 240; h <= 480; h++) {
                var layout = StudioLayout.fit(w, h);
                assertTrue(layout.tabs().bottom() < layout.body().y());
                for (int count : new int[]{5,6,layout.listRows()}) {
                    int bottom = layout.body().y();
                    for (int i=0; i<count; i++) {
                        var box = layout.row(i,1,count);
                        assertTrue(box.y() >= bottom);
                        assertTrue(box.h() >= 20);
                        assertTrue(box.column(0,2).right() < box.column(1,2).x());
                        assertTrue(box.contains(box.cx(),box.cy()));
                        assertFalse(box.contains(box.right(),box.cy()));
                        bottom = box.bottom();
                    }
                    assertTrue(bottom < layout.footer().y());
                }
            }
        }
    }

    @Test void sliderSnapsAndClamps() {
        var box = StudioLayout.fit(320,240).half(0,0);
        assertEquals(0, StudioLayout.sliderValue(-100,box,0,5,.1f));
        assertEquals(2.5f, StudioLayout.sliderValue(box.cx(),box,0,5,.1f),.001f);
        assertEquals(5, StudioLayout.sliderValue(800,box,0,5,.1f));
    }
}
