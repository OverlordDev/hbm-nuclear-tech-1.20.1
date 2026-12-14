package com.hbm.port.block.coils;

import com.hbm.port.HbmPort;
import java.util.List;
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
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the nine {@code BlockHadronCoil} blocks from {@code ModBlocks}
 * (declarations lines 701-709, constructions lines 1811-1819, registrations lines 3097-3105).
 *
 * <p>Exact ModBlocks values for every coil: {@code Material.iron}, hardness 5.0F, resistance
 * 10.0F, {@code Block.soundTypeMetal}, default light 0, default full-cube bounds, machine tab,
 * {@code ItemBlockBase} (common rarity, no tooltip). The original {@code BlockHadronCoil} exposes
 * no tier or strength accessors; the particle accelerator's coil strengths belong to the separate
 * unported item {@code ItemPACoil}, not to these blocks.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes
 * {@link #register(IEventBus)}; the {@code registered} guard makes a second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HadronCoilsRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    /** Original ModBlocks declaration and registration order. */
    public static final List<String> NAMES = List.of(
            "hadron_coil_alloy", "hadron_coil_gold", "hadron_coil_neodymium", "hadron_coil_magtung",
            "hadron_coil_schrabidium", "hadron_coil_schrabidate", "hadron_coil_starmetal",
            "hadron_coil_chlorophyte", "hadron_coil_mese");

    public static final RegistryObject<Block> HADRON_COIL_ALLOY = add("hadron_coil_alloy");
    public static final RegistryObject<Block> HADRON_COIL_GOLD = add("hadron_coil_gold");
    public static final RegistryObject<Block> HADRON_COIL_NEODYMIUM = add("hadron_coil_neodymium");
    public static final RegistryObject<Block> HADRON_COIL_MAGTUNG = add("hadron_coil_magtung");
    public static final RegistryObject<Block> HADRON_COIL_SCHRABIDIUM = add("hadron_coil_schrabidium");
    public static final RegistryObject<Block> HADRON_COIL_SCHRABIDATE = add("hadron_coil_schrabidate");
    public static final RegistryObject<Block> HADRON_COIL_STARMETAL = add("hadron_coil_starmetal");
    public static final RegistryObject<Block> HADRON_COIL_CHLOROPHYTE = add("hadron_coil_chlorophyte");
    public static final RegistryObject<Block> HADRON_COIL_MESE = add("hadron_coil_mese");

    private static boolean registered;

    private HadronCoilsRegistration() { }

    /** Material.iron, metal step sound, hardness 5.0F, resistance 10.0F; no light. */
    private static BlockBehaviour.Properties coilProperties() {
        return BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> add(String name) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new HadronCoilBlock(coilProperties()));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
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
        modBus.addListener(HadronCoilsRegistration::addCreativeItems);
    }

    /** Original {@code MainRegistry.machineTab}; mapped to the functional blocks tab. */
    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) ITEMS.getEntries().forEach(event::accept);
    }
}
