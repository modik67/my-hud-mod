package ru.newyear.visuals;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Настройки мода. Хранятся в .minecraft/config/newyearclient.properties */
public final class Settings {
    public static final List<Flag> ALL = new ArrayList<>();

    public static final class Flag {
        public final String key;
        public boolean on;

        Flag(String key, boolean def) {
            this.key = key;
            this.on = def;
            ALL.add(this);
        }

        public void toggle() {
            on = !on;
        }
    }

    // центральный HUD
    public static final Flag HUD = new Flag("hud", true);
    public static final Flag C_NAME = new Flag("c_name", true);
    public static final Flag C_USER = new Flag("c_user", true);
    public static final Flag C_TIMER = new Flag("c_timer", true);
    public static final Flag COMBAT = new Flag("combat", true);
    // инфо
    public static final Flag INFO = new Flag("info", true);
    public static final Flag I_FPS = new Flag("i_fps", true);
    public static final Flag I_PING = new Flag("i_ping", true);
    public static final Flag I_XYZ = new Flag("i_xyz", true);
    public static final Flag I_DIR = new Flag("i_dir", false);
    // эффекты
    public static final Flag EFFECTS = new Flag("effects", true);
    public static final Flag E_TIMER = new Flag("e_timer", true);
    public static final Flag E_LEVEL = new Flag("e_level", true);
    // броня
    public static final Flag ARMOR = new Flag("armor", true);
    public static final Flag A_PCT = new Flag("a_pct", true);
    public static final Flag A_BAR = new Flag("a_bar", true);
    // клавиши
    public static final Flag KEYS = new Flag("keys", true);
    public static final Flag K_MOUSE = new Flag("k_mouse", true);
    public static final Flag K_CPS = new Flag("k_cps", true);
    // цель
    public static final Flag TARGET = new Flag("target", true);
    public static final Flag T_NAME = new Flag("t_name", true);
    public static final Flag T_HP = new Flag("t_hp", true);
    public static final Flag T_BAR = new Flag("t_bar", true);
    // частицы при ударе
    public static final Flag HITFX = new Flag("hitfx", true);
    public static final Flag F_SNOW = new Flag("f_snow", true);
    public static final Flag F_DUST = new Flag("f_dust", true);
    public static final Flag F_CRIT = new Flag("f_crit", true);
    // снег и гирлянда
    public static final Flag SNOW = new Flag("snow", true);
    public static final Flag LIGHTS = new Flag("lights", true);
    public static final Flag L_BLINK = new Flag("l_blink", true);
    public static final Flag L_WIRE = new Flag("l_wire", true);

    // новые модули
    public static final Flag I_TIME = new Flag("i_time", false);
    public static final Flag COUNTERS = new Flag("counters", true);
    public static final Flag CT_TOTEM = new Flag("ct_totem", true);
    public static final Flag CT_GAPPLE = new Flag("ct_gapple", true);
    public static final Flag CT_PEARL = new Flag("ct_pearl", true);
    public static final Flag CT_CRYSTAL = new Flag("ct_crystal", true);
    public static final Flag FPSBOOST = new Flag("fpsboost", false);
    public static final Flag BG_LIMIT = new Flag("bg_limit", false);
    public static final Flag ZOOM = new Flag("zoom", true);
    public static final Flag SWING = new Flag("swing", false);

    public static int snowDensity = 2;
    /** 1 = баланс, 2 = максимум */
    public static int fpsLevel = 1;
    /** 1 = быстрая, 2 = очень быстрая, 3 = медленная */
    public static int swingMode = 1;
    public static int zoomFov = 30;
    /** Смещения перетаскиваемых элементов HUD (в пикселях интерфейса). */
    public static final int[] dx = new int[8];
    public static final int[] dy = new int[8];

    private Settings() {}

    /** 0 = FPS Boost выключен, иначе 1 или 2. */
    public static int boostLevel() {
        return FPSBOOST.on ? fpsLevel : 0;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("newyearclient.properties");
    }

    private static int num(Properties p, String key, int def) {
        try {
            return Integer.parseInt(p.getProperty(key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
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
        for (Flag fl : ALL) {
            String v = p.getProperty(fl.key);
            if (v != null) fl.on = Boolean.parseBoolean(v);
        }
        snowDensity = Math.max(1, Math.min(3, num(p, "snowDensity", 2)));
        fpsLevel = Math.max(1, Math.min(2, num(p, "fpsLevel", 1)));
        swingMode = Math.max(1, Math.min(3, num(p, "swingMode", 1)));
        zoomFov = Math.max(30, Math.min(70, num(p, "zoomFov", 30)));
        for (int i = 0; i < dx.length; i++) {
            dx[i] = num(p, "dx" + i, 0);
            dy[i] = num(p, "dy" + i, 0);
        }
    }

    public static void save() {
        Properties p = new Properties();
        for (Flag fl : ALL) p.setProperty(fl.key, String.valueOf(fl.on));
        p.setProperty("snowDensity", String.valueOf(snowDensity));
        p.setProperty("fpsLevel", String.valueOf(fpsLevel));
        p.setProperty("swingMode", String.valueOf(swingMode));
        p.setProperty("zoomFov", String.valueOf(zoomFov));
        for (int i = 0; i < dx.length; i++) {
            p.setProperty("dx" + i, String.valueOf(dx[i]));
            p.setProperty("dy" + i, String.valueOf(dy[i]));
        }
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "New Year Client");
        } catch (IOException ignored) {
        }
    }
}
