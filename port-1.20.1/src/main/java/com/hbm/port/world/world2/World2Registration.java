package com.hbm.port.world.world2;

import com.hbm.port.HbmPort;
import com.hbm.port.world.world2.dungeon.JungleDungeonFeature;
import com.hbm.port.world.world2.plants.LegacyFlowerConfiguration;
import com.hbm.port.world.world2.plants.LegacyFlowerFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the world2 slice: {@code leaves_layer} (block + item) and the two feature
 * types {@code hbm:jungle_dungeon} and {@code hbm:legacy_flowers}. {@link HbmPort} calls the
 * guarded {@link #register(IEventBus)} on the mod bus.
 */
public final class World2Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    /** {@code ModBlocks.leaves_layer}: Material.leaves, hardness 0.1, grass sound, light opacity 0. */
    public static final RegistryObject<Block> LEAVES_LAYER = BLOCKS.register("leaves_layer",
            () -> new LeavesLayerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
                    .strength(0.1F).sound(SoundType.GRASS).noOcclusion().replaceable()
                    .pushReaction(PushReaction.DESTROY).noLootTable()));
    public static final RegistryObject<Item> LEAVES_LAYER_ITEM = ITEMS.register("leaves_layer",
            () -> new BlockItem(LEAVES_LAYER.get(), new Item.Properties()));

    public static final ResourceLocation JUNGLE_DUNGEON_FEATURE_ID =
            new ResourceLocation(HbmPort.MOD_ID, "jungle_dungeon");
    public static final JungleDungeonFeature JUNGLE_DUNGEON_FEATURE =
            new JungleDungeonFeature(NoneFeatureConfiguration.CODEC);
    public static final ResourceLocation LEGACY_FLOWERS_FEATURE_ID =
            new ResourceLocation(HbmPort.MOD_ID, "legacy_flowers");
    public static final LegacyFlowerFeature LEGACY_FLOWERS_FEATURE =
            new LegacyFlowerFeature(LegacyFlowerConfiguration.CODEC);

    private static boolean registered;
    private static boolean featuresRegistered;

    private World2Registration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(World2Registration::onRegister);
        modBus.addListener(World2Registration::addCreativeItems);
    }

    private static void onRegister(RegisterEvent event) {
        if (featuresRegistered || !event.getRegistryKey().equals(Registries.FEATURE)) return;
        featuresRegistered = true;
        event.register(Registries.FEATURE, JUNGLE_DUNGEON_FEATURE_ID, () -> JUNGLE_DUNGEON_FEATURE);
        event.register(Registries.FEATURE, LEGACY_FLOWERS_FEATURE_ID, () -> LEGACY_FLOWERS_FEATURE);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) event.accept(LEAVES_LAYER_ITEM);
    }
}
