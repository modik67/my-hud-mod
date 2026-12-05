package ru.newyear.visuals;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * FPS Boost: применяет облегчённый профиль настроек графики и умеет вернуть твои исходные.
 * Твои настройки сохраняются в config/newyearclient_backup.properties.
 */
public final class FpsBoost {
    private FpsBoost() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("newyearclient_backup.properties");
    }

    public static boolean hasBackup() {
        return Files.exists(file());
    }

    private static Properties readBackup() {
        Properties p = new Properties();
        if (hasBackup()) {
            try (InputStream in = Files.newInputStream(file())) {
                p.load(in);
            } catch (IOException ignored) {
            }
        }
        return p;
    }

    private static void writeBackup(Properties p) {
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "Original video settings");
        } catch (IOException ignored) {
        }
    }

    private static int gi(Properties p, String k, int d) {
        try {
            return Integer.parseInt(p.getProperty(k, String.valueOf(d)));
        } catch (NumberFormatException e) {
            return d;
        }
    }

    private static double gd(Properties p, String k, double d) {
        try {
            return Double.parseDouble(p.getProperty(k, String.valueOf(d)));
        } catch (NumberFormatException e) {
            return d;
        }
    }

    private static boolean gb(Properties p, String k, boolean d) {
        String v = p.getProperty(k);
        return v == null ? d : Boolean.parseBoolean(v);
    }

    /** Порядковый номер значения enum-настройки (графика, облака, частицы). */
    private static <T> int ord(SimpleOption<T> o) {
        T v = o.getValue();
        return v instanceof Enum<?> e ? e.ordinal() : 0;
    }

    @SuppressWarnings("unchecked")
    private static <T> void setOrd(SimpleOption<T> o, int ordinal) {
        T v = o.getValue();
        if (v instanceof Enum<?> e) {
            Object[] all = e.getDeclaringClass().getEnumConstants();
            if (ordinal >= 0 && ordinal < all.length) o.setValue((T) all[ordinal]);
        }
    }

    public static void apply(MinecraftClient mc, int level) {
        GameOptions o = mc.options;
        Properties b = readBackup();
        if (b.isEmpty()) {
            b.setProperty("view", String.valueOf(o.getViewDistance().getValue()));
            b.setProperty("sim", String.valueOf(o.getSimulationDistance().getValue()));
            b.setProperty("ent", String.valueOf(o.getEntityDistanceScaling().getValue()));
            b.setProperty("shadow", String.valueOf(o.getEntityShadows().getValue()));
            b.setProperty("blend", String.valueOf(o.getBiomeBlendRadius().getValue()));
            b.setProperty("fps", String.valueOf(o.getMaxFps().getValue()));
            b.setProperty("vsync", String.valueOf(o.getEnableVsync().getValue()));
            b.setProperty("gfx", String.valueOf(ord(o.getGraphicsMode())));
            b.setProperty("clouds", String.valueOf(ord(o.getCloudRenderMode())));
            b.setProperty("particles", String.valueOf(ord(o.getParticles())));
            writeBackup(b);
        }
        boolean max = level >= 2;
        o.getViewDistance().setValue(Math.min(gi(b, "view", 12), max ? 8 : 12));
        o.getSimulationDistance().setValue(Math.min(gi(b, "sim", 12), max ? 6 : 8));
        o.getEntityDistanceScaling().setValue(Math.min(gd(b, "ent", 1.0), max ? 0.5 : 0.75));
        o.getEntityShadows().setValue(false);
        o.getBiomeBlendRadius().setValue(max ? 0 : 1);
        setOrd(o.getGraphicsMode(), 0);
        setOrd(o.getCloudRenderMode(), 0);
        setOrd(o.getParticles(), 1);
        if (max) {
            o.getEnableVsync().setValue(false);
            o.getMaxFps().setValue(260);
        } else {
            o.getEnableVsync().setValue(gb(b, "vsync", true));
            o.getMaxFps().setValue(gi(b, "fps", 120));
        }
        o.write();
    }

    public static void restore(MinecraftClient mc) {
        if (!hasBackup()) return;
        GameOptions o = mc.options;
        Properties b = readBackup();
        o.getViewDistance().setValue(gi(b, "view", 12));
        o.getSimulationDistance().setValue(gi(b, "sim", 12));
        o.getEntityDistanceScaling().setValue(gd(b, "ent", 1.0));
        o.getEntityShadows().setValue(gb(b, "shadow", true));
        o.getBiomeBlendRadius().setValue(gi(b, "blend", 2));
        o.getEnableVsync().setValue(gb(b, "vsync", true));
        o.getMaxFps().setValue(gi(b, "fps", 120));
        setOrd(o.getGraphicsMode(), gi(b, "gfx", 1));
        setOrd(o.getCloudRenderMode(), gi(b, "clouds", 2));
        setOrd(o.getParticles(), gi(b, "particles", 0));
        o.write();
        try {
            Files.deleteIfExists(file());
        } catch (IOException ignored) {
        }
    }
}
