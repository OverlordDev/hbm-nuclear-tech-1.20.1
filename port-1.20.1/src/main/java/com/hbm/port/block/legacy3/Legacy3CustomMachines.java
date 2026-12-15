package com.hbm.port.block.legacy3;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Port of {@code CustomMachineConfigJSON}: reads {@code config/hbmCustomMachines.json}, writes the
 * original default Paper Press machine when the file is missing, and maps the legacy component
 * block ids ({@code hbm:tile.cm_*}) and their metadata to the ported cm1 block variants.
 */
public final class Legacy3CustomMachines {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final Map<String, MachineConfiguration> customMachines = new LinkedHashMap<>();
    public static final List<MachineConfiguration> niceList = new ArrayList<>();
    private static boolean initialized;

    private static final Map<String, String[]> FAMILIES = new LinkedHashMap<>();
    static {
        FAMILIES.put("cm_block", new String[]{"", "_alloy", "_desh", "_tcalloy"});
        FAMILIES.put("cm_sheet", new String[]{"", "_alloy", "_desh", "_tcalloy"});
        FAMILIES.put("cm_engine", new String[]{"", "_desh", "_bismuth"});
        FAMILIES.put("cm_tank", new String[]{"", "_alloy", "_desh", "_tcalloy"});
        FAMILIES.put("cm_circuit", new String[]{"", "_copper", "_red_copper", "_gold", "_schrabidium"});
        FAMILIES.put("cm_port", new String[]{"", "_alloy", "_desh", "_tcalloy"});
    }

    private Legacy3CustomMachines() { }

    public static synchronized void initialize() {
        if (initialized) return;
        initialized = true;
        reload();
    }

