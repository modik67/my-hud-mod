package ru.newyear.visuals;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import org.lwjgl.glfw.GLFW;

/** Режим перемещения: открой чат и тяни элементы HUD мышью. ПКМ по элементу — сбросить позицию. */
public final class EditMode {
    private static int dragging = -1;
    private static int grabX, grabY;

    private EditMode() {}

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof ChatScreen)) return;
            ScreenMouseEvents.allowMouseClick(screen).register((s, mx, my, button) -> onClick(mx, my, button));
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> onRender(client, ctx, mx, my));
            ScreenEvents.remove(screen).register(s -> {
                dragging = -1;
                Settings.save();
            });
        });
    }

    private static boolean onClick(double mx, double my, int button) {
        for (int i = Hud.N - 1; i >= 0; i--) {
            if (!Hud.SHOWN[i]) continue;
            int[] r = Hud.RECT[i];
            if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
                if (button == 0) {
                    dragging = i;
                    grabX = (int) mx - r[0];
                    grabY = (int) my - r[1];
                    return false;
                }
                if (button == 1) {
                    Settings.dx[i] = 0;
                    Settings.dy[i] = 0;
                    Settings.save();
                    return false;
                }
            }
        }
        return true;
    }

    private static void onRender(MinecraftClient client, DrawContext ctx, int mx, int my) {
        int w = client.getWindow().getScaledWidth();
        int h = client.getWindow().getScaledHeight();
        boolean down = GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT)
                == GLFW.GLFW_PRESS;

        if (dragging >= 0) {
            if (!down) {
                dragging = -1;
                Settings.save();
            } else {
                int[] r = Hud.RECT[dragging];
                int nx = Math.max(0, Math.min(mx - grabX, w - r[2]));
                int ny = Math.max(0, Math.min(my - grabY, h - r[3]));
                Settings.dx[dragging] = nx - Hud.BASE[dragging][0];
                Settings.dy[dragging] = ny - Hud.BASE[dragging][1];
            }
        }

        for (int i = 0; i < Hud.N; i++) {
            if (!Hud.SHOWN[i]) continue;
            int[] r = Hud.RECT[i];
            boolean hover = mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
            int col = i == dragging ? Draw.GOLD : hover ? Draw.WHITE : 0x66FFFFFF;
            Draw.border(ctx, r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4, col);
            if (hover || i == dragging) {
                String name = Hud.NAMES[i];
                int tw = client.textRenderer.getWidth(name);
                int ty = r[1] > 14 ? r[1] - 14 : r[1] + r[3] + 4;
                Draw.roundRect(ctx, r[0], ty, tw + 10, 11, 5, 0xE0101826);
                ctx.drawText(client.textRenderer, name, r[0] + 5, ty + 2, Draw.GOLD, false);
            }
        }

        String hint = "Тяни элементы мышью  •  ПКМ — вернуть на место";
        int hw = client.textRenderer.getWidth(hint) + 20;
        Draw.roundRect(ctx, (w - hw) / 2, h - 72, hw, 16, 8, 0xE0101826);
        ctx.drawText(client.textRenderer, hint, (w - hw) / 2 + 10, h - 68, Draw.WHITE, false);
    }
}
