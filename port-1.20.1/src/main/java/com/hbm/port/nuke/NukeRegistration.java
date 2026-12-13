package com.hbm.port.nuke;

import com.hbm.port.HbmPort;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.missile.Missile4Type;
import com.hbm.port.missile.MissileItem;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the nuclear stage: the fallout layer, the two volcano cores, the tier 4 missile
 * items (including the {@code missile_mirv} alias required by the brief), the MK5 explosion, the
 * fallout rain and the reduced torex cloud entity.
 *
 * <p>The warhead items {@code warhead_nuclear}, {@code warhead_mirv} and {@code warhead_volcano}
 * already exist in {@link MissingItems2Registration}; registering them again would be a duplicate
 * registry name, so this class exposes them through {@link #warheadNuclear()} and friends and uses
 * them for the original rare debris drops. The {@code fallout} material item is likewise already
 * registered there, which is why the fallout block has no {@code BlockItem}: 1.20.1 has one shared
 * item namespace and the original 1.7.10 block and item could both be called {@code fallout} only
 * because blocks and items had separate registries.</p>
 *
 * <p>Called from {@code MissileRegistration.register(IEventBus)}, so {@code HbmPort} stays
 * untouched; the guard makes a second call harmless. Resource ids are the original
 * {@code ModItems}/{@code ModBlocks}/{@code EntityMappings} names; textures are the original
 * 16 x 16 PNGs copied from the 1.7.10 resources. Recipes: none, because every original assembly
 * recipe needs ingredients this port does not have (titanium/lead cast plates, U235/U238/Pu239
 * billets, deuterium, {@code det_nuke}); the items are creative only. Documented in
 * {@code merge/nuke/NOTES.md}.</p>
 */
public final class NukeRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.fallout}: sand-like sheet, hardness 0.1, resistance 0, gravel sound. */
    public static final RegistryObject<Block> FALLOUT = BLOCKS.register("fallout", FalloutBlock::new);
    /** {@code ModBlocks.volcano_core}: unbreakable, resistance 10,000. */
    public static final RegistryObject<Block> VOLCANO_CORE = BLOCKS.register("volcano_core", VolcanoCoreBlock::new);
    /** {@code ModBlocks.volcano_rad_core}: the radioactive variant the fallout rain converts cores into. */
    public static final RegistryObject<Block> VOLCANO_RAD_CORE = BLOCKS.register("volcano_rad_core", VolcanoCoreBlock::new);
    public static final RegistryObject<Item> VOLCANO_CORE_ITEM = ITEMS.register("volcano_core",
            () -> new BlockItem(VOLCANO_CORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> VOLCANO_RAD_CORE_ITEM = ITEMS.register("volcano_rad_core",
            () -> new BlockItem(VOLCANO_RAD_CORE.get(), new Item.Properties()));

    /** {@code ModItems.missile_nuclear}, {@code missile_nuclear_cluster}, {@code missile_volcano}, {@code missile_doomsday}. */
    public static final Map<Missile4Type, RegistryObject<Item>> MISSILE_ITEMS = new EnumMap<>(Missile4Type.class);
    /** The brief's {@code missile_mirv} alias of the original {@code missile_nuclear_cluster}. */
    public static final RegistryObject<Item> MISSILE_MIRV_ALIAS;
    private static final List<RegistryObject<Item>> CREATIVE_MISSILES = new ArrayList<>();

    static {
        for (Missile4Type type : Missile4Type.values()) {
            RegistryObject<Item> item = ITEMS.register(type.id(), () -> new MissileItem(type));
            MISSILE_ITEMS.put(type, item);
            CREATIVE_MISSILES.add(item);
        }
        MISSILE_MIRV_ALIAS = ITEMS.register(Missile4Type.MIRV_ALIAS, () -> new MissileItem(Missile4Type.MIRV));
        CREATIVE_MISSILES.add(MISSILE_MIRV_ALIAS);
    }

    /** {@code EntityMappings.entity_nuke_mk5}. */
    public static final RegistryObject<EntityType<NukeExplosion>> NUKE_EXPLOSION = ENTITY_TYPES.register("entity_nuke_mk5",
            () -> EntityType.Builder.<NukeExplosion>of(NukeExplosion::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(10).updateInterval(1)
                    .build("entity_nuke_mk5"));
    /** {@code EntityMappings.entity_fallout}. */
    public static final RegistryObject<EntityType<FalloutRain>> FALLOUT_RAIN = ENTITY_TYPES.register("entity_fallout",
            () -> EntityType.Builder.<FalloutRain>of(FalloutRain::new, MobCategory.MISC)
                    .sized(4.0F, 20.0F).clientTrackingRange(10).updateInterval(1)
                    .build("entity_fallout"));
    /** {@code EntityMappings.entity_effect_torex}. */
    public static final RegistryObject<EntityType<NukeTorex>> TOREX = ENTITY_TYPES.register("entity_effect_torex",
            () -> EntityType.Builder.<NukeTorex>of(NukeTorex::new, MobCategory.MISC)
                    .sized(1.0F, 50.0F).clientTrackingRange(10).updateInterval(1)
                    .build("entity_effect_torex"));

    private static boolean registered;

    private NukeRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITY_TYPES.register(modBus);
        modBus.addListener(NukeRegistration::addCreativeItems);
    }

    public static Item item(Missile4Type type) {
        return MISSILE_ITEMS.get(type).get();
    }

    /** {@code ModItems.warhead_nuclear}, already registered by the missing-items stage. */
    public static Item warheadNuclear() { return MissingItems2Registration.item("warhead_nuclear"); }
    /** {@code ModItems.warhead_mirv}. */
    public static Item warheadMirv() { return MissingItems2Registration.item("warhead_mirv"); }
    /** {@code ModItems.warhead_volcano}. */
    public static Item warheadVolcano() { return MissingItems2Registration.item("warhead_volcano"); }

    /** The four tier 4 items plus the MIRV alias, for the contract tests. */
    public static List<Item> creativeMissiles() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : CREATIVE_MISSILES) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) CREATIVE_MISSILES.forEach(event::accept);
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(VOLCANO_CORE_ITEM);
            event.accept(VOLCANO_RAD_CORE_ITEM);
        }
    }
}
