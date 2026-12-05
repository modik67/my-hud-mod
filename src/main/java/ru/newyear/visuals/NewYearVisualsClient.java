package ru.newyear.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

/** NewYear Client: только клиентская косметика и информация. Меню: Right Shift. */
public class NewYearVisualsClient implements ClientModInitializer {
    public static final Deque<Long> hits = new ArrayDeque<>();
    public static int combo = 0;
    public static long lastHitMs = 0;
    public static LivingEntity target = null;

    private static int lastHurtTime = 0;
    private static KeyBinding menuKey, zoomKey;

    private static int boostApplied = 0;
    private static boolean bgActive = false;
    private static int bgPrevFps = 120;
    private static int swingPhase = 0;

    private static final int[] COLORS = {0xE62832, 0x32C850, 0xFFD23C};

    @Override
    public void onInitializeClient() {
        Settings.load();
        // если в прошлый раз остался бэкап настроек, а FPS Boost выключен, вернём их
        boostApplied = FpsBoost.hasBackup() ? 1 : 0;

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.newyearvisuals.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.newyearvisuals"));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.newyearvisuals.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "category.newyearvisuals"));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        AttackEntityCallback.EVENT.register(this::onAttack);
        HudRenderCallback.EVENT.register(Hud::render);
        HudRenderCallback.EVENT.register((ctx, tick) -> Zoom.frame(MinecraftClient.getInstance(), zoomKey.isPressed()));
        ClientLifecycleEvents.CLIENT_STOPPING.register(Zoom::reset);
        EditMode.init();
    }

    /** true, если в настройках игры частицы стоят на минимуме (сравниваем по имени, без импорта класса). */
    private static boolean minimalParticles(MinecraftClient mc) {
        return "MINIMAL".equals(String.valueOf(mc.options.getParticles().getValue()));
    }

    private ActionResult onAttack(PlayerEntity player, World world, Hand hand, Entity entity, EntityHitResult hit) {
        if (!world.isClient() || !(entity instanceof LivingEntity living)) {
            return ActionResult.PASS;
        }
        long now = System.currentTimeMillis();
        hits.addLast(now);
        combo++;
        lastHitMs = now;
        target = living;

        if (Settings.HITFX.on) {
            boolean crit = player.fallDistance > 0.0F && !player.isOnGround() && !player.isClimbing()
                    && !player.isTouchingWater() && !player.hasVehicle();
            burst(entity, crit);
        }
        return ActionResult.PASS;
    }

    private static void burst(Entity e, boolean crit) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientWorld w = mc.world;
        if (w == null || minimalParticles(mc)) return;
        Random r = w.random;
        double cx = e.getX(), cy = e.getY() + e.getHeight() * 0.6, cz = e.getZ();
        int n = crit ? 22 : 10;
        if (Settings.boostLevel() >= 2) n /= 2;
        for (int i = 0; i < n; i++) {
            ParticleEffect fx;
            if (i % 3 == 0) {
                if (!Settings.F_SNOW.on) continue;
                fx = ParticleTypes.SNOWFLAKE;
            } else {
                if (!Settings.F_DUST.on) continue;
                fx = new DustParticleEffect(COLORS[i % 3], 1.0f);
            }
            w.addParticle(fx,
                    cx + (r.nextDouble() - 0.5) * 0.6, cy + (r.nextDouble() - 0.5) * 0.6, cz + (r.nextDouble() - 0.5) * 0.6,
                    (r.nextDouble() - 0.5) * 0.4, r.nextDouble() * 0.3, (r.nextDouble() - 0.5) * 0.4);
        }
        if (crit && Settings.F_CRIT.on) {
            for (int i = 0; i < 8; i++) {
                w.addParticle(ParticleTypes.FIREWORK, cx, cy, cz,
                        (r.nextDouble() - 0.5) * 0.5, r.nextDouble() * 0.4, (r.nextDouble() - 0.5) * 0.5);
            }
        }
    }

    /** Анимация взмаха: ускоряем или замедляем только визуальную часть (на сервер не влияет). */
    private static void swing(ClientPlayerEntity p) {
        if (!Settings.SWING.on || !p.handSwinging) {
            swingPhase = 0;
            return;
        }
        int mode = Settings.swingMode;
        int add;
        if (mode == 2) add = 1;
        else if (mode == 1) add = (swingPhase++ % 2 == 0) ? 1 : 0;
        else add = (swingPhase++ % 2 == 0) ? -1 : 0;
        int t = Math.max(-1, p.handSwingTicks + add);
        if (t >= 6) {
            p.handSwingTicks = 0;
            p.handSwinging = false;
            p.handSwingProgress = 0f;
        } else {
            p.handSwingTicks = t;
            p.handSwingProgress = Math.max(0, t) / 6.0f;
        }
    }

    private void onTick(MinecraftClient mc) {
        if (mc.options == null) return;

        // FPS Boost: применить или вернуть настройки при смене состояния
        int want = Settings.boostLevel();
        if (want != boostApplied) {
            if (want == 0) FpsBoost.restore(mc);
            else FpsBoost.apply(mc, want);
            boostApplied = want;
        }

        // ограничение FPS, когда окно игры не в фокусе
        boolean focused = mc.isWindowFocused();
        if (Settings.BG_LIMIT.on && !focused && !bgActive) {
            bgPrevFps = mc.options.getMaxFps().getValue();
            mc.options.getMaxFps().setValue(20);
            bgActive = true;
        } else if (bgActive && (focused || !Settings.BG_LIMIT.on)) {
            mc.options.getMaxFps().setValue(bgPrevFps);
            bgActive = false;
        }

        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) return;

        while (menuKey.wasPressed()) {
            if (mc.currentScreen == null) mc.setScreen(new MenuScreen());
        }

        swing(p);

        // комбо сбрасывается, когда по тебе попали, или через 3 секунды без ударов
        if (p.hurtTime > lastHurtTime) combo = 0;
        lastHurtTime = p.hurtTime;
        long now = System.currentTimeMillis();
        if (now - lastHitMs > 3000) combo = 0;
        while (!hits.isEmpty() && now - hits.peekFirst() > 1000) hits.pollFirst();

        // снег: не спавним при минимуме частиц и в режиме FPS Boost "Максимум"
        if (Settings.SNOW.on && Settings.boostLevel() < 2 && !minimalParticles(mc)) {
            Random r = mc.world.random;
            int n = Settings.boostLevel() == 1 ? 2 : Settings.snowDensity * 2;
            for (int i = 0; i < n; i++) {
                double x = p.getX() + (r.nextDouble() - 0.5) * 16;
                double y = p.getY() + 2 + r.nextDouble() * 6;
                double z = p.getZ() + (r.nextDouble() - 0.5) * 16;
                if (mc.world.isSkyVisible(BlockPos.ofFloored(x, y, z))) {
                    mc.world.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, 0, -0.04, 0);
                }
            }
        }
    }
}
