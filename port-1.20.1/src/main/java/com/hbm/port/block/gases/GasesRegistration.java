package com.hbm.port.block.gases;

import com.hbm.port.HbmPort;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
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
 * Registration of the ten airborne gas blocks of {@code ModBlocks} in original order:
 * {@code chlorine_gas}, {@code gas_radon}, {@code gas_radon_dense}, {@code gas_radon_tomb},
 * {@code gas_meltdown}, {@code gas_monoxide}, {@code gas_asbestos}, {@code gas_coal},
 * {@code gas_flammable}, {@code gas_explosive}.
 *
 * <p>Every original entry used {@code MaterialGas} (colourless air map colour, no-push mobility,
 * replaceable, non-blocking movement, non-solid), hardness 0.0F and resistance 0.0F, the default
 * block sound (stone) and {@code MainRegistry.machineTab}. They have no harvest tool and drop
 * nothing ({@code getItemDropped} returned null), so the ported blocks use {@code noLootTable}
 * and no mineable tag. {@code machineTab} maps to {@code CreativeModeTabs.FUNCTIONAL_BLOCKS} like
 * the other ported machine slices.</p>
 *
 * <p>{@code HbmPort} is merge-owned and not edited: {@link #onConstruct(FMLConstructModEvent)}
 * self-registers this slice through {@code @Mod.EventBusSubscriber}; the {@code registered} guard
 * makes a later explicit {@code GasesRegistration.register(modBus)} call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GasesRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();
    private static boolean registered;

    /** {@code ModBlocks.chlorine_gas}: BlockGasClorine, (0.7, 0.8, 0.6). */
    public static final RegistryObject<Block> CHLORINE_GAS = add("chlorine_gas", () -> new ChlorineGasBlock(gas()));
    /** {@code ModBlocks.gas_radon}: BlockGasRadon, (0.1, 0.8, 0.1). */
    public static final RegistryObject<Block> GAS_RADON = add("gas_radon", () -> new GasRadonBlock(gas()));
    /** {@code ModBlocks.gas_radon_dense}: BlockGasRadonDense, (0.1, 0.5, 0.1). */
    public static final RegistryObject<Block> GAS_RADON_DENSE = add("gas_radon_dense", () -> new GasRadonDenseBlock(gas()));
    /** {@code ModBlocks.gas_radon_tomb}: BlockGasRadonTomb, (0.1, 0.3, 0.1). */
    public static final RegistryObject<Block> GAS_RADON_TOMB = add("gas_radon_tomb", () -> new GasRadonTombBlock(gas()));
    /** {@code ModBlocks.gas_meltdown}: BlockGasMeltdown, (0.1, 0.4, 0.1). */
    public static final RegistryObject<Block> GAS_MELTDOWN = add("gas_meltdown", () -> new GasMeltdownBlock(gas()));
    /** {@code ModBlocks.gas_monoxide}: BlockGasMonoxide, (0.1, 0.1, 0.1). */
    public static final RegistryObject<Block> GAS_MONOXIDE = add("gas_monoxide", () -> new GasMonoxideBlock(gas()));
    /** {@code ModBlocks.gas_asbestos}: BlockGasAsbestos, (0.6, 0.6, 0.5). */
    public static final RegistryObject<Block> GAS_ASBESTOS = add("gas_asbestos", () -> new GasAsbestosBlock(gas()));
    /** {@code ModBlocks.gas_coal}: BlockGasCoal, (0.2, 0.2, 0.2). */
    public static final RegistryObject<Block> GAS_COAL = add("gas_coal", () -> new GasCoalBlock(gas()));
    /** {@code ModBlocks.gas_flammable}: BlockGasFlammable, (0.8, 0.8, 0.2). */
    public static final RegistryObject<Block> GAS_FLAMMABLE = add("gas_flammable", () -> new GasFlammableBlock(gas()));
    /** {@code ModBlocks.gas_explosive}: BlockGasExplosive, inherited (0.8, 0.8, 0.2). */
    public static final RegistryObject<Block> GAS_EXPLOSIVE = add("gas_explosive", () -> new GasExplosiveBlock(gas()));

    private GasesRegistration() { }

    private static Properties gas() {
        return Properties.of().mapColor(MapColor.NONE).strength(0F, 0F).sound(SoundType.STONE)
                .noCollission().noOcclusion().replaceable().pushReaction(PushReaction.DESTROY).noLootTable();
    }

    private static RegistryObject<Block> add(String id, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        BLOCK_MAP.put(id, block);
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
        modBus.addListener(GasesRegistration::registerCapabilities);
        modBus.addListener(GasesRegistration::addCreativeItems);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(GasExposure.class);
    }

    /** Original {@code MainRegistry.machineTab}; see {@code merge/cm1/NOTES.md} item 9. */
    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (RegistryObject<Block> block : BLOCK_MAP.values()) event.accept(block);
        }
    }
}
