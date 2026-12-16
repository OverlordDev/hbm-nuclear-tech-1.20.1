package com.hbm.port.armor;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonWriter;
import com.hbm.port.HbmPort;
import com.hbm.port.entity.mob.EntityCreeperNuclear;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.powered.PoweredArmorItem;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.util.DamageResistanceHandler}: per-item, per-set and per-entity-class
 * threshold (DT, flat damage removed first) and percentage resistance (DR), plus armor piercing.
 *
 * <p>The original applied its numbers in a {@code LivingHurtEvent} handler fed by the static
 * {@link #currentPDT}/{@link #currentPDR} pair that {@code EntityDamageUtil.attackEntityFromNT}
 * set before calling {@code hurt}. That pair is kept here ({@link #attackFromNT} is the port of
 * the relevent part of that util), so {@code EntityProcessorCrossSmooth} piercing works exactly
 * like the original. Entities implementing {@link IResistanceProvider} (the glyphids) apply their
 * own provider DT/DR in their {@code hurt} path, as the port already did, so the event handler
 * skips them instead of applying the provider contribution twice.
 *
 * <p>1.20.1 mappings, documented where the original flags have no tag equivalent:
 * {@code isDamageAbsolute} becomes the {@code bypasses_invulnerabilities} tag plus the HBM
 * absolute damage-type ids; {@code isUnblockable} (suppresses the generic "other" resistance)
 * becomes the {@code bypasses_armor} tag; the exact key {@code onFire} matches the 1.20.1
 * {@code inFire} message id. The defaults table is the original {@code initDefaults}, resolved by
 * registry id so sets whose pieces the port does not have yet are skipped instead of failing.
 * The original JSON layer is ported in {@link #init(Path)}: with no {@code hbmArmor.json} the
 * defaults apply and a {@code _hbmArmor.json} template is written; when the file exists it
 * fully replaces the tables (not the {@code MachineDynConfig} rewrite protocol).
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DamageResistanceHandler {
    /** Currently cached DT reduction (armor piercing), as in the original statics. */
    public static float currentPDT = 0F;
    /** Currently cached armor piercing percent, as in the original statics. */
    public static float currentPDR = 0F;

    public static final String CATEGORY_EXPLOSION = "EXPL";
    public static final String CATEGORY_FIRE = "FIRE";
    public static final String CATEGORY_PHYSICAL = "PHYS";
    public static final String CATEGORY_ENERGY = "EN";

    /**
     * HBM damage types that were {@code setDamageIsAbsolute()} in the original. {@code microwave}
     * is deliberately absent: {@code ModDamageSource.microwave} was absolute, but the Sedna
     * {@code BulletConfig} source the VNT damage classes use was not, and the port has one
     * {@code hbm:microwave} type for both names.
     */
    private static final Set<String> ABSOLUTE_TYPES = Set.of("asbestos", "blacklung",
            "monoxide", "cloud", "digamma", "pc", "taint", "blender", "broadcast",
            "enervation", "lead", "lunar", "mku", "vacuum", "overdose", "exhaust", "tauBlast",
            "blackhole", "meteorite", "boxcar", "boat", "building", "ams", "amsCore", "bang");

    public static final Map<Item, ResistanceStats> itemStats = new HashMap<>();
    public static final Map<Quartet, ResistanceStats> setStats = new LinkedHashMap<>();
    public static final Map<Class<? extends Entity>, ResistanceStats> entityStats = new HashMap<>();
    public static final Map<Item, List<Quartet>> itemInfoSet = new HashMap<>();

    private static boolean initialized;

    private DamageResistanceHandler() { }

    public enum DamageClass {
        PHYSICAL, FIRE, EXPLOSIVE, ELECTRIC, PLASMA, LASER, MICROWAVE, SUBATOMIC, OTHER;

        public boolean isApplicable(String name) {
            return name.equalsIgnoreCase(this.name());
        }
    }

    /** The worn-set key: helmet, chestplate, leggings, boots (original {@code Tuple.Quartet}). */
    public record Quartet(Item helmet, Item plate, Item legs, Item boots) { }

    public static class Resistance {
        public float threshold;
        public float resistance;

        public Resistance(float threshold, float resistance) {
            this.threshold = threshold;
            this.resistance = resistance;
        }
    }

    public static class ResistanceStats {
        public final Map<String, Resistance> exactResistances = new HashMap<>();
        public final Map<String, Resistance> categoryResistances = new HashMap<>();
        public Resistance otherResistance;

        public Resistance getResistance(DamageSource source) {
            Resistance exact = exactResistances.get(exactKey(source));
            if (exact != null) return exact;
            Resistance category = categoryResistances.get(typeToCategory(source));
            if (category != null) return category;
            return isUnblockable(source) ? null : otherResistance;
        }

        public ResistanceStats addExact(String type, float threshold, float resistance) {
            exactResistances.put(type.toLowerCase(Locale.US), new Resistance(threshold, resistance));
            return this;
        }

        public ResistanceStats addCategory(String type, float threshold, float resistance) {
            categoryResistances.put(type, new Resistance(threshold, resistance));
            return this;
        }

        public ResistanceStats setOther(float threshold, float resistance) {
            otherResistance = new Resistance(threshold, resistance);
            return this;
        }

        /** Original {@code ResistanceStats.serialize}: exact/category arrays plus other pair. */
        public void serialize(JsonWriter writer) throws IOException {
            if (!exactResistances.isEmpty()) {
                writer.name("exact").beginArray();
                for (Map.Entry<String, Resistance> entry : exactResistances.entrySet()) {
                    writer.beginArray().setIndent("");
                    writer.value(entry.getKey()).value(entry.getValue().threshold)
                            .value(entry.getValue().resistance).endArray().setIndent("  ");
                }
                writer.endArray();
            }
            if (!categoryResistances.isEmpty()) {
                writer.name("category").beginArray();
                for (Map.Entry<String, Resistance> entry : categoryResistances.entrySet()) {
                    writer.beginArray().setIndent("");
                    writer.value(entry.getKey()).value(entry.getValue().threshold)
                            .value(entry.getValue().resistance).endArray().setIndent("  ");
                }
                writer.endArray();
            }
            if (otherResistance != null) {
                writer.name("other").beginArray().setIndent("");
                writer.value(otherResistance.threshold).value(otherResistance.resistance)
                        .endArray().setIndent("  ");
            }
        }

        /** Original {@code ResistanceStats.deserialize}; absent sections stay empty. */
        public static ResistanceStats deserialize(JsonObject json) {
            ResistanceStats stats = new ResistanceStats();
            if (json.has("exact")) {
                for (JsonElement element : json.get("exact").getAsJsonArray()) {
                    JsonArray array = element.getAsJsonArray();
                    stats.exactResistances.put(array.get(0).getAsString(),
                            new Resistance(array.get(1).getAsFloat(), array.get(2).getAsFloat()));
                }
            }
            if (json.has("category")) {
                for (JsonElement element : json.get("category").getAsJsonArray()) {
                    JsonArray array = element.getAsJsonArray();
                    stats.categoryResistances.put(array.get(0).getAsString(),
                            new Resistance(array.get(1).getAsFloat(), array.get(2).getAsFloat()));
                }
            }
            if (json.has("other")) {
                JsonArray other = json.get("other").getAsJsonArray();
                stats.otherResistance = new Resistance(other.get(0).getAsFloat(), other.get(1).getAsFloat());
            }
            return stats;
        }
    }

    public static void setup(float dt, float dr) {
        currentPDT = dt;
        currentPDR = dr;
    }

    public static void reset() {
        currentPDT = 0;
        currentPDR = 0;
    }

    /**
     * {@code EntityDamageUtil.attackEntityFromNT} in the form this port uses: set the piercing
     * statics, clear the i-frame window on a refused hit (the original passed ignoreIFrame=true),
     * hurt, then reset. The DT/DR itself is applied by the {@code LivingHurtEvent} handler.
     */
    public static boolean attackFromNT(LivingEntity living, DamageSource source, float amount,
            float pierceDT, float pierceDR) {
        setup(pierceDT, pierceDR);
        try {
            if (living.hurt(source, amount)) return true;
            if (living.invulnerableTime > living.invulnerableDuration / 2) {
                living.invulnerableTime = 0;
                return living.hurt(source, amount);
            }
            return false;
        } finally {
            reset();
        }
    }

    static String exactKey(DamageSource source) {
        String msg = source.getMsgId().toLowerCase(Locale.US);
        return msg.equals("infire") ? "onfire" : msg;
    }

    public static boolean isAbsolute(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || ABSOLUTE_TYPES.contains(source.getMsgId());
    }

    public static boolean isUnblockable(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_ARMOR);
    }

    public static String typeToCategory(DamageSource source) {
        if (source.is(DamageTypeTags.IS_EXPLOSION)) return CATEGORY_EXPLOSION;
        if (source.is(DamageTypeTags.IS_FIRE)) return CATEGORY_FIRE;
        if (source.getDirectEntity() instanceof Projectile) return CATEGORY_PHYSICAL;
        String msg = source.getMsgId();
        if (DamageClass.LASER.isApplicable(msg) || DamageClass.PLASMA.isApplicable(msg)
                || DamageClass.MICROWAVE.isApplicable(msg) || msg.startsWith("subAtomic")
                || DamageClass.SUBATOMIC.isApplicable(msg) || DamageClass.ELECTRIC.isApplicable(msg)
                || msg.equals("electricity")) return CATEGORY_ENERGY;
        if (msg.equals("cactus") || msg.equals("spikes")) return CATEGORY_PHYSICAL;
        if (source.getEntity() != null) return CATEGORY_PHYSICAL;
        return msg;
    }

    @SubscribeEvent
    public static void onEntityDamaged(LivingHurtEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof IResistanceProvider) return;
        DamageSource source = event.getSource();
        float amount = event.getAmount();

        if (DamageClass.ELECTRIC.isApplicable(source.getMsgId())) {
            ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
            if (chest.getItem() instanceof PoweredArmorItem) amount *= 5;
        }

        if (isAbsolute(source)) {
            event.setAmount(amount);
            return;
        }

        float[] vals = getDTDR(entity, source, amount, currentPDT, currentPDR);
        float dt = vals[0] - currentPDT;
        float dr = vals[1] - currentPDR;
        if ((dt > 0 && dt >= amount) || dr >= 1F) {
            event.setAmount(0F);
            return;
        }
        event.setAmount(Math.max(0F, calculateDamage(entity, source, amount, currentPDT, currentPDR)));
    }

    public static float calculateDamage(LivingEntity entity, DamageSource damage, float amount,
            float pierceDT, float pierce) {
        if (isAbsolute(damage)) return amount;
        float[] vals = getDTDR(entity, damage, amount, pierceDT, pierce);
        float dt = Math.max(0F, vals[0] - pierceDT);
        if (dt >= amount) return 0F;
        amount -= dt;
        float dr = vals[1] * Mth.clamp(1F - pierce, 0F, 2F);
        return amount * (1F - dr);
    }

    public static float[] getDTDR(LivingEntity entity, DamageSource damage, float amount,
            float pierceDT, float pierce) {
        ensureInitialized();
        float dt = 0F;
        float dr = 0F;

        if (entity instanceof IResistanceProvider provider) {
            float[] res = provider.getCurrentDTDR(damage, amount, pierceDT, pierce);
            dt += res[0];
            dr += res[1];
        }

        ItemStack held = entity.getMainHandItem();
        if (!held.isEmpty() && held.getItem() instanceof IProtectiveItem protective) {
            float[] res = protective.getCurrentDTDR(held, entity, damage, amount, pierceDT, pierce);
            dt += res[0];
            dr += res[1];
        }

        Quartet wornSet = new Quartet(
                itemOrNull(entity, EquipmentSlot.HEAD),
                itemOrNull(entity, EquipmentSlot.CHEST),
                itemOrNull(entity, EquipmentSlot.LEGS),
                itemOrNull(entity, EquipmentSlot.FEET));
        ResistanceStats setResistance = setStats.get(wornSet);
        if (setResistance != null) {
            Resistance res = setResistance.getResistance(damage);
            if (res != null) {
                dt += res.threshold;
                dr += res.resistance;
            }
        }

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.ARMOR) continue;
            ItemStack armor = entity.getItemBySlot(slot);
            if (armor.isEmpty()) continue;
            if (slot == EquipmentSlot.CHEST && armor.getItem() instanceof HbmArmorItem piece
                    && piece.getAbilities().reinforcedChest()
                    && CATEGORY_PHYSICAL.equals(typeToCategory(damage)) && hasEstradiol(entity)) {
                dt += 5F;
                dr += 0.05F;
            }
            ResistanceStats stats = itemStats.get(armor.getItem());
            if (stats == null) continue;
            Resistance res = stats.getResistance(damage);
            if (res == null) continue;
            dt += res.threshold;
            dr += res.resistance;
        }

        ResistanceStats innate = entityStats.get(entity.getClass());
        if (innate != null) {
            Resistance res = innate.getResistance(damage);
            if (res != null) {
                dt += res.threshold;
                dr += res.resistance;
            }
        }

        return new float[] {dt, dr};
    }

    private static Item itemOrNull(LivingEntity entity, EquipmentSlot slot) {
        ItemStack stack = entity.getItemBySlot(slot);
        return stack.isEmpty() ? null : stack.getItem();
    }

    private static boolean hasEstradiol(LivingEntity entity) {
        MobEffect estradiol = BuiltInRegistries.MOB_EFFECT.get(new ResourceLocation("hbm", "estradiol"));
        return estradiol != null && entity.hasEffect(estradiol);
    }

    /** Tooltip lines of the original {@code addInfo}: set resistances first, then item ones. */
    public static void addInfo(ItemStack stack, List<Component> lines) {
        if (stack == null || stack.isEmpty() || stack.getItem() == Items.AIR) return;
        ensureInitialized();
        List<Quartet> sets = itemInfoSet.get(stack.getItem());
        if (sets != null) {
            for (Quartet set : sets) {
                ResistanceStats stats = setStats.get(set);
                if (stats == null) continue;
                List<Component> toAdd = resistanceLines(stats, true);
                if (!toAdd.isEmpty()) {
                    lines.add(Component.translatable("damage.inset").withStyle(ChatFormatting.DARK_PURPLE));
                    if (set.helmet() != null) lines.add(pieceLine(set.helmet()));
                    if (set.plate() != null) lines.add(pieceLine(set.plate()));
                    if (set.legs() != null) lines.add(pieceLine(set.legs()));
                    if (set.boots() != null) lines.add(pieceLine(set.boots()));
                    lines.addAll(toAdd);
                }
                break;
            }
        }
        ResistanceStats item = itemStats.get(stack.getItem());
        if (item != null) {
            List<Component> toAdd = resistanceLines(item, false);
            if (!toAdd.isEmpty()) {
                lines.add(Component.translatable("damage.item").withStyle(ChatFormatting.DARK_PURPLE));
                lines.addAll(toAdd);
            }
        }
    }

    private static Component pieceLine(Item item) {
        return Component.literal("  " + new ItemStack(item).getHoverName().getString())
                .withStyle(ChatFormatting.DARK_PURPLE);
    }

    private static List<Component> resistanceLines(ResistanceStats stats, boolean setKind) {
        List<Component> lines = new ArrayList<>();
        for (Map.Entry<String, Resistance> entry : stats.categoryResistances.entrySet()) {
            lines.add(statLine("damage.category." + entry.getKey(), entry.getValue()));
        }
        for (Map.Entry<String, Resistance> entry : stats.exactResistances.entrySet()) {
            lines.add(statLine("damage.exact." + entry.getKey(), entry.getValue()));
        }
        if (stats.otherResistance != null) lines.add(statLine("damage.other", stats.otherResistance));
        return lines;
    }

    private static Component statLine(String key, Resistance res) {
        return Component.translatable(key)
                .append(": " + res.threshold + "/" + (int) (res.resistance * 100) + "%")
                .withStyle(ChatFormatting.DARK_PURPLE);
    }

    public static void registerSet(Item helmet, Item plate, Item legs, Item boots, ResistanceStats stats) {
        Quartet set = new Quartet(helmet, plate, legs, boots);
        setStats.put(set, stats);
        addToInfo(helmet, set);
        addToInfo(plate, set);
        addToInfo(legs, set);
        addToInfo(boots, set);
    }

    private static void addToInfo(Item item, Quartet set) {
        if (item == null) return;
        itemInfoSet.computeIfAbsent(item, key -> new ArrayList<>()).add(set);
    }

    public static final Gson GSON = new Gson();

    /** 1.7.10 class names that have a different port class, for config files written by either. */
    private static final Map<String, Class<? extends Entity>> LEGACY_ENTITY_CLASSES = Map.of(
            "net.minecraft.entity.monster.EntityCreeper", Creeper.class,
            "com.hbm.entity.mob.EntityCreeperNuclear", EntityCreeperNuclear.class);

    /** Original startup call: {@code <config>/hbmConfig/hbmArmor.json} under FMLPaths. */
    public static void init() {
        init(FMLPaths.CONFIGDIR.get().resolve("hbmConfig"));
    }

    /**
     * Original {@code init()} against an explicit folder: clears the tables, then either reads
     * {@code hbmArmor.json} (full replacement) or registers the defaults and writes the
     * {@code _hbmArmor.json} template. A file that cannot be read falls back to the defaults
     * (the original only fell back on {@code FileNotFoundException}; the port also swallows
     * malformed JSON so a broken config cannot crash startup).
     */
    public static synchronized void init(Path folder) {
        clearSystem();
        File config = folder.resolve("hbmArmor.json").toFile();
        File template = folder.resolve("_hbmArmor.json").toFile();
        if (!config.exists()) {
            initDefaults();
            writeDefault(template);
        } else {
            readConfig(config);
        }
        initialized = true;
    }

    /** Reloads the tables from the given folder (the same {@code init} protocol). */
    public static void reload(Path folder) {
        init(folder);
    }

    private static void clearSystem() {
        itemStats.clear();
        setStats.clear();
        entityStats.clear();
        itemInfoSet.clear();
    }

    private static void writeDefault(File file) {
        try {
            if (file.getParentFile() != null) Files.createDirectories(file.getParentFile().toPath());
            JsonWriter writer = new JsonWriter(new FileWriter(file));
            writer.setIndent("  ");
            writer.beginObject();
            writer.name("comment").value("Template file, remove the underscore ('_') from the name to enable the config.");
            serialize(writer);
            writer.endObject();
            writer.close();
        } catch (IOException ignored) {
            // The original printed the stack trace; a template that cannot be written is not fatal.
        }
    }

    private static void readConfig(File file) {
        try (FileReader reader = new FileReader(file)) {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);
            if (json == null) throw new IOException("empty armor config");
            deserialize(json);
        } catch (Exception ex) {
            clearSystem();
            initDefaults();
        }
    }

    /** Original {@code serialize}: itemStats, setStats and entityStats arrays. */
    public static void serialize(JsonWriter writer) throws IOException {
        writer.name("itemStats").beginArray();
        for (Map.Entry<Item, ResistanceStats> entry : itemStats.entrySet()) {
            writer.beginArray().setIndent("");
            writer.value(itemName(entry.getKey())).setIndent("  ");
            writer.beginObject();
            entry.getValue().serialize(writer);
            writer.setIndent("");
            writer.endObject().endArray().setIndent("  ");
        }
        writer.endArray();

        writer.name("setStats").beginArray();
        for (Map.Entry<Quartet, ResistanceStats> entry : setStats.entrySet()) {
            writer.beginArray().setIndent("");
            writer.value(itemName(entry.getKey().helmet())).value(itemName(entry.getKey().plate()))
                    .value(itemName(entry.getKey().legs())).value(itemName(entry.getKey().boots())).setIndent("  ");
            writer.beginObject();
            entry.getValue().serialize(writer);
            writer.setIndent("");
            writer.endObject().endArray().setIndent("  ");
        }
        writer.endArray();

        writer.name("entityStats").beginArray();
        for (Map.Entry<Class<? extends Entity>, ResistanceStats> entry : entityStats.entrySet()) {
            writer.beginArray().setIndent("");
            writer.value(entry.getKey().getName()).setIndent("  ");
            writer.beginObject();
            entry.getValue().serialize(writer);
            writer.setIndent("");
            writer.endObject().endArray().setIndent("  ");
        }
        writer.endArray();
    }

    /**
     * Original {@code deserialize}. Unlike the original, missing arrays are treated as empty
     * and unknown item ids are skipped (set pieces become {@code null}, as for a JSON null), so
     * a config written against a smaller registry still loads.
     */
    public static void deserialize(JsonObject json) {
        if (json.has("itemStats")) {
            for (JsonElement element : json.get("itemStats").getAsJsonArray()) {
                JsonArray statArray = element.getAsJsonArray();
                Item item = lookupItem(statArray.get(0));
                if (item == null) continue;
                itemStats.put(item, ResistanceStats.deserialize(statArray.get(1).getAsJsonObject()));
            }
        }
        if (json.has("setStats")) {
            for (JsonElement element : json.get("setStats").getAsJsonArray()) {
                JsonArray statArray = element.getAsJsonArray();
                registerSet(lookupItem(statArray.get(0)), lookupItem(statArray.get(1)),
                        lookupItem(statArray.get(2)), lookupItem(statArray.get(3)),
                        ResistanceStats.deserialize(statArray.get(4).getAsJsonObject()));
            }
        }
        if (json.has("entityStats")) {
            for (JsonElement element : json.get("entityStats").getAsJsonArray()) {
                JsonArray statArray = element.getAsJsonArray();
                Class<? extends Entity> clazz = lookupEntityClass(statArray.get(0).getAsString());
                if (clazz == null) continue;
                entityStats.put(clazz, ResistanceStats.deserialize(statArray.get(1).getAsJsonObject()));
            }
        }
    }

    private static String itemName(Item item) {
        return item == null ? null : BuiltInRegistries.ITEM.getKey(item).toString();
    }

    private static Item lookupItem(JsonElement element) {
        if (element == null || element.isJsonNull()) return null;
        ResourceLocation id = ResourceLocation.tryParse(element.getAsString());
        if (id == null) return null;
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item == null || item == Items.AIR ? null : item;
    }

    private static Class<? extends Entity> lookupEntityClass(String name) {
        Class<? extends Entity> legacy = LEGACY_ENTITY_CLASSES.get(name);
        if (legacy != null) return legacy;
        try {
            Class<?> clazz = Class.forName(name);
            return Entity.class.isAssignableFrom(clazz) ? clazz.asSubclass(Entity.class) : null;
        } catch (ClassNotFoundException ex) {
            return null;
        }
    }

    private static synchronized void ensureInitialized() {
        if (initialized) return;
        if (item("asbestos_helmet") == null) return;
        init();
        initialized = true;
    }

    /** Rebuilds the original default table; sets with pieces the port lacks are skipped. */
    public static synchronized void initDefaults() {
        itemStats.clear();
        setStats.clear();
        entityStats.clear();
        itemInfoSet.clear();

        entityStats.put(Creeper.class, new ResistanceStats().addCategory(CATEGORY_EXPLOSION, 2F, 0.25F));
        entityStats.put(EntityCreeperNuclear.class, new ResistanceStats().addCategory(CATEGORY_EXPLOSION, 5F, 0.35F));

        putItem("jackt", new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 1F, 0.20F));
        putItem("jackt2", new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 2F, 0.25F));

        registerPatternedSet("steel", new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 2F, 0.1F));
        registerPatternedSet("titanium", new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 3F, 0.1F));
        registerPatternedSet("alloy", new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 2F, 0.1F));
        registerPatternedSet("cobalt", new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 2F, 0.1F));
        registerPatternedSet("starmetal", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 3F, 0.25F).setOther(1F, 0.1F));
        Item zirconiumLegs = item("zirconium_legs");
        if (zirconiumLegs != null) {
            registerSet(zirconiumLegs, zirconiumLegs, zirconiumLegs, zirconiumLegs,
                    new ResistanceStats().setOther(0F, 1F));
        }
        registerPatternedSet("dnt", new ResistanceStats());
        registerPatternedSet("cmb", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 5F, 0.5F).setOther(5F, 0.25F));
        registerPatternedSet("schrabidium", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 10F, 0.65F).setOther(5F, 0.5F));
        registerPatternedSet("robes", new ResistanceStats());
        registerPatternedSet("security", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 5F, 0.5F)
                .addCategory(CATEGORY_EXPLOSION, 2F, 0.25F));
        registerPatternedSet("steamsuit", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 2F, 0.15F)
                .addCategory(CATEGORY_FIRE, 0.5F, 0.25F)
                .addExact("fall", 5F, 0.25F)
                .setOther(0F, 0.1F));
        registerPatternedSet("dieselsuit", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 1F, 0.15F)
                .addCategory(CATEGORY_FIRE, 0.5F, 0.5F)
                .addCategory(CATEGORY_EXPLOSION, 2F, 0.15F)
                .setOther(0F, 0.1F));
        registerPatternedSet("t51", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 2F, 0.15F)
                .addCategory(CATEGORY_FIRE, 0.5F, 0.35F)
                .addCategory(CATEGORY_EXPLOSION, 5F, 0.25F)
                .addExact("fall", 0F, 1F)
                .setOther(0F, 0.1F));
        ResistanceStats ajrLike = new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 4F, 0.15F)
                .addCategory(CATEGORY_FIRE, 0.5F, 0.35F)
                .addCategory(CATEGORY_EXPLOSION, 7.5F, 0.25F)
                .addExact("fall", 0F, 1F)
                .setOther(0F, 0.15F);
        registerPatternedSet("ajr", ajrLike);
        registerPatternedSet("ajro", ajrLike);
        registerPatternedSet("rpa", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 50F, 0.75F)
                .addCategory(CATEGORY_FIRE, 25F, 0.9F)
                .addCategory(CATEGORY_EXPLOSION, 15F, 0.25F)
                .addCategory(CATEGORY_ENERGY, 30F, 0.8F)
                .addExact("fall", 0F, 1F)
                .setOther(15F, 0.45F));
        registerPatternedSet("ncrpa", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 25F, 0.65F)
                .addCategory(CATEGORY_FIRE, 10F, 0.9F)
                .addCategory(CATEGORY_EXPLOSION, 15F, 0.25F)
                .addCategory(CATEGORY_ENERGY, 10F, 0.5F)
                .addExact("fall", 0F, 1F)
                .setOther(15F, 0.25F));
        ResistanceStats bj = new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 5F, 0.5F)
                .addCategory(CATEGORY_FIRE, 2.5F, 0.5F)
                .addCategory(CATEGORY_EXPLOSION, 10F, 0.25F)
                .addExact("fall", 0F, 1F)
                .setOther(2F, 0.15F);
        registerPatternedSet("bj", bj);
        if (item("bj_helmet") != null && item("bj_plate_jetpack") != null
                && item("bj_legs") != null && item("bj_boots") != null) {
            registerSet(item("bj_helmet"), item("bj_plate_jetpack"), item("bj_legs"), item("bj_boots"), bj);
        }
        registerPatternedSet("envsuit", new ResistanceStats()
                .addCategory(CATEGORY_FIRE, 2F, 0.75F)
                .addExact("drown", 0F, 1F)
                .addExact("fall", 5F, 0.75F)
                .setOther(0F, 0.1F));
        registerPatternedSet("hev", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 2F, 0.25F)
                .addCategory(CATEGORY_FIRE, 0.5F, 0.5F)
                .addCategory(CATEGORY_EXPLOSION, 5F, 0.25F)
                .addExact("onFire", 0F, 1F)
                .addExact("fall", 10F, 0F)
                .setOther(2F, 0.25F));
        registerPatternedSet("bismuth", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 2F, 0.15F)
                .addCategory(CATEGORY_FIRE, 5F, 0.5F)
                .addCategory(CATEGORY_EXPLOSION, 5F, 0.25F)
                .addExact("fall", 0F, 1F)
                .setOther(2F, 0.25F));
        registerPatternedSet("fau", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 100F, 0.99F)
                .addCategory(CATEGORY_EXPLOSION, 50F, 0.95F)
                .addCategory(CATEGORY_FIRE, 100F, 1F)
                .addExact("laser", 25F, 0.95F)
                .addExact("fall", 0F, 1F)
                .setOther(100F, 0.99F));
        registerPatternedSet("dns", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 1000F, 1F)
                .addCategory(CATEGORY_EXPLOSION, 100F, 0.99F)
                .addCategory(CATEGORY_FIRE, 0F, 1F)
                .setOther(1000F, 1F));
        registerPatternedSet("taurun", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 2F, 0.15F)
                .addCategory(CATEGORY_FIRE, 0F, 0.25F)
                .addCategory(CATEGORY_EXPLOSION, 0F, 0.25F)
                .addExact("fall", 4F, 0.5F)
                .setOther(2F, 0.1F));
        registerPatternedSet("trenchmaster", new ResistanceStats()
                .addCategory(CATEGORY_PHYSICAL, 5F, 0.5F)
                .addCategory(CATEGORY_FIRE, 5F, 0.5F)
                .addCategory(CATEGORY_EXPLOSION, 5F, 0.25F)
                .addExact("laser", 15F, 0.9F)
                .addExact("fall", 10F, 0.5F)
                .setOther(5F, 0.25F));
        registerPatternedSet("euphemium", new ResistanceStats().setOther(1_000_000F, 1F));
        registerPatternedSet("hazmat", new ResistanceStats());
        registerSuffixedSet("hazmat", "red", new ResistanceStats());
        registerSuffixedSet("hazmat", "grey", new ResistanceStats());
        registerPatternedSet("liquidator", new ResistanceStats());
        registerPatternedSet("hazmat_paa", new ResistanceStats());
        registerPatternedSet("asbestos", new ResistanceStats()
                .addCategory(CATEGORY_FIRE, 10F, 0.9F));
    }

    private static void putItem(String id, ResistanceStats stats) {
        Item item = item(id);
        if (item != null) itemStats.put(item, stats);
    }

    private static Item item(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
        return item == null || item == Items.AIR ? null : item;
    }

    private static void registerPatternedSet(String prefix, ResistanceStats stats) {
        Item helmet = item(prefix + "_helmet");
        Item plate = item(prefix + "_plate");
        Item legs = item(prefix + "_legs");
        Item boots = item(prefix + "_boots");
        if (plate == null && prefix.equals("hazmat_paa")) plate = item("hazmat_paa_plate");
        if (helmet == null || plate == null || legs == null || boots == null) return;
        registerSet(helmet, plate, legs, boots, stats);
    }

    private static void registerSuffixedSet(String prefix, String suffix, ResistanceStats stats) {
        Item helmet = item(prefix + "_helmet_" + suffix);
        Item plate = item(prefix + "_plate_" + suffix);
        Item legs = item(prefix + "_legs_" + suffix);
        Item boots = item(prefix + "_boots_" + suffix);
        if (helmet == null || plate == null || legs == null || boots == null) return;
        registerSet(helmet, plate, legs, boots, stats);
    }
}
