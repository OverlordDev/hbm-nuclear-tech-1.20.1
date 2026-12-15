package com.hbm.port.block.rails;

import com.hbm.port.HbmPort;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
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
 * Registration of the 15 original rail blocks from {@code ModBlocks}: four {@code RailGeneric}
 * rails in the transportation tab and eleven {@code BlockDummyable} rails with a null creative
 * tab ({@code RailStandard*}, {@code RailNarrowStraight/Curve}).
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} and also exposes the required {@link #register(IEventBus)} entry
 * point; the {@code registered} guard makes a second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RailsRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> RAIL_WOOD = generic("rail_wood", 0.2F, true, true, false,
            "rail_wood", "rail_wood_turned");
    public static final RegistryObject<Block> RAIL_NARROW = generic("rail_narrow", 0.4F, true, true, false,
            "rail_narrow", "rail_narrow_turned");
    public static final RegistryObject<Block> RAIL_HIGHSPEED = generic("rail_highspeed", 1.0F, false, true, false,
            "rail_highspeed", "rail_highspeed");
    public static final RegistryObject<Block> RAIL_BOOSTER = generic("rail_booster", 1.0F, false, true, true,
            "rail_booster", "rail_booster");

    public static final RegistryObject<Block> RAIL_NARROW_STRAIGHT = dummy("rail_narrow_straight", () -> new RailNarrowStraight(dummyProps()));
    public static final RegistryObject<Block> RAIL_NARROW_CURVE = dummy("rail_narrow_curve", () -> new RailNarrowCurve(dummyProps()));
    public static final RegistryObject<Block> RAIL_LARGE_STRAIGHT = dummy("rail_large_straight", () -> new RailStandardStraight(dummyProps()));
    public static final RegistryObject<Block> RAIL_LARGE_STRAIGHT_SHORT =
            dummy("rail_large_straight_short", () -> new RailStandardStraightShort(dummyProps()));
    public static final RegistryObject<Block> RAIL_LARGE_CURVE = dummy("rail_large_curve", () -> new RailStandardCurveBase(dummyProps()));
    public static final RegistryObject<Block> RAIL_LARGE_CURVE_7 = dummy("rail_large_curve_7", () -> new RailStandardCurveWide7(dummyProps()));
    public static final RegistryObject<Block> RAIL_LARGE_CURVE_9 = dummy("rail_large_curve_9", () -> new RailStandardCurveWide9(dummyProps()));
    public static final RegistryObject<Block> RAIL_LARGE_RAMP = dummy("rail_large_ramp", () -> new RailStandardRamp(dummyProps()));
    public static final RegistryObject<Block> RAIL_LARGE_BUFFER = dummy("rail_large_buffer", () -> new RailStandardBuffer(dummyProps()));
    public static final RegistryObject<Block> RAIL_LARGE_SWITCH = dummy("rail_large_switch", () -> new RailStandardSwitch(dummyProps()));
    public static final RegistryObject<Block> RAIL_LARGE_SWITCH_FLIPPED =
            dummy("rail_large_switch_flipped", () -> new RailStandardSwitchFlipped(dummyProps()));

    public static final RegistryObject<BlockEntityType<RailCoreBlockEntity>> RAIL_CORE = BLOCK_ENTITIES.register("rail_core",
            () -> BlockEntityType.Builder.of(RailCoreBlockEntity::new,
                    RAIL_NARROW_STRAIGHT.get(), RAIL_NARROW_CURVE.get(), RAIL_LARGE_STRAIGHT.get(),
                    RAIL_LARGE_STRAIGHT_SHORT.get(), RAIL_LARGE_CURVE.get(), RAIL_LARGE_CURVE_7.get(),
                    RAIL_LARGE_CURVE_9.get(), RAIL_LARGE_RAMP.get(), RAIL_LARGE_BUFFER.get(),
                    RAIL_LARGE_SWITCH.get(), RAIL_LARGE_SWITCH_FLIPPED.get()).build(null));

    private static boolean registered;

    private RailsRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(RailsRegistration::addCreativeItems);
    }

    private static RegistryObject<Block> generic(String id, float maxSpeed, boolean flexible, boolean slopable,
            boolean booster, String texture, String turnedTexture) {
        RegistryObject<Block> block = BLOCKS.register(id,
                () -> new RailGenericBlock(genericProps(), maxSpeed, flexible, slopable, booster, texture, turnedTexture));
        ITEMS.register(id, () -> new RailGenericBlockItem((RailGenericBlock) block.get(), new Item.Properties()));
        return block;
    }

    private static RegistryObject<Block> dummy(String id, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()) {
            @Override
            public void initializeClient(Consumer<IClientItemExtensions> consumer) {
                consumer.accept(RailsClient.items());
            }
        });
        return block;
    }

    /** Original Material.iron rails with harvest level 0: no collision, default stone step sound. */
    private static BlockBehaviour.Properties genericProps() {
        return BlockBehaviour.Properties.of().noCollission().strength(5.0F, 10.0F);
    }

    /** Original BlockDummyable(Material.iron): 5 / 10, default step sound, dynamic thin shape. */
    private static BlockBehaviour.Properties dummyProps() {
        return BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion().dynamicShape();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(RAIL_WOOD);
            event.accept(RAIL_NARROW);
            event.accept(RAIL_HIGHSPEED);
            event.accept(RAIL_BOOSTER);
        }
    }
}
