package com.hbm.port.block.bomb;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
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
 * Registration of conventional explosives stage 1: TNT, dynamite, C4, semtex, the two plastic
 * explosive blocks, the four timed charges, the five landmines, the primed-TNT entity and the two
 * detonators.
 *
 * <p>Hardness/resistance are the original {@code ModBlocks} values: the TNT family is hardness 0 /
 * resistance 0 with the grass step sound, the plastic blocks 2 / 2 with metal, the charges 0 / 1,
 * and the mines 1 / 5. The charge and mine blocks have no loot table because the original
 * {@code getItemDropped()} returned null. The nuclear bomb blocks (boy, man, gadget, fleija, custom,
 * tsar, ...) are deliberately not part of this slice.</p>
 */
public final class ExplosivesRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> TNT = BLOCKS.register("tnt_ntm",
            () -> new ExplosiveTntBlock(tnt(), 10F, true));
    public static final RegistryObject<Block> DYNAMITE = BLOCKS.register("dynamite",
            () -> new ExplosiveTntBlock(tnt(), 8F, true));
    public static final RegistryObject<Block> C4 = BLOCKS.register("c4",
            () -> new ExplosiveTntBlock(tnt(), 15F, true));
    public static final RegistryObject<Block> SEMTEX = BLOCKS.register("semtex",
            () -> new ExplosiveTntBlock(tnt(), 12F, true));

    public static final RegistryObject<Block> BLOCK_C4 = BLOCKS.register("block_c4",
            () -> new PlasticExplosiveBlock(plastic()));
    public static final RegistryObject<Block> BLOCK_SEMTEX = BLOCKS.register("block_semtex",
            () -> new PlasticExplosiveBlock(plastic()));

    public static final RegistryObject<Block> CHARGE_DYNAMITE = BLOCKS.register("charge_dynamite",
            () -> new ChargeBlock(charge(), ChargeKind.DYNAMITE));
    public static final RegistryObject<Block> CHARGE_MINER = BLOCKS.register("charge_miner",
            () -> new ChargeBlock(charge(), ChargeKind.MINER));
    public static final RegistryObject<Block> CHARGE_C4 = BLOCKS.register("charge_c4",
            () -> new ChargeBlock(charge(), ChargeKind.C4));
    public static final RegistryObject<Block> CHARGE_SEMTEX = BLOCKS.register("charge_semtex",
            () -> new ChargeBlock(charge(), ChargeKind.SEMTEX));

    public static final RegistryObject<Block> MINE_AP = BLOCKS.register("mine_ap",
            () -> new LandmineBlock(mine(), LandmineKind.AP));
    public static final RegistryObject<Block> MINE_HE = BLOCKS.register("mine_he",
            () -> new LandmineBlock(mine(), LandmineKind.HE));
    public static final RegistryObject<Block> MINE_SHRAP = BLOCKS.register("mine_shrap",
            () -> new LandmineBlock(mine(), LandmineKind.SHRAP));
    public static final RegistryObject<Block> MINE_FAT = BLOCKS.register("mine_fat",
            () -> new LandmineBlock(mine(), LandmineKind.FAT));
    public static final RegistryObject<Block> MINE_NAVAL = BLOCKS.register("mine_naval",
            () -> new LandmineBlock(mine(), LandmineKind.NAVAL));

    public static final RegistryObject<Item> TNT_ITEM = blockItem(TNT);
    public static final RegistryObject<Item> DYNAMITE_ITEM = blockItem(DYNAMITE);
    public static final RegistryObject<Item> C4_ITEM = blockItem(C4);
    public static final RegistryObject<Item> SEMTEX_ITEM = blockItem(SEMTEX);
    public static final RegistryObject<Item> BLOCK_C4_ITEM = blockItem(BLOCK_C4);
    public static final RegistryObject<Item> BLOCK_SEMTEX_ITEM = blockItem(BLOCK_SEMTEX);
    public static final RegistryObject<Item> CHARGE_DYNAMITE_ITEM = blockItem(CHARGE_DYNAMITE);
    public static final RegistryObject<Item> CHARGE_MINER_ITEM = blockItem(CHARGE_MINER);
    public static final RegistryObject<Item> CHARGE_C4_ITEM = blockItem(CHARGE_C4);
    public static final RegistryObject<Item> CHARGE_SEMTEX_ITEM = blockItem(CHARGE_SEMTEX);
    public static final RegistryObject<Item> MINE_AP_ITEM = blockItem(MINE_AP);
    public static final RegistryObject<Item> MINE_HE_ITEM = blockItem(MINE_HE);
    public static final RegistryObject<Item> MINE_SHRAP_ITEM = blockItem(MINE_SHRAP);
    public static final RegistryObject<Item> MINE_FAT_ITEM = blockItem(MINE_FAT);
    public static final RegistryObject<Item> MINE_NAVAL_ITEM = blockItem(MINE_NAVAL);

    public static final RegistryObject<Item> DETONATOR = ITEMS.register("detonator",
            () -> new DetonatorItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> DETONATOR_MULTI = ITEMS.register("detonator_multi",
            () -> new MultiDetonatorItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<EntityType<PrimedExplosiveEntity>> PRIMED_TNT = ENTITY_TYPES.register(
            "entity_ntm_tnt_primed", () -> EntityType.Builder
                    .<PrimedExplosiveEntity>of(PrimedExplosiveEntity::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build("entity_ntm_tnt_primed"));

    public static final RegistryObject<BlockEntityType<ChargeBlockEntity>> CHARGE_ENTITY =
            BLOCK_ENTITIES.register("tileentity_explosive_charge", () -> BlockEntityType.Builder
                    .of(ChargeBlockEntity::new, CHARGE_DYNAMITE.get(), CHARGE_MINER.get(),
                            CHARGE_C4.get(), CHARGE_SEMTEX.get())
                    .build(null));
    public static final RegistryObject<BlockEntityType<LandmineBlockEntity>> LANDMINE_ENTITY =
            BLOCK_ENTITIES.register("tileentity_landmine", () -> BlockEntityType.Builder
                    .of(LandmineBlockEntity::new, MINE_AP.get(), MINE_HE.get(), MINE_SHRAP.get(),
                            MINE_FAT.get(), MINE_NAVAL.get())
                    .build(null));

    private static boolean registered;

    private ExplosivesRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ENTITY_TYPES.register(modBus);
        modBus.addListener(ExplosivesRegistration::addCreativeItems);
    }

    private static RegistryObject<Item> blockItem(RegistryObject<Block> block) {
        return ITEMS.register(block.getId().getPath(),
                () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static BlockBehaviour.Properties tnt() {
        return BlockBehaviour.Properties.of().strength(0F, 0F).sound(SoundType.GRASS);
    }

    private static BlockBehaviour.Properties plastic() {
        return BlockBehaviour.Properties.of().strength(2F, 2F).sound(SoundType.METAL);
    }

    private static BlockBehaviour.Properties charge() {
        return BlockBehaviour.Properties.of().strength(0F, 1F).sound(SoundType.STONE)
                .noOcclusion().noLootTable();
    }

    private static BlockBehaviour.Properties mine() {
        return BlockBehaviour.Properties.of().strength(1F, 5F).sound(SoundType.STONE)
                .noOcclusion().noLootTable();
    }

    /** Every block item this slice contributes, in the original registration order. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        items.add(TNT_ITEM.get());
        items.add(DYNAMITE_ITEM.get());
        items.add(SEMTEX_ITEM.get());
        items.add(C4_ITEM.get());
        items.add(BLOCK_SEMTEX_ITEM.get());
        items.add(BLOCK_C4_ITEM.get());
        items.add(CHARGE_DYNAMITE_ITEM.get());
        items.add(CHARGE_MINER_ITEM.get());
        items.add(CHARGE_C4_ITEM.get());
        items.add(CHARGE_SEMTEX_ITEM.get());
        items.add(MINE_AP_ITEM.get());
        items.add(MINE_SHRAP_ITEM.get());
        items.add(MINE_HE_ITEM.get());
        items.add(MINE_FAT_ITEM.get());
        items.add(MINE_NAVAL_ITEM.get());
        items.add(DETONATOR.get());
        items.add(DETONATOR_MULTI.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
        creativeItems().forEach(event::accept);
    }
}
