package ru.newyear.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Доп. настройки модуля (открываются правой кнопкой мыши в меню). */
public class SubScreen extends Screen {
    private static final int PW = 260;
    private static final int ROW_H = 22;
    private static final int GAP = 4;

    private final Screen parent;
    private final String title;
    private final List<MenuScreen.Opt> opts;
    private int px, py, ph;

    public SubScreen(Screen parent, String title, List<MenuScreen.Opt> opts) {
        super(Text.literal(title));
        this.parent = parent;
        this.title = title;
        this.opts = opts;
    }

    private void layout() {
        ph = 52 + opts.size() * (ROW_H + GAP) + 28;
        px = (width - PW) / 2;
        py = (height - ph) / 2;
    }

    private int rowY(int i) {
        return py + 48 + i * (ROW_H + GAP);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x88000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        layout();
        Draw.roundRect(ctx, px, py, PW, ph, 16, 0xF0101826);
        ctx.drawText(textRenderer, title, px + 16, py + 14, Draw.GOLD, true);
        ctx.drawText(textRenderer, "Дополнительные настройки", px + 16, py + 28, Draw.GRAY, false);

        for (int i = 0; i < opts.size(); i++) {
            MenuScreen.Opt o = opts.get(i);
            int rx = px + 12, ry = rowY(i), rw = PW - 24;
            boolean hover = inside(mouseX, mouseY, rx, ry, rw, ROW_H);
            Draw.roundRect(ctx, rx, ry, rw, ROW_H, 11, hover ? 0xFF222F47 : 0xFF182236);
            ctx.drawText(textRenderer, o.label().get(), rx + 10, ry + 7, Draw.WHITE, false);
            if (o.flag() == null) {
                Draw.circle(ctx, rx + rw - 16, ry + ROW_H / 2, 7, Draw.GOLD);
                ctx.drawText(textRenderer, "+", rx + rw - 19, ry + 7, 0xFF101826, false);
            } else {
                boolean on = o.flag().on;
                int sx = rx + rw - 34, sy = ry + (ROW_H - 12) / 2;
                Draw.roundRect(ctx, sx, sy, 26, 12, 6, on ? Draw.GREEN : 0xFF3A4254);
                Draw.circle(ctx, on ? sx + 20 : sx + 6, sy + 6, 4, Draw.WHITE);
            }
        }
        String hint = "Esc — назад";
        ctx.drawText(textRenderer, hint, px + (PW - textRenderer.getWidth(hint)) / 2, py + ph - 18, Draw.GRAY, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        layout();
        if (button == 1) {
            close();
            return true;
        }
        if (button == 0) {
            for (int i = 0; i < opts.size(); i++) {
                if (inside(mouseX, mouseY, px + 12, rowY(i), PW - 24, ROW_H)) {
                    MenuScreen.Opt o = opts.get(i);
                    if (o.flag() != null) o.flag().toggle();
                    else if (o.click() != null) o.click().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        Settings.save();
    }
}
