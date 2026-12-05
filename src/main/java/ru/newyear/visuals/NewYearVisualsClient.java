package ru.newyear.visuals;

import net.fabricmc.api.ClientModInitializer;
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
    private static KeyBinding menuKey;

    private static final int[] COLORS = {0xE62832, 0x32C850, 0xFFD23C};

    @Override
    public void onInitializeClient() {
        Settings.load();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.newyearvisuals.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.newyearvisuals"));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        AttackEntityCallback.EVENT.register(this::onAttack);
        HudRenderCallback.EVENT.register(Hud::render);
        EditMode.init();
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

    /** true, если в настройках игры частицы стоят на минимуме (класс не импортируем, сравниваем по имени). */
    private static boolean minimalParticles(MinecraftClient mc) {
        return "MINIMAL".equals(String.valueOf(mc.options.getParticles().getValue()));
    }

    private static void burst(Entity e, boolean crit) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientWorld w = mc.world;
        if (w == null || minimalParticles(mc)) return;
        Random r = w.random;
        double cx = e.getX(), cy = e.getY() + e.getHeight() * 0.6, cz = e.getZ();
        int n = crit ? 22 : 10;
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

    private void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) return;

        while (menuKey.wasPressed()) {
            if (mc.currentScreen == null) mc.setScreen(new MenuScreen());
        }

        // комбо сбрасывается, когда по тебе попали, или через 3 секунды без ударов
        if (p.hurtTime > lastHurtTime) combo = 0;
        lastHurtTime = p.hurtTime;
        long now = System.currentTimeMillis();
        if (now - lastHitMs > 3000) combo = 0;
        while (!hits.isEmpty() && now - hits.peekFirst() > 1000) hits.pollFirst();

        // снег не спавним, если в настройках игры частицы на минимуме
        if (Settings.SNOW.on && !minimalParticles(mc)) {
            Random r = mc.world.random;
            int n = Settings.snowDensity * 2;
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
