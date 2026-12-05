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
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Новогодние визуалы (только клиент, только косметика и информация):
 *  - частицы-огоньки при ударе (больше при крите)
 *  - мягкий снегопад вокруг игрока
 *  - HUD: удары/сек, комбо, прочность брони, инфо о цели
 */
public class NewYearVisualsClient implements ClientModInitializer {
    public static boolean hudOn = true;
    public static boolean snowOn = true;
    public static boolean hitFxOn = true;

    public static final Deque<Long> hits = new ArrayDeque<>();
    public static int combo = 0;
    public static long lastHitMs = 0;
    public static LivingEntity target = null;

    private static int lastHurtTime = 0;
    private static KeyBinding hudKey, snowKey, hitKey;

    private static final int[] COLORS = {0xE62832, 0x32C850, 0xFFD23C}; // красный, зелёный, золотой

    @Override
    public void onInitializeClient() {
        hudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.newyearvisuals.hud", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.newyearvisuals"));
        snowKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.newyearvisuals.snow", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.newyearvisuals"));
        hitKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.newyearvisuals.hit", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U, "category.newyearvisuals"));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        AttackEntityCallback.EVENT.register(this::onAttack);
        HudRenderCallback.EVENT.register(Hud::render);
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

        if (hitFxOn) {
            boolean crit = player.fallDistance > 0.0F && !player.isOnGround() && !player.isClimbing()
                    && !player.isTouchingWater() && !player.hasVehicle();
            burst(entity, crit);
        }
        return ActionResult.PASS;
    }

    private static void burst(Entity e, boolean crit) {
        ClientWorld w = MinecraftClient.getInstance().world;
        if (w == null) return;
        Random r = w.random;
        double cx = e.getX(), cy = e.getY() + e.getHeight() * 0.6, cz = e.getZ();
        int n = crit ? 22 : 10;
        for (int i = 0; i < n; i++) {
            double px = cx + (r.nextDouble() - 0.5) * 0.6;
            double py = cy + (r.nextDouble() - 0.5) * 0.6;
            double pz = cz + (r.nextDouble() - 0.5) * 0.6;
            double vx = (r.nextDouble() - 0.5) * 0.4;
            double vy = r.nextDouble() * 0.3;
            double vz = (r.nextDouble() - 0.5) * 0.4;
            ParticleEffect fx;
            if (i % 3 == 0) {
                fx = ParticleTypes.SNOWFLAKE;
            } else {
                fx = new DustParticleEffect(COLORS[i % 3], 1.0f);
            }
            w.addParticle(fx, px, py, pz, vx, vy, vz);
        }
        if (crit) {
            for (int i = 0; i < 8; i++) {
                w.addParticle(ParticleTypes.FIREWORK, cx, cy, cz,
                        (r.nextDouble() - 0.5) * 0.5, r.nextDouble() * 0.4, (r.nextDouble() - 0.5) * 0.5);
            }
        }
    }

    private void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) return;

        while (hudKey.wasPressed()) { hudOn = !hudOn; notice(mc, "HUD", hudOn); }
        while (snowKey.wasPressed()) { snowOn = !snowOn; notice(mc, "Снегопад", snowOn); }
        while (hitKey.wasPressed()) { hitFxOn = !hitFxOn; notice(mc, "Частицы при ударе", hitFxOn); }

        // комбо сбрасывается, когда по тебе попали, или через 3 секунды без ударов
        if (p.hurtTime > lastHurtTime) combo = 0;
        lastHurtTime = p.hurtTime;
        long now = System.currentTimeMillis();
        if (now - lastHitMs > 3000) combo = 0;
        while (!hits.isEmpty() && now - hits.peekFirst() > 1000) hits.pollFirst();

        if (snowOn) {
            Random r = mc.world.random;
            for (int i = 0; i < 4; i++) {
                double x = p.getX() + (r.nextDouble() - 0.5) * 16;
                double y = p.getY() + 2 + r.nextDouble() * 6;
                double z = p.getZ() + (r.nextDouble() - 0.5) * 16;
                if (mc.world.isSkyVisible(BlockPos.ofFloored(x, y, z))) {
                    mc.world.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, 0, -0.04, 0);
                }
            }
        }
    }

    private static void notice(MinecraftClient mc, String name, boolean on) {
        if (mc.player != null) {
            mc.player.sendMessage(Text.literal("New Year Visuals: " + name + (on ? " — вкл" : " — выкл")), true);
        }
    }
}
