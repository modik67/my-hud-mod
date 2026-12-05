package ru.newyear.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class Hud {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private Hud() {}

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.options.hudHidden) return;
        TextRenderer tr = mc.textRenderer;
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();

        if (Settings.lights) lights(ctx, w);
        if (Settings.hud) centerHud(ctx, mc, tr, w);

        int leftY = 14;
        if (Settings.info) leftY = infoPanel(ctx, mc, tr, p, 8, leftY) + 4;
        if (Settings.effects) effectsPanel(ctx, tr, p, 8, leftY);
        if (Settings.armor) armorPanel(ctx, tr, p, w, h);
        if (Settings.keys) keystrokes(ctx, mc, tr, w, h);
        if (Settings.target) targetPanel(ctx, tr, w, h);
    }

    // ---------- гирлянда сверху ----------
    private static void lights(DrawContext ctx, int w) {
        long t = System.currentTimeMillis();
        int[] cols = {0xFFE62832, 0xFF32C850, 0xFFFFD23C, 0xFF4A90F0};
        for (int x = 0; x < w; x++) {
            int y = 1 + (int) (4 * Math.sin(Math.PI * ((x % 36) / 36.0)));
            ctx.fill(x, y, x + 1, y + 1, 0xFF1D3A2A);
        }
        for (int x = 6; x < w; x += 12) {
            int y = 1 + (int) (4 * Math.sin(Math.PI * ((x % 36) / 36.0))) + 2;
            int idx = (int) ((t / 400 + x / 12) % 4);
            boolean bright = ((t / 250 + x / 12) % 3) != 0;
            int c = cols[idx];
            if (!bright) c = (c & 0x00FFFFFF) | 0x80000000;
            Draw.circle(ctx, x, y + 2, 2, c);
        }
    }

    // ---------- центральный HUD ----------
    private static void centerHud(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w) {
        Text name = Draw.festive("NewYear Client");
        String user = mc.getSession().getUsername();
        int nameW = tr.getWidth(name);
        int userW = tr.getWidth(user);
        int pw = nameW + userW + 38;
        int x = (w - pw) / 2;
        int y = 12;
        Draw.roundRect(ctx, x, y, pw, 20, 10, Draw.PANEL);
        ctx.drawText(tr, name, x + 12, y + 6, Draw.WHITE, true);
        Draw.circle(ctx, x + 12 + nameW + 7, y + 10, 2, Draw.GOLD);
        ctx.drawText(tr, user, x + 12 + nameW + 14, y + 6, Draw.WHITE, true);

        int ny = y + 24;
        String ny1 = countdown();
        int cw = tr.getWidth(ny1) + 20;
        Draw.roundRect(ctx, (w - cw) / 2, ny, cw, 16, 8, Draw.PANEL);
        ctx.drawText(tr, ny1, (w - cw) / 2 + 10, ny + 4, Draw.GOLD, true);

        if (Settings.combat) {
            int combo = NewYearVisualsClient.combo;
            final int comboColor = combo >= 3 ? 0xFFD23C : 0xFFFFFF;
            MutableText line = Text.literal("Удары/с: " + NewYearVisualsClient.hits.size())
                    .append(Text.literal("   Комбо: " + combo).styled(s -> s.withColor(comboColor)));
            int lw = tr.getWidth(line) + 20;
            int ly = ny + 20;
            Draw.roundRect(ctx, (w - lw) / 2, ly, lw, 16, 8, Draw.PANEL);
            ctx.drawText(tr, line, (w - lw) / 2 + 10, ly + 4, Draw.WHITE, true);
        }
    }

    private static String countdown() {
        LocalDateTime now = LocalDateTime.now();
        if (now.getMonthValue() == 1 && now.getDayOfMonth() <= 7) return "С Новым годом!";
        LocalDateTime ny = LocalDateTime.of(now.getYear() + 1, 1, 1, 0, 0);
        Duration d = Duration.between(now, ny);
        return String.format("До Нового года: %dд %02d:%02d:%02d",
                d.toDays(), d.toHoursPart(), d.toMinutesPart(), d.toSecondsPart());
    }

    // ---------- FPS / пинг / координаты ----------
    private static int infoPanel(DrawContext ctx, MinecraftClient mc, TextRenderer tr,
                                 ClientPlayerEntity p, int x, int y) {
        int ping = 0;
        if (mc.getNetworkHandler() != null) {
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
            if (e != null) ping = e.getLatency();
        }
        String[] lines = {
                "FPS: " + mc.getCurrentFps(),
                "Пинг: " + ping + " мс",
                "XYZ: " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ()};
        int maxW = 0;
        for (String s : lines) maxW = Math.max(maxW, tr.getWidth(s));
        int pw = maxW + 18;
        int ph = lines.length * 11 + 8;
        Draw.roundRect(ctx, x, y, pw, ph, 9, Draw.PANEL);
        for (int i = 0; i < lines.length; i++) {
            ctx.drawText(tr, lines[i], x + 9, y + 5 + i * 11, Draw.WHITE, true);
        }
        return y + ph;
    }

    // ---------- эффекты зелий ----------
    private static void effectsPanel(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int x, int y) {
        List<String> names = new ArrayList<>();
        List<Boolean> good = new ArrayList<>();
        for (StatusEffectInstance e : p.getStatusEffects()) {
            if (names.size() >= 8) break;
            String time = e.isInfinite() ? "inf"
                    : String.format("%d:%02d", e.getDuration() / 20 / 60, e.getDuration() / 20 % 60);
            names.add(e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1) + "  " + time);
            good.add(e.getEffectType().value().isBeneficial());
        }
        if (names.isEmpty()) return;
        int maxW = 0;
        for (String s : names) maxW = Math.max(maxW, tr.getWidth(s));
        int pw = maxW + 28;
        int ph = names.size() * 12 + 8;
        Draw.roundRect(ctx, x, y, pw, ph, 9, Draw.PANEL);
        for (int i = 0; i < names.size(); i++) {
            Draw.circle(ctx, x + 10, y + 10 + i * 12, 3, good.get(i) ? Draw.GREEN : Draw.RED);
            ctx.drawText(tr, names.get(i), x + 18, y + 6 + i * 12, Draw.WHITE, true);
        }
    }

    // ---------- броня справа ----------
    private static void armorPanel(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int w, int h) {
        int x = w - 32;
        int y = h / 2 - 54;
        for (int i = 0; i < ARMOR.length; i++) {
            int sy = y + i * 28;
            ItemStack s = p.getEquippedStack(ARMOR[i]);
            Draw.roundRect(ctx, x, sy, 24, 24, 9, Draw.PANEL);
            if (s.isEmpty()) {
                Draw.circle(ctx, x + 12, sy + 12, 2, 0x55FFFFFF);
                continue;
            }
            ctx.drawItem(s, x + 4, sy + 3);
            int max = s.getMaxDamage();
            if (max > 0) {
                float pct = (max - s.getDamage()) / (float) max;
                int col = pct > 0.5f ? Draw.GREEN : pct > 0.2f ? Draw.GOLD : Draw.RED;
                Draw.roundRect(ctx, x + 4, sy + 20, 16, 2, 1, 0xFF2A2A33);
                Draw.roundRect(ctx, x + 4, sy + 20, Math.max(2, (int) (16 * pct)), 2, 1, col);
                String t = Math.round(pct * 100) + "%";
                ctx.drawText(tr, t, x - tr.getWidth(t) - 4, sy + 8, col, true);
            }
        }
    }

    // ---------- клавиши ----------
    private static void keystrokes(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h) {
        int cx = w - 77;
        int cy = h - 78;
        key(ctx, tr, "W", mc.options.forwardKey, cx + 23, cy, 20, 20);
        key(ctx, tr, "A", mc.options.leftKey, cx, cy + 23, 20, 20);
        key(ctx, tr, "S", mc.options.backKey, cx + 23, cy + 23, 20, 20);
        key(ctx, tr, "D", mc.options.rightKey, cx + 46, cy + 23, 20, 20);
        key(ctx, tr, "ЛКМ", mc.options.attackKey, cx, cy + 46, 33, 18);
        key(ctx, tr, "ПКМ", mc.options.useKey, cx + 33, cy + 46, 33, 18);
    }

    private static void key(DrawContext ctx, TextRenderer tr, String label, KeyBinding kb,
                            int x, int y, int kw, int kh) {
        boolean down = kb.isPressed();
        Draw.roundRect(ctx, x, y, kw, kh, 7, down ? 0xE6FFFFFF : Draw.PANEL);
        ctx.drawText(tr, label, x + (kw - tr.getWidth(label)) / 2, y + (kh - 8) / 2,
                down ? 0xFF101826 : Draw.WHITE, false);
    }

    // ---------- цель ----------
    private static void targetPanel(DrawContext ctx, TextRenderer tr, int w, int h) {
        LivingEntity t = NewYearVisualsClient.target;
        long now = System.currentTimeMillis();
        if (t == null || !t.isAlive() || now - NewYearVisualsClient.lastHitMs > 5000) return;
        int bx = w / 2 - 59;
        int by = h / 2 + 28;
        Draw.roundRect(ctx, bx - 6, by - 6, 130, 42, 11, Draw.PANEL);
        ctx.drawText(tr, t.getDisplayName(), bx, by, Draw.WHITE, true);
        float hp = t.getHealth();
        float max = Math.max(1f, t.getMaxHealth());
        float ratio = Math.max(0f, Math.min(1f, hp / max));
        int col = ratio > 0.5f ? Draw.GREEN : ratio > 0.25f ? Draw.GOLD : Draw.RED;
        Draw.roundRect(ctx, bx, by + 12, 118, 8, 4, 0xFF2A2A33);
        if (ratio > 0f) Draw.roundRect(ctx, bx, by + 12, Math.max(8, (int) (118 * ratio)), 8, 4, col);
        ctx.drawText(tr, String.format("%.1f / %.1f", hp, max), bx, by + 23, Draw.WHITE, true);
    }
}
