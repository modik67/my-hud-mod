package ru.newyear.visuals;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Настройки мода. Хранятся в .minecraft/config/newyearclient.properties */
public final class Settings {
    public static boolean hud = true;
    public static boolean combat = true;
    public static boolean info = true;
    public static boolean effects = true;
    public static boolean armor = true;
    public static boolean keys = true;
    public static boolean target = true;
    public static boolean hitFx = true;
    public static boolean snow = true;
    public static boolean lights = true;
    public static int snowDensity = 2;

    private Settings() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("newyearclient.properties");
    }

    private static boolean b(Properties p, String key, boolean def) {
        String v = p.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v);
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(f)) {
            p.load(in);
        } catch (IOException e) {
            return;
        }
        hud = b(p, "hud", hud);
        combat = b(p, "combat", combat);
        info = b(p, "info", info);
        effects = b(p, "effects", effects);
        armor = b(p, "armor", armor);
        keys = b(p, "keys", keys);
        target = b(p, "target", target);
        hitFx = b(p, "hitFx", hitFx);
        snow = b(p, "snow", snow);
        lights = b(p, "lights", lights);
        try {
            snowDensity = Math.max(1, Math.min(3, Integer.parseInt(p.getProperty("snowDensity", "2"))));
        } catch (NumberFormatException ignored) {
            snowDensity = 2;
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("hud", String.valueOf(hud));
        p.setProperty("combat", String.valueOf(combat));
        p.setProperty("info", String.valueOf(info));
        p.setProperty("effects", String.valueOf(effects));
        p.setProperty("armor", String.valueOf(armor));
        p.setProperty("keys", String.valueOf(keys));
        p.setProperty("target", String.valueOf(target));
        p.setProperty("hitFx", String.valueOf(hitFx));
        p.setProperty("snow", String.valueOf(snow));
        p.setProperty("lights", String.valueOf(lights));
        p.setProperty("snowDensity", String.valueOf(snowDensity));
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "New Year Client");
        } catch (IOException ignored) {
        }
    }
}
