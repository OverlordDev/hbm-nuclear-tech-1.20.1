package com.hbm.port.block.fluidvalves;

import com.hbm.port.HbmPort;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.util.ForgeSoundType;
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
 * Registration of the eight fluid control blocks of {@code ModBlocks}: {@code fluid_pump},
 * {@code fluid_valve}, {@code fluid_counter_valve}, {@code fluid_switch},
 * {@code flow_control_pump} (plus its port-only part block {@code flow_control_pump_part}) and the
 * three pipe anchors {@code pipe_anchor}, {@code pipe_anchor_exhaust}, {@code pipe_anchor_pneumatic}.
 *
 * <p>Exact ModBlocks values: every block uses {@code Material.iron}, hardness 5.0F and resistance
 * 10.0F. {@code fluid_pump}, {@code pipe_anchor}, {@code pipe_anchor_exhaust} and
 * {@code pipe_anchor_pneumatic} set {@code ModSoundTypes.pipe}: volume/pitch 0.85, place/break
 * {@code hbm:block.pipePlaced}, step from the metal block sound's stone step. The valves and the
 * flow control pump/part keep the default {@code soundTypeStone}. All are pickaxe blocks.
 * {@code fluid_pump} has {@code creativeTab(null)} so it stays out of the creative tab.</p>
 *
 * <p>{@code HbmPort} is not edited: {@link #onConstruct(FMLConstructModEvent)} self-registers this
 * slice on the mod bus for the isolated worktree, and the {@code registered} guard makes the
 * merge-time explicit {@code FluidValvesRegistration.register(modBus)} call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class FluidValvesRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModSoundTypes.pipe}: customDig(Block.soundTypeMetal, "hbm:block.pipePlaced", 0.85F, 0.85F). */
    static final SoundType PIPE_SOUND = new ForgeSoundType(0.85F, 0.85F,
            () -> HbmSounds.get("block.pipePlaced"), SoundType.STONE::getStepSound,
            () -> HbmSounds.get("block.pipePlaced"), SoundType.STONE::getHitSound, SoundType.STONE::getFallSound);

    private static BlockBehaviour.Properties pipeProps() {
        return BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(PIPE_SOUND).noOcclusion().requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties stoneProps() {
        return BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties stoneNoOcclusionProps() {
        return BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops();
    }

    /** {@code ModBlocks.fluid_pump}: Material.iron, hardness 5, resistance 10, pipe sound, creativeTab null. */
    public static final RegistryObject<Block> FLUID_PUMP = BLOCKS.register("fluid_pump",
            () -> new FluidPumpBlock(pipeProps()));
    /** {@code ModBlocks.fluid_valve}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> FLUID_VALVE = BLOCKS.register("fluid_valve",
            () -> new FluidValveBlock(stoneProps()));
    /** {@code ModBlocks.fluid_switch}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> FLUID_SWITCH = BLOCKS.register("fluid_switch",
            () -> new FluidSwitchBlock(stoneProps()));
    /** {@code ModBlocks.fluid_counter_valve}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> FLUID_COUNTER_VALVE = BLOCKS.register("fluid_counter_valve",
            () -> new FluidCounterValveBlock(stoneProps()));
    /** {@code ModBlocks.flow_control_pump}: Material.iron, hardness 5, resistance 10, pipe texture, default stone sound. */
    public static final RegistryObject<Block> FLOW_CONTROL_PUMP = BLOCKS.register("flow_control_pump",
            () -> new FlowControlPumpBlock(stoneNoOcclusionProps()));
    /** Port-only invisible shell cells of the flow control pump's {@code {0,0,0,0,1,1}} multiblock. */
    public static final RegistryObject<Block> FLOW_CONTROL_PUMP_PART = BLOCKS.register("flow_control_pump_part",
            () -> new FlowControlPumpPartBlock(stoneNoOcclusionProps().noLootTable()));
    /** {@code ModBlocks.pipe_anchor}: Material.iron, hardness 5, resistance 10, pipe sound. */
    public static final RegistryObject<Block> PIPE_ANCHOR = BLOCKS.register("pipe_anchor",
            () -> new PipeAnchorBlock(pipeProps(), PipeAnchorBlock.Kind.FLUID));
    /** {@code ModBlocks.pipe_anchor_exhaust}: Material.iron, hardness 5, resistance 10, pipe sound. */
    public static final RegistryObject<Block> PIPE_ANCHOR_EXHAUST = BLOCKS.register("pipe_anchor_exhaust",
            () -> new PipeAnchorBlock(pipeProps(), PipeAnchorBlock.Kind.EXHAUST));
    /** {@code ModBlocks.pipe_anchor_pneumatic}: Material.iron, hardness 5, resistance 10, pipe sound. */
    public static final RegistryObject<Block> PIPE_ANCHOR_PNEUMATIC = BLOCKS.register("pipe_anchor_pneumatic",
            () -> new PipeAnchorBlock(pipeProps(), PipeAnchorBlock.Kind.PNEUMATIC));

    public static final RegistryObject<Item> FLUID_PUMP_ITEM = ITEMS.register("fluid_pump",
            () -> new BlockItem(FLUID_PUMP.get(), new Item.Properties()));
    public static final RegistryObject<Item> FLUID_VALVE_ITEM = ITEMS.register("fluid_valve",
            () -> new BlockItem(FLUID_VALVE.get(), new Item.Properties()));
    public static final RegistryObject<Item> FLUID_SWITCH_ITEM = ITEMS.register("fluid_switch",
            () -> new BlockItem(FLUID_SWITCH.get(), new Item.Properties()));
    public static final RegistryObject<Item> FLUID_COUNTER_VALVE_ITEM = ITEMS.register("fluid_counter_valve",
            () -> new FluidValveItem(FLUID_COUNTER_VALVE.get(), new Item.Properties(), "block.hbm.fluid_counter_valve.desc"));
    public static final RegistryObject<Item> FLOW_CONTROL_PUMP_ITEM = ITEMS.register("flow_control_pump",
            () -> new FluidValveItem(FLOW_CONTROL_PUMP.get(), new Item.Properties(), "block.hbm.flow_control_pump.desc"));
    public static final RegistryObject<Item> PIPE_ANCHOR_ITEM = ITEMS.register("pipe_anchor",
            () -> new PipeAnchorItem(PIPE_ANCHOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> PIPE_ANCHOR_EXHAUST_ITEM = ITEMS.register("pipe_anchor_exhaust",
            () -> new PipeAnchorItem(PIPE_ANCHOR_EXHAUST.get(), new Item.Properties()));
    public static final RegistryObject<Item> PIPE_ANCHOR_PNEUMATIC_ITEM = ITEMS.register("pipe_anchor_pneumatic",
            () -> new PipeAnchorItem(PIPE_ANCHOR_PNEUMATIC.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<FluidPumpEntity>> FLUID_PUMP_ENTITY = BLOCK_ENTITIES.register("fluid_pump",
            () -> BlockEntityType.Builder.of(FluidPumpEntity::new, FLUID_PUMP.get()).build(null));
    /** Shared by {@code fluid_valve} and {@code fluid_switch}, like the original {@code TileEntityFluidValve}. */
    public static final RegistryObject<BlockEntityType<FluidValveEntity>> FLUID_VALVE_ENTITY = BLOCK_ENTITIES.register("fluid_valve",
            () -> BlockEntityType.Builder.of(FluidValveEntity::new, FLUID_VALVE.get(), FLUID_SWITCH.get()).build(null));
    public static final RegistryObject<BlockEntityType<FluidCounterValveEntity>> FLUID_COUNTER_VALVE_ENTITY = BLOCK_ENTITIES.register("fluid_counter_valve",
            () -> BlockEntityType.Builder.of(FluidCounterValveEntity::new, FLUID_COUNTER_VALVE.get()).build(null));
    public static final RegistryObject<BlockEntityType<FlowControlPumpEntity>> FLOW_CONTROL_PUMP_ENTITY = BLOCK_ENTITIES.register("flow_control_pump",
            () -> BlockEntityType.Builder.of(FlowControlPumpEntity::new, FLOW_CONTROL_PUMP.get()).build(null));
    public static final RegistryObject<BlockEntityType<FlowControlPumpPartEntity>> FLOW_CONTROL_PUMP_PART_ENTITY = BLOCK_ENTITIES.register("flow_control_pump_part",
            () -> BlockEntityType.Builder.of(FlowControlPumpPartEntity::new, FLOW_CONTROL_PUMP_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<FluidPipeAnchorEntity>> PIPE_ANCHOR_ENTITY = BLOCK_ENTITIES.register("pipe_anchor",
            () -> BlockEntityType.Builder.of(FluidPipeAnchorEntity::new, PIPE_ANCHOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<ExhaustPipeAnchorEntity>> PIPE_ANCHOR_EXHAUST_ENTITY = BLOCK_ENTITIES.register("pipe_anchor_exhaust",
            () -> BlockEntityType.Builder.of(ExhaustPipeAnchorEntity::new, PIPE_ANCHOR_EXHAUST.get()).build(null));
    public static final RegistryObject<BlockEntityType<PneumoPipeAnchorEntity>> PIPE_ANCHOR_PNEUMATIC_ENTITY = BLOCK_ENTITIES.register("pipe_anchor_pneumatic",
            () -> BlockEntityType.Builder.of(PneumoPipeAnchorEntity::new, PIPE_ANCHOR_PNEUMATIC.get()).build(null));

    private static boolean registered;

    private FluidValvesRegistration() { }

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
        BLOCK_ENTITIES.register(modBus);
        FlowControlPumpConfig.register();
        modBus.addListener(FluidValvesRegistration::addCreativeItems);
    }

    /** Original machine tab contents; {@code fluid_pump} had {@code creativeTab(null)}. */
    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(FLUID_VALVE_ITEM);
            event.accept(FLUID_SWITCH_ITEM);
            event.accept(FLUID_COUNTER_VALVE_ITEM);
            event.accept(FLOW_CONTROL_PUMP_ITEM);
            event.accept(PIPE_ANCHOR_ITEM);
            event.accept(PIPE_ANCHOR_EXHAUST_ITEM);
            event.accept(PIPE_ANCHOR_PNEUMATIC_ITEM);
        }
    }
}
