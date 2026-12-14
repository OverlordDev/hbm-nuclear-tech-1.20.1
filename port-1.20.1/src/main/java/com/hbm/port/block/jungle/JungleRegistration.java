package com.hbm.port.block.jungle;

import com.hbm.port.HbmPort;
import com.hbm.port.item.med.MedRegistration;
import com.hbm.port.radiation.RadiationRegistration;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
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

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class JungleRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static boolean registered;
    static final RegistryObject<Item> MECH_KEY = ITEMS.register("mech_key", () -> new Item(new Item.Properties().stacksTo(1)));
    static final RegistryObject<Item> KEY = ITEMS.register("key_red", () -> new Item(new Item.Properties().stacksTo(1)));
    static final RegistryObject<Item> CRACKED_KEY = ITEMS.register("key_red_cracked", () -> new Item(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Block> FORGOTTEN = add("brick_forgotten", ForgottenBrick::new);
    public static final RegistryObject<Block> LOCK = add("brick_forgotten_lock", ForgottenLock::new);
    public static final RegistryObject<Block> CIRCLE = add("brick_jungle_circle", JungleCircle::new);
    public static final RegistryObject<Block> FRAGILE = add("brick_jungle_fragile", FragileBrick::new);
    public static final RegistryObject<Block> GLYPH = add("brick_jungle_glyph", () -> new VariantBrick(stone(15, 360)));
    public static final RegistryObject<Block> MYSTIC = add("brick_jungle_mystic", () -> new JungleOre(MedRegistration.TAINT_EFFECT, 2));
    public static final RegistryObject<Block> OOZE = add("brick_jungle_ooze", () -> new JungleOre(RadiationRegistration.RADIATION_EFFECT, 9));
    public static final RegistryObject<Block> TRAP = add("brick_jungle_trap", TrappedBrick::new);
    public static final RegistryObject<Block> RED = add("brick_red", RedBrick::new);
    static final RegistryObject<BlockEntityType<TrapDetector>> DETECTOR = TYPES.register("brick_jungle_trap",
            () -> BlockEntityType.Builder.of(TrapDetector::new, TRAP.get()).build(null));

    private JungleRegistration() { }

    static ResourceLocation id(String path) { return new ResourceLocation(HbmPort.MOD_ID, path); }

    static BlockBehaviour.Properties stone(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> add(String name, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener(JungleRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.BUILDING_BLOCKS) return;
        event.accept(CIRCLE);
        event.accept(FRAGILE);
        event.accept(MYSTIC);
        event.accept(OOZE);
        for (int i = 0; i < 16; i++) event.accept(VariantBrick.stack(GLYPH.get(), i));
        for (int i = 0; i < TrappedBrick.Trap.values().length; i++) event.accept(VariantBrick.stack(TRAP.get(), i));
    }
}
