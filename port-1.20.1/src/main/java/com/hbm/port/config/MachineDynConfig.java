package com.hbm.port.config;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonWriter;
import com.hbm.port.machine.foundry.CrucibleEntity;
import com.hbm.port.machine.icf.IcfControllerEntity;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Port of {@code com.hbm.config.MachineDynConfig}: the dynamically generated
 * {@code hbmMachines.json} config. The protocol is the original one: machine defaults are in
 * place first, the existing file (if any) replaces the values it names, and the file is then
 * rewritten with the full set of values (so deleted entries come back at their defaults and
 * newly added options appear). Every machine is applied and written inside its own try/catch,
 * so one broken entry cannot take the others down.
 *
 * <p>The original collected dummy tile-entity instances from {@code TileMappings.configurables}
 * because 1.7.10 tiles had no-arg constructors and the configurable constants were static
 * fields. Port block entities need a position and state, so entries here are
 * (name, reader, writer) triples over the same static fields instead of dummy instances; the
 * file format, the {@code I/D/L/B:} key prefixes and the rewrite behaviour are unchanged. Only
 * the crucible has ported static configurable fields today ({@code crucible} entry, exact
 * original keys and defaults); the other original machines keep their compiled-in defaults
 * because their ported equivalents use final constants or construction-time tank sizes. See
 * {@code merge/config1/NOTES.md} for the per-machine table.
 */
public final class MachineDynConfig {
    public static final Gson GSON = new Gson();

    /** One machine's dynamic-config entry: read values from its JSON object, write them back. */
    public interface MachineReader {
        void read(JsonObject obj);
    }

    /** One machine's dynamic-config writer. */
    public interface MachineWriter {
        void write(JsonWriter writer) throws IOException;
    }

    public record Entry(String name, MachineReader reader, MachineWriter writer) { }

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static boolean defaultsRegistered;

    private MachineDynConfig() { }

    /** Registers one machine entry; registering the same name twice is ignored. */
    public static void register(String name, MachineReader reader, MachineWriter writer) {
        for (Entry entry : ENTRIES) {
            if (entry.name().equals(name)) return;
        }
        ENTRIES.add(new Entry(name, reader, writer));
    }

    /** The registered entries, in registration order. */
    public static List<Entry> entries() {
        registerDefaults();
        return List.copyOf(ENTRIES);
    }

    /**
     * Registers the ported machines with static configurable fields: the crucible ({@code crucible})
     * and the ICF laser controller ({@code icfLaser}, original keys {@code I:capacitorPower} and
     * {@code I:turboPower}). The original {@code TileEntityMachineHydrotreater} does not implement
     * {@code IConfigurableMachine} and has no dynamic config entry.
     */
    public static void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        register("crucible", CrucibleEntity::readMachineConfig, CrucibleEntity::writeMachineConfig);
        register("icfLaser", IcfControllerEntity::readMachineConfig, IcfControllerEntity::writeMachineConfig);
    }

    /** Re-reads and rewrites the default {@code hbmConfig/hbmMachines.json} (runtime reload command). */
    public static Path reload() {
        initialize();
        return FMLPaths.CONFIGDIR.get().resolve("hbmConfig").resolve("hbmMachines.json");
    }

    /** The original startup call: {@code <config>/hbmConfig/hbmMachines.json} under FMLPaths. */
    public static void initialize() {
        initialize(FMLPaths.CONFIGDIR.get().resolve("hbmConfig").resolve("hbmMachines.json"));
    }

    /**
     * Applies {@code hbmMachines.json} at the given file and rewrites it with the full value
     * set, creating the parent directory if needed. Returns the file that was written.
     */
    public static Path initialize(Path file) {
        registerDefaults();
        try {
            Path dir = file.getParent();
            if (dir != null && !Files.exists(dir)) Files.createDirectories(dir);
            JsonObject json = null;
            if (Files.exists(file)) {
                try (FileReader reader = new FileReader(file.toFile())) {
                    json = GSON.fromJson(reader, JsonObject.class);
                }
            }
            applyJson(json);
            writeJson(file.toFile());
        } catch (Exception ex) {
            // The original swallowed every failure here; a broken dynamic config must not stop the game.
        }
        return file;
    }

    /** Applies a parsed dynamic-config document (or nothing) to every registered machine. */
    public static void applyJson(JsonObject json) {
        registerDefaults();
        for (Entry entry : ENTRIES) {
            try {
                JsonElement element = json == null ? null : json.get(entry.name());
                JsonObject obj = element != null && element.isJsonObject() ? element.getAsJsonObject() : new JsonObject();
                entry.reader().read(obj);
            } catch (Exception ex) {
                // Per-machine isolation, as in the original.
            }
        }
    }

    /** Writes the full dynamic-config document (info comment plus every machine) to a writer. */
    public static void writeJson(JsonWriter writer) throws IOException {
        registerDefaults();
        writer.beginObject();
        writer.name("info").beginArray();
        for (String line : COMMENT) writer.value(line);
        writer.endArray();
        for (Entry entry : ENTRIES) {
            try {
                writer.name(entry.name()).beginObject();
                entry.writer().write(writer);
                writer.endObject();
            } catch (Exception ex) {
                // Per-machine isolation, as in the original.
            }
        }
        writer.endObject();
    }

    /** Writes the full dynamic-config document to a file, creating it if needed. */
    public static void writeJson(File file) throws IOException {
        try (JsonWriter writer = new JsonWriter(new FileWriter(file))) {
            writer.setIndent("  ");
            writeJson(writer);
        }
    }

    /** The original {@code getComment()} lines, verbatim. */
    public static final String[] COMMENT = {
            "Unlike other JSON configs, this one does not use a variable amount of options (like recipes), rather all config options are fixed.",
            "This means that there is no distinction between template and used config, you can simply edit this file and it will use the new values.",
            "If you wish to reset one or multiple values to default, simply delete them, the file is re-created every time the game starts (but changed values persist!)",
            "How this works in detail:",
            "- Machines have default values on init",
            "- The config system will try to read the config file. It will replace the default values where applicable, and keep them when an option is missing.",
            "- The config system will then use the full set of values - configured or default if missing - and re-create the config file to include any missing entries.",
            "This final step also means that any custom non-config values added to the JSON, while not causing errors, will be deleted when the config is re-created.",
            "It also means that should an update add more values to an existing machines, those will be retroactively added to the config using the default value."
    };
}
