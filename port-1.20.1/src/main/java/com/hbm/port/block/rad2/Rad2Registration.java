package com.hbm.port.block.rad2;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration for the six remaining radiation and contamination blocks:
 * {@code balefire}, {@code crystal_pulsar}, {@code crystal_virus}, {@code digamma_matter},
 * {@code fire_digamma} and {@code taint}. All original entries had {@code setCreativeTab(null)},
 * so none is added to a creative tab. The original {@code GeneralConfig.enableVirus} config entry
 * ({@code 1.21_enableVirus}, default false) is exposed as {@code enableVirus} in
 * {@code hbm-rad2.toml}.
 *
 * <p>{@link #register(IEventBus)} is guarded and called from {@link FMLConstructModEvent} so the
 * slice self-registers in this worktree without editing {@code HbmPort}; a later merge call is
 * harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Rad2Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final ForgeConfigSpec.Builder CONFIG = new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.BooleanValue ENABLE_VIRUS = CONFIG.define("enableVirus", false);
    private static boolean registered;

    /** {@code ModBlocks.balefire}: Balefire, Material.fire, hardness 0, light 15. */
    public static final RegistryObject<Block> BALEFIRE = add("balefire", () -> new Balefire(balefire()));
    /** {@code ModBlocks.fire_digamma}: DigammaFlame, Material.fire, hardness 0, resistance 150, light 15. */
    public static final RegistryObject<Block> FIRE_DIGAMMA = add("fire_digamma", () -> new DigammaFlame(digammaFlame()));
    /** {@code ModBlocks.digamma_matter}: DigammaMatter, Material.portal, unbreakable, resistance 18000000. */
    public static final RegistryObject<Block> DIGAMMA_MATTER = add("digamma_matter", () -> new DigammaMatter(
            Properties.of().mapColor(MapColor.NONE).strength(-1F, 18000000F).sound(SoundType.STONE)
                    .noCollission().noOcclusion().dynamicShape()));
    /** {@code ModBlocks.crystal_pulsar}: CrystalPulsar, Material.iron, 15 / infinity. */
    public static final RegistryObject<Block> CRYSTAL_PULSAR = add("crystal_pulsar", () -> new CrystalPulsar(crystal()));
    /** {@code ModBlocks.crystal_virus}: CrystalVirus, Material.iron, 15 / infinity, randomly ticking. */
    public static final RegistryObject<Block> CRYSTAL_VIRUS = add("crystal_virus", () -> new CrystalVirus(crystal().randomTicks()));
    /** {@code ModBlocks.taint}: BlockTaint, Material.iron, 15 / 10, randomly ticking, no drops. */
    public static final RegistryObject<Block> TAINT = add("taint", () -> new BlockTaint(Properties.of()
            .mapColor(MapColor.COLOR_GRAY).strength(15F, 10F).sound(SoundType.STONE)
            .requiresCorrectToolForDrops().randomTicks()));

    private Rad2Registration() { }

    private static Properties balefire() {
        return Properties.of().mapColor(MapColor.FIRE).strength(0F, 0F).sound(SoundType.STONE)
                .noCollission().noOcclusion().replaceable().lightLevel(state -> 15).randomTicks();
    }

    private static Properties digammaFlame() {
        return Properties.of().mapColor(MapColor.NONE).strength(0F, 150F).sound(SoundType.STONE)
                .noCollission().noOcclusion().replaceable().lightLevel(state -> 15);
    }

    private static Properties crystal() {
        return Properties.of().mapColor(MapColor.METAL).strength(15F, Float.POSITIVE_INFINITY)
                .sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> add(String id, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, CONFIG.build(), "hbm-rad2.toml");
    }
}
