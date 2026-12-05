package ru.newyear.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;

/** Плавный зум на удержание клавиши (меняет FOV, на сервер ничего не отправляет). */
public final class Zoom {
    private static boolean active;
    private static float cur;
    private static int orig;

    private Zoom() {}

    public static void frame(MinecraftClient mc, boolean pressed) {
        if (mc.options == null) return;
        boolean want = Settings.ZOOM.on && pressed && mc.currentScreen == null && mc.player != null;
        SimpleOption<Integer> fov = mc.options.getFov();
        if (want && !active) {
            active = true;
            orig = fov.getValue();
            cur = orig;
        }
        if (!active) return;
        float target = want ? Settings.zoomFov : orig;
        cur += (target - cur) * 0.3f;
        int v = Math.round(cur);
        if (!want && Math.abs(cur - orig) < 0.6f) {
            v = orig;
            active = false;
        }
        if (fov.getValue() != v) fov.setValue(v);
    }

    public static void reset(MinecraftClient mc) {
        if (active && mc.options != null) {
            mc.options.getFov().setValue(orig);
            active = false;
        }
    }
}
