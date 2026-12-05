package ru.newyear.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * Меню на Right Shift. ЛКМ по карточке — вкл/выкл, ПКМ — дополнительные настройки модуля.
 */
public class MenuScreen extends Screen {
    /** Пункт настроек: flag != null — переключатель, иначе кнопка (click). */
    public record Opt(Supplier<String> label, Settings.Flag flag, Runnable click) {}

    private record Mod(String label, Settings.Flag flag, Runnable action, List<Opt> subs) {}

    private static final int PW = 384;
    private static final int ROW_H = 20;
    private static final int GAP = 3;
    private static final int COL_W = 176;

    private final List<Mod> mods = new ArrayList<>();
    private int px, py, ph;

    static Opt opt(String name, Settings.Flag f) {
        return new Opt(() -> name, f, null);
    }

    public MenuScreen() {
        super(Text.literal("NewYear Client"));
        mods.add(new Mod("Центральный HUD", Settings.HUD, null, List.of(
                opt("Название клиента", Settings.C_NAME), opt("Ник игрока", Settings.C_USER),
                opt("Таймер до Нового года", Settings.C_TIMER), opt("Статистика боя", Settings.COMBAT))));
        mods.add(new Mod("FPS / пинг / XYZ", Settings.INFO, null, List.of(
                opt("FPS", Settings.I_FPS), opt("Пинг", Settings.I_PING),
                opt("Координаты", Settings.I_XYZ), opt("Время", Settings.I_TIME),
                opt("Направление", Settings.I_DIR))));
        mods.add(new Mod("Эффекты зелий", Settings.EFFECTS, null, List.of(
                opt("Таймеры", Settings.E_TIMER), opt("Уровень эффекта", Settings.E_LEVEL))));
        mods.add(new Mod("Броня", Settings.ARMOR, null, List.of(
                opt("Проценты", Settings.A_PCT), opt("Полоска прочности", Settings.A_BAR))));
        mods.add(new Mod("Клавиши", Settings.KEYS, null, List.of(
                opt("Кнопки мыши", Settings.K_MOUSE), opt("CPS", Settings.K_CPS))));
        mods.add(new Mod("Инфо о цели", Settings.TARGET, null, List.of(
                opt("Имя", Settings.T_NAME), opt("Здоровье числом", Settings.T_HP),
                opt("Полоска здоровья", Settings.T_BAR))));
        mods.add(new Mod("Счётчики предметов", Settings.COUNTERS, null, List.of(
                opt("Тотемы", Settings.CT_TOTEM), opt("Золотые яблоки", Settings.CT_GAPPLE),
                opt("Жемчуг", Settings.CT_PEARL), opt("Кристаллы", Settings.CT_CRYSTAL))));
        mods.add(new Mod("Частицы при ударе", Settings.HITFX, null, List.of(
                opt("Снежинки", Settings.F_SNOW), opt("Цветные огоньки", Settings.F_DUST),
                opt("Искры при крите", Settings.F_CRIT))));
        mods.add(new Mod("Снегопад", Settings.SNOW, null, List.of(
                new Opt(() -> "Плотность снега: " + Settings.snowDensity, null,
                        () -> Settings.snowDensity = Settings.snowDensity % 3 + 1))));
        mods.add(new Mod("Гирлянда сверху", Settings.LIGHTS, null, List.of(
                opt("Мигание", Settings.L_BLINK), opt("Провод", Settings.L_WIRE))));
        mods.add(new Mod("FPS Boost", Settings.FPSBOOST, null, List.of(
                new Opt(() -> "Режим: " + (Settings.fpsLevel == 1 ? "Баланс" : "Максимум"), null,
                        () -> Settings.fpsLevel = Settings.fpsLevel % 2 + 1),
                opt("Лимит FPS в фоне", Settings.BG_LIMIT))));
        mods.add(new Mod("Анимация взмаха", Settings.SWING, null, List.of(
                new Opt(() -> "Скорость: " + new String[]{"", "быстрая", "очень быстрая", "медленная"}[Settings.swingMode],
                        null, () -> Settings.swingMode = Settings.swingMode % 3 + 1))));
        mods.add(new Mod("Зум (клавиша C)", Settings.ZOOM, null, List.of(
                new Opt(() -> "Сила зума: " + (Settings.zoomFov == 30 ? "сильная" : Settings.zoomFov == 40 ? "средняя" : "лёгкая"),
                        null, () -> Settings.zoomFov = Settings.zoomFov == 30 ? 40 : Settings.zoomFov == 40 ? 50 : 30))));
        mods.add(new Mod("Сбросить позиции HUD", null, () -> {
            Arrays.fill(Settings.dx, 0);
            Arrays.fill(Settings.dy, 0);
            Settings.save();
        }, List.of()));
    }

    private void layout() {
        int rows = (mods.size() + 1) / 2;
        ph = 50 + rows * (ROW_H + GAP) + 24;
        px = (width - PW) / 2;
        py = (height - ph) / 2;
    }

    private int rowX(int i) {
        return px + 12 + (i % 2) * (COL_W + 8);
    }

    private int rowY(int i) {
        return py + 50 + (i / 2) * (ROW_H + GAP);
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
        ctx.drawText(textRenderer, "Привет, " + user + "!", px + 16, py + 30, Draw.GRAY, false);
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
            ctx.drawText(textRenderer, m.label(), rx + 10, ry + 6, Draw.WHITE, false);
            if (!m.subs().isEmpty()) {
                for (int d = 0; d < 3; d++) Draw.circle(ctx, rx + COL_W - 56 + d * 5, ry + ROW_H / 2, 1, Draw.GRAY);
            }
            if (m.flag() == null) {
                Draw.circle(ctx, rx + COL_W - 16, ry + ROW_H / 2, 7, Draw.GOLD);
                ctx.drawText(textRenderer, "+", rx + COL_W - 19, ry + 6, 0xFF101826, false);
            } else {
                boolean on = m.flag().on;
                int sx = rx + COL_W - 34, sy = ry + (ROW_H - 12) / 2;
                Draw.roundRect(ctx, sx, sy, 26, 12, 6, on ? Draw.GREEN : 0xFF3A4254);
                Draw.circle(ctx, on ? sx + 20 : sx + 6, sy + 6, 4, Draw.WHITE);
            }
        }

        String hint = "ЛКМ — вкл/выкл   •   ПКМ — настройки   •   В чате можно двигать HUD";
        ctx.drawText(textRenderer, hint, px + (PW - textRenderer.getWidth(hint)) / 2, py + ph - 18, Draw.GRAY, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        layout();
        int closeX = px + PW - 22, closeY = py + 20;
        if (button == 0 && inside(mouseX, mouseY, closeX - 8, closeY - 8, 16, 16)) {
            close();
            return true;
        }
        for (int i = 0; i < mods.size(); i++) {
            if (!inside(mouseX, mouseY, rowX(i), rowY(i), COL_W, ROW_H)) continue;
            Mod m = mods.get(i);
            if (button == 0) {
                if (m.flag() != null) m.flag().toggle();
                else if (m.action() != null) m.action().run();
                return true;
            }
            if (button == 1 && !m.subs().isEmpty()) {
                client.setScreen(new SubScreen(this, m.label(), m.subs()));
                return true;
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
