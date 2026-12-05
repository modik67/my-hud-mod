package ru.newyear.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

/** Рисование скруглённых фигур (всё построчно через fill). */
public final class Draw {
    public static final int RED = 0xFFE62832;
    public static final int GREEN = 0xFF32C850;
    public static final int GOLD = 0xFFFFD23C;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int GRAY = 0xFF9AA4B5;
    public static final int PANEL = 0xB4101826;

    private Draw() {}

    public static void roundRect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        int rr = Math.min(r, Math.min(w, h) / 2);
        if (rr <= 0) {
            c.fill(x, y, x + w, y + h, color);
            return;
        }
        c.fill(x, y + rr, x + w, y + h - rr, color);
        for (int i = 0; i < rr; i++) {
            double dy = rr - i - 0.5;
            int inset = (int) Math.round(rr - Math.sqrt(rr * (double) rr - dy * dy));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    public static void circle(DrawContext c, int cx, int cy, int r, int color) {
        roundRect(c, cx - r, cy - r, r * 2, r * 2, r, color);
    }

    /** Текст с буквами по очереди красного, зелёного и золотого цвета. */
    public static MutableText festive(String s) {
        int[] cols = {0xFF4B55, 0x4BDC6E, 0xFFD23C};
        MutableText out = Text.empty();
        int k = 0;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == ' ') {
                out.append(Text.literal(" "));
                continue;
            }
            final int col = cols[k++ % 3];
            out.append(Text.literal(String.valueOf(ch)).styled(st -> st.withColor(col)));
        }
        return out;
    }
}
