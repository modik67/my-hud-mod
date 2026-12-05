package ru.newyear.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

public final class Hud {
    public static final int N = 7;
    public static final int CENTER = 0, INFO = 1, EFFECTS = 2, ARMOR = 3, KEYS = 4, TARGET = 5, COUNTERS = 6;
    public static final String[] NAMES = {"HUD", "Инфо", "Эффекты", "Броня", "Клавиши", "Цель", "Счётчики"};
    /** Последние нарисованные прямоугольники элементов: x, y, ширина, высота. */
    public static final int[][] RECT = new int[N][4];
    /** Позиция элемента по умолчанию (без смещения). */
    public static final int[][] BASE = new int[N][2];
    public static final boolean[] SHOWN = new boolean[N];
    public static boolean editing;

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Text NAME_TEXT = Draw.festive("NewYear Client");
    private static final int[] BULB_COLS = {0xFFE62832, 0xFF32C850, 0xFFFFD23C, 0xFF4A90F0};

    // кэши, чтобы не собирать строки каждый кадр
    private static long infoAt, effAt, cdAt;
    private static final String[] infoLines = new String[5];
    private static int infoN, infoW;
    private static final String[] effLines = new String[8];
    private static final boolean[] effGood = new boolean[8];
    private static int effN, effW;
    private static boolean effEditing;
    private static String cdText = "";
    private static int lastCombo = -1, lastHitsN = -1;
    private static MutableText combatText = Text.empty();
    private static float lastHp = -1, lastMax = -1;
    private static String hpText = "";
    private static int nameW = -1;

    // гирлянда
    private static int lightsW = -1, wireRuns, bulbCount;
    private static int[] wireStart, wireEnd, wireY, bulbX, bulbY;

    // CPS
    private static boolean lDown, rDown;
    private static final Deque<Long> L_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> R_CLICKS = new ArrayDeque<>();

    private Hud() {}

