package ru.newyear.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

/** Рисование скруглённых фигур (построчно через fill, закруглённые края кэшируются). */
public final class Draw {
    public static final int RED = 0xFFE62832;
    public static final int GREEN = 0xFF32C850;
    public static final int GOLD = 0xFFFFD23C;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int GRAY = 0xFF9AA4B5;
    public static final int PANEL = 0xB4101826;

    private static final int[][] INSETS = new int[41][];

    private Draw() {}

    private static int[] insets(int rr) {
        int[] a = INSETS[rr];
        if (a == null) {
            a = new int[rr];
            for (int i = 0; i < rr; i++) {
                double dy = rr - i - 0.5;
                a[i] = (int) Math.round(rr - Math.sqrt(rr * (double) rr - dy * dy));
            }
            INSETS[rr] = a;
        }
        return a;
    }

    public static void roundRect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        int rr = Math.min(40, Math.min(r, Math.min(w, h) / 2));
        if (rr <= 0) {
            c.fill(x, y, x + w, y + h, color);
            return;
        }
        int[] in = insets(rr);
        c.fill(x, y + rr, x + w, y + h - rr, color);
        for (int i = 0; i < rr; i++) {
            c.fill(x + in[i], y + i, x + w - in[i], y + i + 1, color);
            c.fill(x + in[i], y + h - i - 1, x + w - in[i], y + h - i, color);
        }
    }

    public static void circle(DrawContext c, int cx, int cy, int r, int color) {
        roundRect(c, cx - r, cy - r, r * 2, r * 2, r, color);
    }

    public static void border(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x, y, x + w, y + 1, color);
        c.fill(x, y + h - 1, x + w, y + h, color);
        c.fill(x, y + 1, x + 1, y + h - 1, color);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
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
