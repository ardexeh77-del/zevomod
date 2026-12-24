package zevo.fx;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class Config {
    public static final boolean[] on = {true, true, true, true};
    public static final int[] anim = {2, 0, 1, 1};

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("zevofx.properties"); }

    public static void load() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) { p.load(r); } catch (IOException e) { return; }
        for (int i = 0; i < on.length; i++) {
            on[i] = Boolean.parseBoolean(p.getProperty("on" + i, "true"));
            try { anim[i] = Math.floorMod(Integer.parseInt(p.getProperty("anim" + i, "0")), Animations.NAMES.length); }
            catch (NumberFormatException ignored) { }
        }
    }

    public static void save() {
        Properties p = new Properties();
        for (int i = 0; i < on.length; i++) {
            p.setProperty("on" + i, String.valueOf(on[i]));
            p.setProperty("anim" + i, String.valueOf(anim[i]));
        }
        try (Writer w = Files.newBufferedWriter(file())) { p.store(w, "Zevo FX"); } catch (IOException ignored) { }
    }
}