    private static int[] place(int id, int bx, int by, int ew, int eh, int w, int h) {
        int x = Math.max(0, Math.min(bx + Settings.dx[id], w - ew));
        int y = Math.max(0, Math.min(by + Settings.dy[id], h - eh));
        int[] r = RECT[id];
        r[0] = x;
        r[1] = y;
        r[2] = ew;
        r[3] = eh;
        BASE[id][0] = bx;
        BASE[id][1] = by;
        SHOWN[id] = true;
        return r;
    }

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        Arrays.fill(SHOWN, false);
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.options.hudHidden) return;
        editing = mc.currentScreen instanceof ChatScreen;
        TextRenderer tr = mc.textRenderer;
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();
        long now = System.currentTimeMillis();

        if (Settings.KEYS.on && Settings.K_CPS.on) pollCps(mc, now);
        if (Settings.LIGHTS.on && Settings.boostLevel() < 2) lights(ctx, w, now);
        if (Settings.HUD.on) centerHud(ctx, mc, tr, w, h, now);
        if (Settings.INFO.on) infoPanel(ctx, mc, tr, p, w, h, now);
        if (Settings.EFFECTS.on) effectsPanel(ctx, tr, p, w, h, now);
        if (Settings.ARMOR.on) armorPanel(ctx, tr, p, w, h);
        if (Settings.KEYS.on) keystrokes(ctx, mc, tr, w, h, now);
        if (Settings.TARGET.on) targetPanel(ctx, tr, p, w, h, now);
        if (Settings.COUNTERS.on) countersPanel(ctx, tr, p, w, h, now);
    }

    // ---------- гирлянда сверху ----------
    private static void buildLights(int w) {
        lightsW = w;
        int[] ys = new int[Math.max(1, w)];
        for (int x = 0; x < w; x++) ys[x] = 1 + (int) (4 * Math.sin(Math.PI * ((x % 36) / 36.0)));
        wireStart = new int[Math.max(1, w)];
        wireEnd = new int[Math.max(1, w)];
        wireY = new int[Math.max(1, w)];
        wireRuns = 0;
        int s = 0;
        for (int x = 1; x <= w; x++) {
            if (x == w || ys[x] != ys[s]) {
                wireStart[wireRuns] = s;
                wireEnd[wireRuns] = x;
                wireY[wireRuns] = ys[s];
                wireRuns++;
                s = x;
            }
        }
        bulbCount = 0;
        bulbX = new int[w / 12 + 2];
        bulbY = new int[w / 12 + 2];
        for (int x = 6; x < w; x += 12) {
            bulbX[bulbCount] = x;
            bulbY[bulbCount] = ys[x] + 4;
            bulbCount++;
        }
    }

    private static void lights(DrawContext ctx, int w, long now) {
        if (w <= 0) return;
        if (lightsW != w) buildLights(w);
        if (Settings.L_WIRE.on) {
            for (int i = 0; i < wireRuns; i++) {
                ctx.fill(wireStart[i], wireY[i], wireEnd[i], wireY[i] + 1, 0xFF1D3A2A);
            }
        }
        boolean blink = Settings.L_BLINK.on;
        for (int i = 0; i < bulbCount; i++) {
            int c = BULB_COLS[blink ? (int) ((now / 400 + i) % 4) : i % 4];
            if (blink && ((now / 250 + i) % 3) == 0) c = (c & 0x00FFFFFF) | 0x80000000;
            Draw.circle(ctx, bulbX[i], bulbY[i], 2, c);
        }
    }

    // ---------- центральный HUD ----------
    private static void centerHud(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, long now) {
        boolean showName = Settings.C_NAME.on, showUser = Settings.C_USER.on;
        if (nameW < 0) nameW = tr.getWidth(NAME_TEXT);
        String user = mc.getSession().getUsername();
        int userW = showUser ? tr.getWidth(user) : 0;

        int aw = 0;
        if (showName || showUser) {
            aw = 24 + (showName ? nameW : 0) + (showName && showUser ? 14 : 0) + userW;
        }

        String cd = null;
        if (Settings.C_TIMER.on) {
            if (now - cdAt > 500) {
                cdAt = now;
                cdText = countdown();
            }
            cd = cdText;
        }
        int bw = cd == null ? 0 : tr.getWidth(cd) + 20;

        int cw = 0;
        if (Settings.COMBAT.on) {
            int combo = NewYearVisualsClient.combo;
            int hitsN = NewYearVisualsClient.hits.size();
            if (combo != lastCombo || hitsN != lastHitsN) {
                lastCombo = combo;
                lastHitsN = hitsN;
                final int comboColor = combo >= 3 ? 0xFFD23C : 0xFFFFFF;
                combatText = Text.literal("Удары/с: " + hitsN)
                        .append(Text.literal("   Комбо: " + combo).styled(s -> s.withColor(comboColor)));
            }
            cw = tr.getWidth(combatText) + 20;
        }

        int maxW = Math.max(aw, Math.max(bw, cw));
        if (maxW == 0) return;
        int eh = 0;
        if (aw > 0) eh += 20;
        if (bw > 0) eh += (eh > 0 ? 4 : 0) + 16;
        if (cw > 0) eh += (eh > 0 ? 4 : 0) + 16;

        int[] r = place(CENTER, (w - maxW) / 2, 12, maxW, eh, w, h);
        int cx = r[0] + maxW / 2;
        int y = r[1];
        if (aw > 0) {
            int x = cx - aw / 2;
            Draw.roundRect(ctx, x, y, aw, 20, 10, Draw.PANEL);
            int tx = x + 12;
            if (showName) {
                ctx.drawText(tr, NAME_TEXT, tx, y + 6, Draw.WHITE, true);
                tx += nameW;
            }
            if (showName && showUser) {
                Draw.circle(ctx, tx + 7, y + 10, 2, Draw.GOLD);
                tx += 14;
            }
            if (showUser) ctx.drawText(tr, user, tx, y + 6, Draw.WHITE, true);
            y += 24;
        }
        if (bw > 0) {
            int x = cx - bw / 2;
            Draw.roundRect(ctx, x, y, bw, 16, 8, Draw.PANEL);
            ctx.drawText(tr, cd, x + 10, y + 4, Draw.GOLD, true);
            y += 20;
        }
        if (cw > 0) {
            int x = cx - cw / 2;
            Draw.roundRect(ctx, x, y, cw, 16, 8, Draw.PANEL);
            ctx.drawText(tr, combatText, x + 10, y + 4, Draw.WHITE, true);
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
    private static void infoPanel(DrawContext ctx, MinecraftClient mc, TextRenderer tr,
                                  ClientPlayerEntity p, int w, int h, long now) {
        if (now - infoAt > 200) {
            infoAt = now;
            infoN = 0;
            if (Settings.I_FPS.on) infoLines[infoN++] = "FPS: " + mc.getCurrentFps();
            if (Settings.I_PING.on) {
                int ping = 0;
                if (mc.getNetworkHandler() != null) {
                    PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                    if (e != null) ping = e.getLatency();
                }
                infoLines[infoN++] = "Пинг: " + ping + " мс";
            }
            if (Settings.I_XYZ.on) infoLines[infoN++] = "XYZ: " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ();
            if (Settings.I_TIME.on) {
                LocalTime lt = LocalTime.now();
                infoLines[infoN++] = String.format("Время: %02d:%02d", lt.getHour(), lt.getMinute());
            }
            if (Settings.I_DIR.on) {
                String d = switch (p.getHorizontalFacing()) {
                    case NORTH -> "Север";
                    case SOUTH -> "Юг";
                    case EAST -> "Восток";
                    default -> "Запад";
                };
                infoLines[infoN++] = "Курс: " + d;
            }
            int maxW = 0;
            for (int i = 0; i < infoN; i++) maxW = Math.max(maxW, tr.getWidth(infoLines[i]));
            infoW = maxW + 18;
        }
        if (infoN == 0) return;
        int ph = infoN * 11 + 8;
        int[] r = place(INFO, 8, 16, infoW, ph, w, h);
        Draw.roundRect(ctx, r[0], r[1], infoW, ph, 9, Draw.PANEL);
        for (int i = 0; i < infoN; i++) {
            ctx.drawText(tr, infoLines[i], r[0] + 9, r[1] + 5 + i * 11, Draw.WHITE, true);
        }
    }

    // ---------- эффекты зелий ----------
    private static String effLine(StatusEffectInstance e) {
        StringBuilder sb = new StringBuilder(e.getEffectType().value().getName().getString());
        if (Settings.E_LEVEL.on) sb.append(' ').append(e.getAmplifier() + 1);
        if (Settings.E_TIMER.on) {
            sb.append("  ");
            if (e.isInfinite()) {
                sb.append("inf");
            } else {
                int s = e.getDuration() / 20;
                sb.append(s / 60).append(':');
                if (s % 60 < 10) sb.append('0');
                sb.append(s % 60);
            }
        }
        return sb.toString();
    }

    private static void effectsPanel(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p,
                                     int w, int h, long now) {
        if (now - effAt > 400 || editing != effEditing) {
            effAt = now;
            effEditing = editing;
            effN = 0;
            for (StatusEffectInstance e : p.getStatusEffects()) {
                if (effN >= effLines.length) break;
                effLines[effN] = effLine(e);
                effGood[effN] = e.getEffectType().value().isBeneficial();
                effN++;
            }
            if (effN == 0 && editing) {
                effLines[0] = "Скорость 2  1:30";
                effGood[0] = true;
                effLines[1] = "Слабость 1  0:45";
                effGood[1] = false;
                effN = 2;
            }
            int maxW = 0;
            for (int i = 0; i < effN; i++) maxW = Math.max(maxW, tr.getWidth(effLines[i]));
            effW = maxW + 28;
        }
        if (effN == 0) return;
        int ph = effN * 12 + 8;
        int by = 16 + (Settings.INFO.on && infoN > 0 ? infoN * 11 + 12 : 0);
        int[] r = place(EFFECTS, 8, by, effW, ph, w, h);
        Draw.roundRect(ctx, r[0], r[1], effW, ph, 9, Draw.PANEL);
        for (int i = 0; i < effN; i++) {
            Draw.circle(ctx, r[0] + 10, r[1] + 10 + i * 12, 3, effGood[i] ? Draw.GREEN : Draw.RED);
            ctx.drawText(tr, effLines[i], r[0] + 18, r[1] + 6 + i * 12, Draw.WHITE, true);
        }
    }

    // ---------- броня справа ----------
    private static void armorPanel(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int w, int h) {
        int[] r = place(ARMOR, w - 32, h / 2 - 54, 24, 108, w, h);
        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            int sx = r[0], sy = r[1] + i * 28;
            ItemStack s = p.getEquippedStack(ARMOR_SLOTS[i]);
            Draw.roundRect(ctx, sx, sy, 24, 24, 9, Draw.PANEL);
            if (s.isEmpty()) {
                Draw.circle(ctx, sx + 12, sy + 12, 2, 0x55FFFFFF);
                continue;
            }
            ctx.drawItem(s, sx + 4, sy + 3);
            int max = s.getMaxDamage();
            if (max > 0) {
                float pct = (max - s.getDamage()) / (float) max;
                int col = pct > 0.5f ? Draw.GREEN : pct > 0.2f ? Draw.GOLD : Draw.RED;
                if (Settings.A_BAR.on) {
                    Draw.roundRect(ctx, sx + 4, sy + 20, 16, 2, 1, 0xFF2A2A33);
                    Draw.roundRect(ctx, sx + 4, sy + 20, Math.max(2, (int) (16 * pct)), 2, 1, col);
                }
                if (Settings.A_PCT.on) {
                    String t = Math.round(pct * 100) + "%";
                    ctx.drawText(tr, t, sx - tr.getWidth(t) - 4, sy + 8, col, true);
                }
            }
        }
    }

    // ---------- клавиши и CPS ----------
    private static void pollCps(MinecraftClient mc, long now) {
        long win = mc.getWindow().getHandle();
        boolean l = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (mc.currentScreen == null) {
            if (l && !lDown) L_CLICKS.addLast(now);
            if (r && !rDown) R_CLICKS.addLast(now);
        }
        lDown = l;
        rDown = r;
        while (!L_CLICKS.isEmpty() && now - L_CLICKS.peekFirst() > 1000) L_CLICKS.pollFirst();
        while (!R_CLICKS.isEmpty() && now - R_CLICKS.peekFirst() > 1000) R_CLICKS.pollFirst();
    }

    private static void keystrokes(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, long now) {
        boolean mouse = Settings.K_MOUSE.on, cps = Settings.K_CPS.on;
        int eh = (mouse ? 64 : 43) + (cps ? 17 : 0);
        int[] r = place(KEYS, w - 74, h - 86, 66, eh, w, h);
        int cx = r[0], cy = r[1];
        key(ctx, tr, "W", mc.options.forwardKey, cx + 23, cy, 20, 20);
        key(ctx, tr, "A", mc.options.leftKey, cx, cy + 23, 20, 20);
        key(ctx, tr, "S", mc.options.backKey, cx + 23, cy + 23, 20, 20);
        key(ctx, tr, "D", mc.options.rightKey, cx + 46, cy + 23, 20, 20);
        if (mouse) {
            key(ctx, tr, "ЛКМ", mc.options.attackKey, cx, cy + 46, 33, 18);
            key(ctx, tr, "ПКМ", mc.options.useKey, cx + 33, cy + 46, 33, 18);
        }
        if (cps) {
            int py = cy + (mouse ? 67 : 46);
            Draw.roundRect(ctx, cx, py, 66, 14, 7, Draw.PANEL);
            String t = "CPS " + L_CLICKS.size() + " | " + R_CLICKS.size();
            ctx.drawText(tr, t, cx + (66 - tr.getWidth(t)) / 2, py + 3, Draw.GOLD, true);
        }
    }

    private static void key(DrawContext ctx, TextRenderer tr, String label, KeyBinding kb,
                            int x, int y, int kw, int kh) {
        boolean down = kb.isPressed();
        Draw.roundRect(ctx, x, y, kw, kh, 7, down ? 0xE6FFFFFF : Draw.PANEL);
        ctx.drawText(tr, label, x + (kw - tr.getWidth(label)) / 2, y + (kh - 8) / 2,
                down ? 0xFF101826 : Draw.WHITE, false);
    }

    // ---------- счётчики: тотемы, яблоки, жемчуг, кристаллы ----------
    private static ItemStack[] ctIcons;
    private static final int[] ctCount = new int[4];
    private static final boolean[] ctOn = new boolean[4];
    private static long ctAt;

    private static void countersPanel(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p,
                                      int w, int h, long now) {
        if (ctIcons == null) {
            ctIcons = new ItemStack[]{new ItemStack(Items.TOTEM_OF_UNDYING), new ItemStack(Items.GOLDEN_APPLE),
                    new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.END_CRYSTAL)};
        }
        if (now - ctAt > 250) {
            ctAt = now;
            Arrays.fill(ctCount, 0);
            PlayerInventory inv = p.getInventory();
            for (int i = 0; i < inv.size(); i++) {
                ItemStack s = inv.getStack(i);
                if (s.isEmpty()) continue;
                Item it = s.getItem();
                if (it == Items.TOTEM_OF_UNDYING) ctCount[0] += s.getCount();
                else if (it == Items.GOLDEN_APPLE || it == Items.ENCHANTED_GOLDEN_APPLE) ctCount[1] += s.getCount();
                else if (it == Items.ENDER_PEARL) ctCount[2] += s.getCount();
                else if (it == Items.END_CRYSTAL) ctCount[3] += s.getCount();
            }
        }
        ctOn[0] = Settings.CT_TOTEM.on;
        ctOn[1] = Settings.CT_GAPPLE.on;
        ctOn[2] = Settings.CT_PEARL.on;
        ctOn[3] = Settings.CT_CRYSTAL.on;
        int n = 0;
        for (boolean b : ctOn) if (b) n++;
        if (n == 0) return;
        int[] r = place(COUNTERS, 8, h / 2 - 20, 44, n * 24 - 4, w, h);
        int y = r[1];
        for (int i = 0; i < 4; i++) {
            if (!ctOn[i]) continue;
            Draw.roundRect(ctx, r[0], y, 44, 20, 10, Draw.PANEL);
            ctx.drawItem(ctIcons[i], r[0] + 3, y + 2);
            ctx.drawText(tr, String.valueOf(ctCount[i]), r[0] + 22, y + 6,
                    ctCount[i] == 0 ? 0xFF7A8294 : Draw.WHITE, true);
            y += 24;
        }
    }

    // ---------- цель (невидимых не показываем) ----------
    private static void targetPanel(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p,
                                    int w, int h, long now) {
        LivingEntity t = NewYearVisualsClient.target;
        boolean real = t != null && t.isAlive() && now - NewYearVisualsClient.lastHitMs <= 5000
                && !t.isInvisibleTo(p);
        if (!real && !editing) return;
        boolean nm = Settings.T_NAME.on, hpTxt = Settings.T_HP.on, bar = Settings.T_BAR.on;
        if (!nm && !hpTxt && !bar) return;

        int ph = 10 + (nm ? 12 : 0) + (bar ? 12 : 0) + (hpTxt ? 11 : 0);
        int[] r = place(TARGET, w / 2 - 65, h / 2 + 22, 130, ph, w, h);
        float hp = real ? t.getHealth() : 14f;
        float max = real ? Math.max(1f, t.getMaxHealth()) : 20f;
        Text name = real ? t.getDisplayName() : Text.literal("Цель");

        Draw.roundRect(ctx, r[0], r[1], 130, ph, 11, Draw.PANEL);
        int x = r[0] + 6, y = r[1] + 5;
        if (nm) {
            ctx.drawText(tr, name, x, y, Draw.WHITE, true);
            y += 12;
        }
        if (bar) {
            float ratio = Math.max(0f, Math.min(1f, hp / max));
            int col = ratio > 0.5f ? Draw.GREEN : ratio > 0.25f ? Draw.GOLD : Draw.RED;
            Draw.roundRect(ctx, x, y, 118, 8, 4, 0xFF2A2A33);
            if (ratio > 0f) Draw.roundRect(ctx, x, y, Math.max(8, (int) (118 * ratio)), 8, 4, col);
            y += 12;
        }
        if (hpTxt) {
            if (hp != lastHp || max != lastMax) {
                lastHp = hp;
                lastMax = max;
                hpText = String.format("%.1f / %.1f", hp, max);
            }
            ctx.drawText(tr, hpText, x, y, Draw.WHITE, true);
        }
    }
}
