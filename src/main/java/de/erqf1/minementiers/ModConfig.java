package de.erqf1.minementiers;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.erqf1.minementiers.data.GameMode;
import de.erqf1.minementiers.data.Section;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Settings in {@code config/minemen-tiers.json}. */
public final class ModConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Master switch. */
    public boolean enabled = true;
    /** Only look players up while connected to a server whose address contains "minemen". */
    public boolean onlyOnMinemen = true;
    public boolean showInNametag = true;
    public boolean showInTabList = true;
    /** Put the tier in front of the name instead of after it. */
    public boolean prefix = false;
    /** Include the 1.8 classic modes (ELO only) in the hotkey cycle. */
    public boolean includeClassic = true;
    /** Id of the mode currently shown, see {@link GameMode#ALL}. */
    public String mode = "overall";

    private transient Path file;

    public static ModConfig load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("minemen-tiers.json");
        ModConfig config = null;
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                config = GSON.fromJson(reader, ModConfig.class);
            } catch (IOException | RuntimeException e) {
                MinemenTiersClient.LOG.warn("Could not read {}, using defaults", file, e);
            }
        }
        if (config == null) {
            config = new ModConfig();
        }
        config.file = file;
        if (config.currentMode() == null) {
            config.mode = "overall";
        }
        config.save();
        return config;
    }

    public void save() {
        if (file == null) {
            return;
        }
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            MinemenTiersClient.LOG.warn("Could not write {}", file, e);
        }
    }

    public List<GameMode> cycle() {
        List<GameMode> modes = new ArrayList<>();
        for (GameMode m : GameMode.ALL) {
            if (includeClassic || m.section() != Section.CLASSIC) {
                modes.add(m);
            }
        }
        return modes;
    }

    public GameMode currentMode() {
        GameMode m = GameMode.byId(mode);
        if (m == null || !cycle().contains(m)) {
            return null;
        }
        return m;
    }

    /** Moves the selection by {@code step} (1 = next, -1 = previous) and saves. */
    public GameMode step(int step) {
        List<GameMode> modes = cycle();
        GameMode current = currentMode();
        int index = current == null ? 0 : modes.indexOf(current);
        GameMode next = modes.get(Math.floorMod(index + step, modes.size()));
        mode = next.id();
        save();
        return next;
    }
}
