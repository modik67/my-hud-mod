package ru.newyear.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Меню на Right Shift: скруглённые карточки с переключателями. */
public class MenuScreen extends Screen {
    private record Mod(Supplier<String> label, BooleanSupplier state, Runnable click) {}

    private static final int PW = 360;
    private static final int ROW_H = 22;
    private static final int GAP = 4;
    private static final int COL_W = 164;

    private final List<Mod> mods = new ArrayList<>();
    private int px, py, ph;

    public MenuScreen() {
        super(Text.literal("NewYear Client"));
        toggle("Центральный HUD", () -> Settings.hud, v -> Settings.hud = v);
        toggle("Статистика боя", () -> Settings.combat, v -> Settings.combat = v);
        toggle("FPS / пинг / XYZ", () -> Settings.info, v -> Settings.info = v);
        toggle("Эффекты зелий", () -> Settings.effects, v -> Settings.effects = v);
        toggle("Броня и прочность", () -> Settings.armor, v -> Settings.armor = v);
        toggle("Клавиши (WASD)", () -> Settings.keys, v -> Settings.keys = v);
        toggle("Инфо о цели", () -> Settings.target, v -> Settings.target = v);
        toggle("Частицы при ударе", () -> Settings.hitFx, v -> Settings.hitFx = v);
        toggle("Снегопад", () -> Settings.snow, v -> Settings.snow = v);
        mods.add(new Mod(() -> "Плотность снега: " + Settings.snowDensity, null,
                () -> Settings.snowDensity = Settings.snowDensity % 3 + 1));
        toggle("Гирлянда сверху", () -> Settings.lights, v -> Settings.lights = v);
    }

    private void toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
        mods.add(new Mod(() -> name, get, () -> set.accept(!get.getAsBoolean())));
    }

    private void layout() {
        int rows = (mods.size() + 1) / 2;
        ph = 56 + rows * (ROW_H + GAP) + 12;
        px = (width - PW) / 2;
        py = (height - ph) / 2;
    }

    private int rowX(int i) {
        return px + 12 + (i % 2) * (COL_W + 8);
    }

    private int rowY(int i) {
        return py + 56 + (i / 2) * (ROW_H + GAP);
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
        ctx.drawText(textRenderer, Draw.festive("NewYear Client"), px + 16, py + 14, Draw.WHITE, true);
        String user = client != null ? client.getSession().getUsername() : "";
        ctx.drawText(textRenderer, "Привет, " + user + "!  Right Shift — закрыть", px + 16, py + 30, Draw.GRAY, false);
        Draw.circle(ctx, px + PW - 52, py + 20, 3, Draw.RED);
        Draw.circle(ctx, px + PW - 42, py + 20, 3, Draw.GREEN);

        int closeX = px + PW - 22, closeY = py + 20;
        boolean closeHover = inside(mouseX, mouseY, closeX - 8, closeY - 8, 16, 16);
        Draw.circle(ctx, closeX, closeY, 8, closeHover ? Draw.RED : 0xFF2A3347);
        ctx.drawText(textRenderer, "×", closeX - 3, closeY - 4, Draw.WHITE, false);

        for (int i = 0; i < mods.size(); i++) {
            Mod m = mods.get(i);
            int rx = rowX(i), ry = rowY(i);
            boolean hover = inside(mouseX, mouseY, rx, ry, COL_W, ROW_H);
            Draw.roundRect(ctx, rx, ry, COL_W, ROW_H, 11, hover ? 0xFF222F47 : 0xFF182236);
            ctx.drawText(textRenderer, m.label().get(), rx + 10, ry + 7, Draw.WHITE, false);
            if (m.state() == null) {
                Draw.circle(ctx, rx + COL_W - 16, ry + ROW_H / 2, 7, Draw.GOLD);
                ctx.drawText(textRenderer, "+", rx + COL_W - 19, ry + 7, 0xFF101826, false);
            } else {
                boolean on = m.state().getAsBoolean();
                int sx = rx + COL_W - 34, sy = ry + (ROW_H - 12) / 2;
                Draw.roundRect(ctx, sx, sy, 26, 12, 6, on ? Draw.GREEN : 0xFF3A4254);
                Draw.circle(ctx, on ? sx + 20 : sx + 6, sy + 6, 4, Draw.WHITE);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            layout();
            int closeX = px + PW - 22, closeY = py + 20;
            if (inside(mouseX, mouseY, closeX - 8, closeY - 8, 16, 16)) {
                close();
                return true;
            }
            for (int i = 0; i < mods.size(); i++) {
                if (inside(mouseX, mouseY, rowX(i), rowY(i), COL_W, ROW_H)) {
                    mods.get(i).click().run();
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
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        Settings.save();
    }
}