    public static synchronized void reload() {
        customMachines.clear();
        niceList.clear();
        Path path = FMLPaths.CONFIGDIR.get().resolve("hbmCustomMachines.json");
        try {
            if (!Files.exists(path)) writeDefault(path);
            if (Files.exists(path)) {
                try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                    readConfig(GSON.fromJson(reader, JsonObject.class));
                }
            }
        } catch (Exception ex) {
            customMachines.clear();
            niceList.clear();
        }
        if (niceList.isEmpty()) loadDefaults();
    }

    public static MachineConfiguration get(String unlocalizedName) {
        initialize();
        return unlocalizedName == null ? null : customMachines.get(unlocalizedName);
    }

    public static List<MachineConfiguration> all() {
        initialize();
        return niceList;
    }

    /** Test/reload reset to the single default Paper Press configuration. */
    public static synchronized void loadDefaults() {
        customMachines.clear();
        niceList.clear();
        MachineConfiguration config = defaultPaperPress();
        customMachines.put(config.unlocalizedName, config);
        niceList.add(config);
    }

    private static MachineConfiguration defaultPaperPress() {
        MachineConfiguration c = new MachineConfiguration();
        c.recipeKey = "paperPress";
        c.unlocalizedName = "paperPress";
        c.localizedName = "Paper Press";
        c.localization.put("de_DE", "Papierpresse");
        c.fluidInCount = 1;
        c.fluidInCap = 1_000;
        c.itemInCount = 1;
        c.fluidOutCount = 0;
        c.fluidOutCap = 0;
        c.itemOutCount = 1;
        c.generatorMode = false;
        c.maxPollutionCap = 100;
        c.fluxMode = false;
        c.recipeSpeedMult = 1.0D;
        c.recipeConsumptionMult = 1.0D;
        c.maxPower = 10_000L;
        c.maxHeat = 0;
        c.components = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = 0; z <= 2; z++) {
                    if ((x == 0 && y == 0 && z == 1) || (x == 0 && z == 0)) continue;
                    c.components.add(component(y == 0 ? "hbm:cm_sheet" : "hbm:cm_block", x, y, z, 0));
                }
            }
        }
        c.components.add(component("hbm:cm_port", 0, -1, 0, 0));
        c.components.add(component("hbm:cm_port", 0, 1, 0, 0));
        return c;
    }

    private static ComponentDefinition component(String blockId, int x, int y, int z, int... metas) {
        ComponentDefinition def = new ComponentDefinition();
        def.x = x;
        def.y = y;
        def.z = z;
        for (int meta : metas) def.allowedMetas.add(meta);
        List<Block> blocks = resolveBlocks(blockId, def.allowedMetas);
        def.allowedBlocks.addAll(blocks);
        if (!blocks.isEmpty()) def.block = blocks.get(0);
        return def;
    }

    private static void writeDefault(Path path) {
        MachineConfiguration c = defaultPaperPress();
        JsonObject root = new JsonObject();
        JsonArray machines = new JsonArray();
        JsonObject m = new JsonObject();
        m.addProperty("recipeKey", c.recipeKey);
        m.addProperty("unlocalizedName", c.unlocalizedName);
        JsonObject loc = new JsonObject();
        loc.addProperty("de_DE", "Papierpresse");
        m.add("localization", loc);
        m.addProperty("localizedName", c.localizedName);
        m.addProperty("fluidInCount", c.fluidInCount);
        m.addProperty("fluidInCap", c.fluidInCap);
        m.addProperty("itemInCount", c.itemInCount);
        m.addProperty("fluidOutCount", c.fluidOutCount);
        m.addProperty("fluidOutCap", c.fluidOutCap);
        m.addProperty("itemOutCount", c.itemOutCount);
        m.addProperty("generatorMode", c.generatorMode);
        m.addProperty("maxPollutionCap", c.maxPollutionCap);
        m.addProperty("fluxMode", c.fluxMode);
        m.addProperty("recipeSpeedMult", c.recipeSpeedMult);
        m.addProperty("recipeConsumptionMult", c.recipeConsumptionMult);
        m.addProperty("maxPower", c.maxPower);
        m.addProperty("maxHeat", c.maxHeat);
        JsonArray comps = new JsonArray();
        for (ComponentDefinition comp : c.components) {
            JsonObject object = new JsonObject();
            object.addProperty("block", "hbm:" + BuiltInRegistries.BLOCK.getKey(comp.block).getPath());
            object.addProperty("x", comp.x);
            object.addProperty("y", comp.y);
            object.addProperty("z", comp.z);
            JsonArray metas = new JsonArray();
            for (int meta : comp.allowedMetas) metas.add(meta);
            object.add("metas", metas);
            comps.add(object);
        }
        m.add("components", comps);
        machines.add(m);
        root.add("machines", machines);
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
            }
        } catch (IOException ignored) { }
    }

    private static void readConfig(JsonObject json) {
        if (json == null || !json.has("machines")) return;
        JsonArray machines = json.getAsJsonArray("machines");
        for (JsonElement element : machines) {
            JsonObject machineObject = element.getAsJsonObject();
            try {
                MachineConfiguration configuration = new MachineConfiguration();
                configuration.recipeKey = machineObject.get("recipeKey").getAsString();
                configuration.unlocalizedName = machineObject.get("unlocalizedName").getAsString();
                configuration.localizedName = machineObject.get("localizedName").getAsString();
                if (machineObject.has("localization")) {
                    for (Map.Entry<String, JsonElement> entry : machineObject.getAsJsonObject("localization").entrySet()) {
                        configuration.localization.put(entry.getKey(), entry.getValue().getAsString());
                    }
                }
                configuration.fluidInCount = machineObject.get("fluidInCount").getAsInt();
                configuration.fluidInCap = machineObject.get("fluidInCap").getAsInt();
                configuration.itemInCount = machineObject.get("itemInCount").getAsInt();
                configuration.fluidOutCount = machineObject.get("fluidOutCount").getAsInt();
                configuration.fluidOutCap = machineObject.get("fluidOutCap").getAsInt();
                configuration.itemOutCount = machineObject.get("itemOutCount").getAsInt();
                configuration.generatorMode = machineObject.get("generatorMode").getAsBoolean();
                if (machineObject.has("maxPollutionCap")) configuration.maxPollutionCap = machineObject.get("maxPollutionCap").getAsInt();
                if (machineObject.has("fluxMode")) configuration.fluxMode = machineObject.get("fluxMode").getAsBoolean();
                configuration.recipeSpeedMult = machineObject.get("recipeSpeedMult").getAsDouble();
                configuration.recipeConsumptionMult = machineObject.get("recipeConsumptionMult").getAsDouble();
                configuration.maxPower = machineObject.get("maxPower").getAsLong();
                if (machineObject.has("maxHeat")) configuration.maxHeat = machineObject.get("maxHeat").getAsInt();
                configuration.components = new ArrayList<>();
                for (JsonElement compElement : machineObject.getAsJsonArray("components")) {
                    JsonObject compObject = compElement.getAsJsonObject();
                    ComponentDefinition comp = new ComponentDefinition();
                    comp.x = compObject.get("x").getAsInt();
                    comp.y = compObject.get("y").getAsInt();
                    comp.z = compObject.get("z").getAsInt();
                    for (JsonElement meta : compObject.getAsJsonArray("metas")) comp.allowedMetas.add(meta.getAsInt());
                    List<Block> blocks = resolveBlocks(compObject.get("block").getAsString(), comp.allowedMetas);
                    comp.allowedBlocks.addAll(blocks);
                    if (!blocks.isEmpty()) comp.block = blocks.get(0);
                    configuration.components.add(comp);
                }
                customMachines.put(configuration.unlocalizedName, configuration);
                niceList.add(configuration);
            } catch (Exception ignored) { }
        }
    }

    private static List<Block> resolveBlocks(String id, Set<Integer> metas) {
        LinkedHashSet<Block> result = new LinkedHashSet<>();
        String normalized = id;
        if (normalized.startsWith("hbm:tile.")) normalized = "hbm:" + normalized.substring("hbm:tile.".length());
        String path = normalized.contains(":") ? normalized.substring(normalized.indexOf(':') + 1) : normalized;
        String namespace = normalized.contains(":") ? normalized.substring(0, normalized.indexOf(':')) : "hbm";
        String[] family = FAMILIES.get(path);
        if (family != null) {
            for (int meta : metas) {
                if (meta < 0 || meta >= family.length) continue;
                Block block = BuiltInRegistries.BLOCK.get(new ResourceLocation(namespace, path + family[meta]));
                if (block != null && block != net.minecraft.world.level.block.Blocks.AIR) result.add(block);
            }
        } else {
            Block block = BuiltInRegistries.BLOCK.get(new ResourceLocation(normalized));
            if (block != null && block != net.minecraft.world.level.block.Blocks.AIR) result.add(block);
        }
        return new ArrayList<>(result);
    }

    public static class MachineConfiguration {
        public String recipeKey;
        public String unlocalizedName;
        public String localizedName;
        public final HashMap<String, String> localization = new HashMap<>();
        public int fluidInCount;
        public int fluidInCap;
        public int itemInCount;
        public int fluidOutCount;
        public int fluidOutCap;
        public int itemOutCount;
        public boolean generatorMode;
        public int maxPollutionCap;
        public boolean fluxMode;
        public double recipeSpeedMult = 1D;
        public double recipeConsumptionMult = 1D;
        public long maxPower;
        public int maxHeat;
        public List<ComponentDefinition> components = new ArrayList<>();
    }

    public static class ComponentDefinition {
        public Block block;
        public final List<Block> allowedBlocks = new ArrayList<>();
        public final Set<Integer> allowedMetas = new LinkedHashSet<>();
        public int x;
        public int y;
        public int z;
    }
}
