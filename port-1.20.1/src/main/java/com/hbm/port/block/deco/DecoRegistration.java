package com.hbm.port.block.deco;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the basalt, concrete and dense stone building blocks, called from {@code HbmPort}.
 * Hardness and blast resistance are copied from the original ModBlocks entries. Basalt keeps the
 * original BlockPillar behaviour (static top/side textures, no axis); concrete pillar keeps the
 * original BlockRotatablePillar behaviour (rotating around the placed axis).
 */
public final class DecoRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    public static final RegistryObject<Block> BASALT = register("basalt", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> BASALT_SMOOTH = register("basalt_smooth", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> BASALT_BRICK = register("basalt_brick", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> BASALT_POLISHED = register("basalt_polished", () -> new Block(stone(5.0F, 10.0F)));
    public static final RegistryObject<Block> BASALT_TILES = register("basalt_tiles", () -> new Block(stone(5.0F, 10.0F)));

    public static final RegistryObject<Block> CONCRETE_SMOOTH = register("concrete_smooth", () -> new NoSpawnBlock(stone(15.0F, 140.0F)));
    public static final RegistryObject<Block> CONCRETE = register("concrete", () -> new NoSpawnBlock(stone(15.0F, 140.0F)));
    public static final RegistryObject<Block> CONCRETE_PILLAR = register("concrete_pillar", () -> new RotatedPillarBlock(stone(15.0F, 180.0F)));

    public static final RegistryObject<Block> BRICK_CONCRETE = register("brick_concrete", () -> new NoSpawnBlock(stone(15.0F, 160.0F)));
    public static final RegistryObject<Block> BRICK_CONCRETE_MOSSY = register("brick_concrete_mossy", () -> new Block(stone(15.0F, 160.0F)));
    public static final RegistryObject<Block> BRICK_CONCRETE_CRACKED = register("brick_concrete_cracked", () -> new Block(stone(15.0F, 60.0F)));
    public static final RegistryObject<Block> BRICK_CONCRETE_BROKEN = register("brick_concrete_broken", () -> new Block(stone(15.0F, 45.0F)));

    public static final RegistryObject<Block> REINFORCED_STONE = register("reinforced_stone", () -> new Block(stone(15.0F, 100.0F)));

    private static boolean registered;

    private DecoRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(DecoRegistration::addCreativeItems);
    }

    private static RegistryObject<Block> register(String name, Supplier<Block> block) {
        RegistryObject<Block> result = BLOCKS.register(name, block);
        ITEMS.register(name, () -> new BlockItem(result.get(), new Item.Properties()));
        return result;
    }

    private static BlockBehaviour.Properties stone(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.BUILDING_BLOCKS) return;
        event.accept(BASALT);
        event.accept(BASALT_SMOOTH);
        event.accept(BASALT_BRICK);
        event.accept(BASALT_POLISHED);
        event.accept(BASALT_TILES);
        event.accept(CONCRETE_SMOOTH);
        event.accept(CONCRETE);
        event.accept(CONCRETE_PILLAR);
        event.accept(BRICK_CONCRETE);
        event.accept(BRICK_CONCRETE_MOSSY);
        event.accept(BRICK_CONCRETE_CRACKED);
        event.accept(BRICK_CONCRETE_BROKEN);
        event.accept(REINFORCED_STONE);
    }
}
