package ru.newyear.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

public final class Hud {
    private static final int RED = 0xFFE62832;
    private static final int GREEN = 0xFF32C850;
    private static final int GOLD = 0xFFFFD23C;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int PANEL = 0x90101826;
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private Hud() {}

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (!NewYearVisualsClient.hudOn || p == null || mc.options.hudHidden) return;
        TextRenderer tr = mc.textRenderer;
        long now = System.currentTimeMillis();

        // --- статистика ударов ---
        int x = 8, y = 8;
        ctx.fill(x - 4, y - 4, x + 104, y + 28, PANEL);
        ctx.fill(x - 4, y - 4, x + 104, y - 2, RED);
        ctx.fill(x - 4, y - 2, x + 104, y - 1, GREEN);
        ctx.drawText(tr, "Удары/с: " + NewYearVisualsClient.hits.size(), x, y + 2, WHITE, true);
        int combo = NewYearVisualsClient.combo;
        ctx.drawText(tr, "Комбо: " + combo, x, y + 14, combo >= 3 ? GOLD : WHITE, true);

        // --- броня ---
        int ay = y + 36;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack s = p.getEquippedStack(slot);
            if (s.isEmpty()) continue;
            ctx.drawItem(s, x, ay);
            int max = s.getMaxDamage();
            if (max > 0) {
                float pct = (max - s.getDamage()) / (float) max;
                int col = pct > 0.5f ? GREEN : pct > 0.2f ? GOLD : RED;
                ctx.drawText(tr, Math.round(pct * 100) + "%", x + 20, ay + 4, col, true);
            }
            ay += 18;
        }

        // --- цель ---
        LivingEntity t = NewYearVisualsClient.target;
        if (t != null && t.isAlive() && now - NewYearVisualsClient.lastHitMs < 5000) {
            int w = mc.getWindow().getScaledWidth();
            int h = mc.getWindow().getScaledHeight();
            int bx = w / 2 - 55, by = h / 2 + 26;
            ctx.fill(bx - 3, by - 3, bx + 113, by + 32, PANEL);
            ctx.fill(bx - 3, by - 3, bx + 113, by - 2, GREEN);
            ctx.drawText(tr, t.getDisplayName(), bx, by, WHITE, true);
            float hp = t.getHealth();
            float max = Math.max(1f, t.getMaxHealth());
            float ratio = Math.max(0f, Math.min(1f, hp / max));
            int col = ratio > 0.5f ? GREEN : ratio > 0.25f ? GOLD : RED;
            ctx.fill(bx, by + 12, bx + 110, by + 20, 0xFF2A2A33);
            ctx.fill(bx, by + 12, bx + (int) (110 * ratio), by + 20, col);
            ctx.drawText(tr, String.format("%.1f / %.1f", hp, max), bx, by + 22, WHITE, true);
        }
    }
}
