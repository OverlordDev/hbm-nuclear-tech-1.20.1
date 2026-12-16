package com.hbm.port.machine.turret;

import com.hbm.port.client.tesr.Render2BlockItem;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.turret.Turret2Ammo.Pod;
import com.hbm.port.machine.turret.Turret2Ammo.Shell;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the second turret slice: the two artillery turrets, the Tauon energy turret, the
 * Fritz flamethrower turret and the two sentries, plus their ammunition.
 *
 * <p>Original block ids and values, all {@code Material.iron} and all with hardness 5:
 * {@code turret_arty} (resistance 600, texture {@code block_steel}), {@code turret_himars}
 * (600, steel), {@code turret_tauon} (60, steel), {@code turret_fritz} (10, steel),
 * {@code turret_sentry} (5, steel) and {@code turret_sentry_damaged} (5, texture
 * {@code block_rust}). The four {@code TurretBaseNT}/{@code BlockDummyable} turrets keep the port's
 * single block simplification from turret stage 1; the two sentries were single blocks in the
 * original already.</p>
 *
 * <p>The twenty ammunition items are one registry entry per original damage value, named after the
 * original unlocalized names, because the original used {@code ItemStack} subtypes and the port
 * registers one item per variant (see {@link Turret2Ammo}).</p>
 *
 * <p>{@code HbmPort} is not modified: {@link TurretRegistration#register(IEventBus)} calls
 * {@link #register(IEventBus)} at the end of its own registration, the same layering the other
 * slices use.</p>
 */
public final class Turret2Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    private static final List<RegistryObject<Item>> CREATIVE_ITEMS = new ArrayList<>();

    /* ------------------------------------------------------------------ blocks */

    public static final RegistryObject<Block> TURRET_ARTY = turret("turret_arty", 600F,
            TurretArtyEntity::new, true, true, TurretBaseBlock.ARTILLERY_SHAPE);
    public static final RegistryObject<Block> TURRET_HIMARS = turret("turret_himars", 600F,
            TurretHimarsEntity::new, true, true, TurretBaseBlock.ARTILLERY_SHAPE);
    public static final RegistryObject<Block> TURRET_TAUON = turret("turret_tauon", 60F,
            TurretTauonEntity::new, true, true, TurretBaseBlock.LIGHT_SHAPE);
    public static final RegistryObject<Block> TURRET_FRITZ = turret("turret_fritz", 10F,
            TurretFritzEntity::new, true, true, TurretBaseBlock.LIGHT_SHAPE);
    /* The sentries were plain BlockContainers in the original: no dummyable footprint (null shape). */
    public static final RegistryObject<Block> TURRET_SENTRY = turret("turret_sentry", 5F,
            TurretSentryEntity::new, true, true, null);
    public static final RegistryObject<Block> TURRET_SENTRY_DAMAGED = turret("turret_sentry_damaged",
            5F, TurretSentryDamagedEntity::new, false, false, null);

    /* ------------------------------------------------------------------ block entities */

    public static final RegistryObject<BlockEntityType<TurretArtyEntity>> TURRET_ARTY_ENTITY =
            entity("turret_arty", TurretArtyEntity::new, TURRET_ARTY);
    public static final RegistryObject<BlockEntityType<TurretHimarsEntity>> TURRET_HIMARS_ENTITY =
            entity("turret_himars", TurretHimarsEntity::new, TURRET_HIMARS);
    public static final RegistryObject<BlockEntityType<TurretTauonEntity>> TURRET_TAUON_ENTITY =
            entity("turret_tauon", TurretTauonEntity::new, TURRET_TAUON);
    public static final RegistryObject<BlockEntityType<TurretFritzEntity>> TURRET_FRITZ_ENTITY =
            entity("turret_fritz", TurretFritzEntity::new, TURRET_FRITZ);
    public static final RegistryObject<BlockEntityType<TurretSentryEntity>> TURRET_SENTRY_ENTITY =
            entity("turret_sentry", TurretSentryEntity::new, TURRET_SENTRY);
    public static final RegistryObject<BlockEntityType<TurretSentryDamagedEntity>> TURRET_SENTRY_DAMAGED_ENTITY =
            entity("turret_sentry_damaged", TurretSentryDamagedEntity::new, TURRET_SENTRY_DAMAGED);

    /* ------------------------------------------------------------------ projectiles */

    public static final RegistryObject<EntityType<ArtilleryShellEntity>> ARTILLERY_SHELL =
            ENTITY_TYPES.register("entity_artillery_shell", ArtilleryShellEntity::createType);
    public static final RegistryObject<EntityType<ArtilleryRocketEntity>> ARTILLERY_ROCKET =
            ENTITY_TYPES.register("entity_artillery_rocket", ArtilleryRocketEntity::createType);
    /** Mustard branch of {@code EntityMist} used by the 16" mustard gas shell. */
    public static final RegistryObject<EntityType<MustardGasMistEntity>> MUSTARD_MIST =
            ENTITY_TYPES.register("entity_mustard_mist", MustardGasMistEntity::createType);

    /* ------------------------------------------------------------------ ammunition */

    public static final RegistryObject<Item> AMMO_ARTY = shell(Turret2Ammo.SHELLS[Turret2Ammo.SHELL_NORMAL]);
    public static final RegistryObject<Item> AMMO_ARTY_CLASSIC = shell(Turret2Ammo.SHELLS[Turret2Ammo.SHELL_CLASSIC]);
    public static final RegistryObject<Item> AMMO_ARTY_HE = shell(Turret2Ammo.SHELLS[Turret2Ammo.SHELL_EXPLOSIVE]);
    public static final RegistryObject<Item> AMMO_ARTY_MINI_NUKE = shell(Turret2Ammo.SHELLS[Turret2Ammo.SHELL_MINI_NUKE]);
    public static final RegistryObject<Item> AMMO_ARTY_NUKE = shell(Turret2Ammo.SHELLS[Turret2Ammo.SHELL_NUKE]);
    public static final RegistryObject<Item> AMMO_ARTY_PHOSPHORUS = shell(Turret2Ammo.SHELLS[Turret2Ammo.SHELL_PHOSPHORUS]);
    public static final RegistryObject<Item> AMMO_ARTY_MINI_NUKE_MULTI = shell(Turret2Ammo.SHELLS[Turret2Ammo.SHELL_MINI_NUKE_MULTI]);
    public static final RegistryObject<Item> AMMO_ARTY_PHOSPHORUS_MULTI = shell(Turret2Ammo.SHELLS[Turret2Ammo.SHELL_PHOSPHORUS_MULTI]);
    public static final RegistryObject<Item> AMMO_ARTY_CARGO = shell(Turret2Ammo.SHELLS[Turret2Ammo.SHELL_CARGO]);
    public static final RegistryObject<Item> AMMO_ARTY_CHLORINE = shell(Turret2Ammo.SHELLS[Turret2Ammo.SHELL_CHLORINE]);
    public static final RegistryObject<Item> AMMO_ARTY_PHOSGENE = shell(Turret2Ammo.SHELLS[Turret2Ammo.SHELL_PHOSGENE]);
    public static final RegistryObject<Item> AMMO_ARTY_MUSTARD = shell(Turret2Ammo.SHELLS[Turret2Ammo.SHELL_MUSTARD]);

    public static final RegistryObject<Item> AMMO_HIMARS = pod(Turret2Ammo.PODS[Turret2Ammo.POD_SMALL]);
    public static final RegistryObject<Item> AMMO_HIMARS_SINGLE = pod(Turret2Ammo.PODS[Turret2Ammo.POD_LARGE]);
    public static final RegistryObject<Item> AMMO_HIMARS_HE = pod(Turret2Ammo.PODS[Turret2Ammo.POD_SMALL_HE]);
    public static final RegistryObject<Item> AMMO_HIMARS_WP = pod(Turret2Ammo.PODS[Turret2Ammo.POD_SMALL_WP]);
    public static final RegistryObject<Item> AMMO_HIMARS_TB = pod(Turret2Ammo.PODS[Turret2Ammo.POD_SMALL_TB]);
    public static final RegistryObject<Item> AMMO_HIMARS_SINGLE_TB = pod(Turret2Ammo.PODS[Turret2Ammo.POD_LARGE_TB]);
    public static final RegistryObject<Item> AMMO_HIMARS_MINI_NUKE = pod(Turret2Ammo.PODS[Turret2Ammo.POD_SMALL_MINI_NUKE]);
    public static final RegistryObject<Item> AMMO_HIMARS_LAVA = pod(Turret2Ammo.PODS[Turret2Ammo.POD_SMALL_LAVA]);

    /* ------------------------------------------------------------------ helpers */

    private static RegistryObject<Block> turret(String name, float resistance,
            TurretBaseBlock.EntityFactory factory, boolean hasGui, boolean dropsContents,
            com.hbm.port.api.multiblock.MultiblockShape shape) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new TurretBaseBlock(
                BlockBehaviour.Properties.of().strength(5F, resistance).sound(SoundType.METAL)
                        .noOcclusion().requiresCorrectToolForDrops(),
                factory, hasGui, dropsContents, shape));
        CREATIVE_ITEMS.add(ITEMS.register(name, () -> new Render2BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    private static <T extends TurretEntity> RegistryObject<BlockEntityType<T>> entity(String name,
            BlockEntityType.BlockEntitySupplier<T> supplier, RegistryObject<Block> block) {
        return BLOCK_ENTITIES.register(name,
                () -> BlockEntityType.Builder.of(supplier, block.get()).build(null));
    }

    /** Original {@code ItemAmmoArty} stack size (the default 64) and its damage-value table. */
    private static RegistryObject<Item> shell(Shell shell) {
        RegistryObject<Item> item = ITEMS.register(shell.itemId, () -> {
            Item created = shell.meta == Turret2Ammo.SHELL_CARGO
                    ? new CargoShellItem(new Item.Properties())
                    : new Item(new Item.Properties());
            shell.item = created;
            return created;
        });
        CREATIVE_ITEMS.add(item);
        return item;
    }

    /** Original {@code ItemAmmoHIMARS.setMaxStackSize(1)} and its damage-value table. */
    private static RegistryObject<Item> pod(Pod pod) {
        RegistryObject<Item> item = ITEMS.register(pod.itemId, () -> {
            Item created = new Item(new Item.Properties().stacksTo(1));
            pod.item = created;
            return created;
        });
        CREATIVE_ITEMS.add(item);
        return item;
    }

    private static boolean registered;

    private Turret2Registration() { }

    /** Called by {@link TurretRegistration#register(IEventBus)}; guarded like every other slice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ENTITY_TYPES.register(modBus);
        modBus.addListener(Turret2Registration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            for (RegistryObject<Item> item : CREATIVE_ITEMS) event.accept(item);
        }
    }

    /** Every item this slice registers, in creative-tab order (six blocks, twenty ammo items). */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : CREATIVE_ITEMS) items.add(item.get());
        return items;
    }

    /** The six turret blocks, in registration order. */
    public static List<Block> blocks() {
        return List.of(TURRET_ARTY.get(), TURRET_HIMARS.get(), TURRET_TAUON.get(),
                TURRET_FRITZ.get(), TURRET_SENTRY.get(), TURRET_SENTRY_DAMAGED.get());
    }

    /** The matching block entity types, in the same order as {@link #blocks()}. */
    public static List<BlockEntityType<?>> entityTypes() {
        return List.of(TURRET_ARTY_ENTITY.get(), TURRET_HIMARS_ENTITY.get(), TURRET_TAUON_ENTITY.get(),
                TURRET_FRITZ_ENTITY.get(), TURRET_SENTRY_ENTITY.get(), TURRET_SENTRY_DAMAGED_ENTITY.get());
    }
}
