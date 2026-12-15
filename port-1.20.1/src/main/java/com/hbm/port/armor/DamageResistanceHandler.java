package com.hbm.port.armor;

import com.hbm.port.HbmPort;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.powered.PoweredArmorItem;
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
 * The JSON config file layer ({@code hbmArmor.json}) is not ported; defaults always apply.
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

    /** HBM damage types that were {@code setDamageIsAbsolute()} in the original. */
    private static final Set<String> ABSOLUTE_TYPES = Set.of("microwave", "asbestos", "blacklung",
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

    private static synchronized void ensureInitialized() {
        if (initialized) return;
        if (item("asbestos_helmet") == null) return;
        initDefaults();
        initialized = true;
    }

    /** Rebuilds the original default table; sets with pieces the port lacks are skipped. */
    public static synchronized void initDefaults() {
        itemStats.clear();
        setStats.clear();
        entityStats.clear();
        itemInfoSet.clear();

        entityStats.put(Creeper.class, new ResistanceStats().addCategory(CATEGORY_EXPLOSION, 2F, 0.25F));
        // The original also registered EntityCreeperNuclear (EXPL 5/0.35); that mob is not ported.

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
