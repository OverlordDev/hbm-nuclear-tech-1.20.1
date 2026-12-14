package com.hbm.port.block.depth;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the depth strata {@code stone_depth} / {@code stone_depth_nether} and of the
 * {@code hbm:depth_deposit} feature type behind {@code DepthDeposit}.
 *
 * <p>Both strata are the original {@code BlockDepth}: {@code Material.rock},
 * {@code setBlockUnbreakable()} and resistance 10, i.e. strength -1/10 with the stone sound and
 * no correct-tool requirement, like the existing depth ores in {@code Ores2Registration}. The
 * original tool-dependent hardness ({@code IDepthRockTool} at 1/50) has no port equivalent yet,
 * so the depth ores already omit it and these blocks do the same. The ids are listed in the
 * slice-local {@code hbm:depth_pickaxe} tag; the shared {@code minecraft:mineable/pickaxe} tag is
 * not edited here.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes the
 * required {@link #register(IEventBus)} entry point; the guard makes a later merge call from
 * {@code HbmPort} harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DepthRegistration {
    /** One {@code HbmWorldGen} {@code DepthDeposit.generateCondition*} call, with its placed-feature height band. */
    public record DepthDeposit(String id, String ore, String filler, String target, int size, double fill,
            int minY, int maxY, int chance) { }

    /** The four original calls: HbmWorldGen lines for cinnebar/borax (size 5, fill 0.8) and nether neodymium (size 7, fill 0.6, bands at 0 and 125). */
    public static final List<DepthDeposit> DEPOSITS = List.of(
            new DepthDeposit("ore_depth_cinnebar", "ore_depth_cinnebar", "stone_depth", "minecraft:stone", 5, 0.8D, 0, 2, 16),
            new DepthDeposit("ore_depth_borax", "ore_depth_borax", "stone_depth", "minecraft:stone", 5, 0.8D, 0, 2, 16),
            new DepthDeposit("ore_depth_nether_neodymium", "ore_depth_nether_neodymium", "stone_depth_nether",
                    "minecraft:netherrack", 7, 0.6D, 0, 2, 16),
            new DepthDeposit("ore_depth_nether_neodymium_high", "ore_depth_nether_neodymium", "stone_depth_nether",
                    "minecraft:netherrack", 7, 0.6D, 125, 127, 16));

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    /** {@code ModBlocks.stone_depth}: {@code BlockDepth}, unbreakable, resistance 10. */
    public static final RegistryObject<Block> STONE_DEPTH = register("stone_depth");
    /** {@code ModBlocks.stone_depth_nether}: {@code BlockDepth}, unbreakable, resistance 10. */
    public static final RegistryObject<Block> STONE_DEPTH_NETHER = register("stone_depth_nether");

    public static final ResourceLocation FEATURE_ID = new ResourceLocation(HbmPort.MOD_ID, "depth_deposit");
    public static final DepthDepositFeature FEATURE = new DepthDepositFeature(DepthDepositConfig.CODEC);

    private static boolean registered;
    private static boolean featureRegistered;

    private DepthRegistration() { }

    private static RegistryObject<Block> register(String id) {
        RegistryObject<Block> block = BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.of()
                .strength(-1.0F, 10.0F).sound(SoundType.STONE)));
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    public static Block block(String id) {
        if (id.equals("stone_depth")) return STONE_DEPTH.get();
        if (id.equals("stone_depth_nether")) return STONE_DEPTH_NETHER.get();
        return null;
    }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(DepthRegistration::addCreativeItems);
        modBus.addListener(DepthRegistration::onRegister);
    }

    private static void onRegister(RegisterEvent event) {
        if (featureRegistered || !event.getRegistryKey().equals(Registries.FEATURE)) return;
        featureRegistered = true;
        event.register(Registries.FEATURE, FEATURE_ID, () -> FEATURE);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(STONE_DEPTH.get().asItem());
            event.accept(STONE_DEPTH_NETHER.get().asItem());
        }
    }
}
