package com.hbm.port.block.fluidvalves;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidProvider;
import com.hbm.port.api.fluid.IFluidReceiver;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNode;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Game tests of the eight fluid control blocks. Every test runs on the all-air
 * {@code fluidvalves_layout} template (12 x 4 x 4) and drives the real node space and block
 * entities; all values asserted are the values of the original 1.7.10 classes.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FluidValvesGameTests {
    private static final String TEMPLATE = "fluidvalves_layout";

    private static final BlockPos P1 = new BlockPos(1, 1, 1);
    private static final BlockPos V1 = new BlockPos(2, 1, 1);
    private static final BlockPos R1 = new BlockPos(3, 1, 1);

    /// HELPERS ///

    private static FluidTestContent.ProviderEntity provider(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, FluidRegistration.FLUID_TEST_PROVIDER.get());
        return (FluidTestContent.ProviderEntity) helper.getBlockEntity(pos);
    }

    private static FluidTestContent.ReceiverEntity receiver(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, FluidRegistration.FLUID_TEST_RECEIVER.get());
        return (FluidTestContent.ReceiverEntity) helper.getBlockEntity(pos);
    }

    private static FluidDuctEntity duct(GameTestHelper helper, BlockPos pos, HbmFluid fluid) {
        helper.setBlock(pos, FluidRegistration.FLUID_DUCT.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(pos);
        duct.setFluidType(fluid);
        return duct;
    }

    private static BlockHitResult hit(GameTestHelper helper, BlockPos rel) {
        BlockPos abs = helper.absolutePos(rel);
        return new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
    }

    private static InteractionResult use(GameTestHelper helper, BlockPos rel, Player player, InteractionHand hand) {
        BlockPos abs = helper.absolutePos(rel);
        BlockState state = helper.getLevel().getBlockState(abs);
        return state.use(helper.getLevel(), player, hand, hit(helper, rel));
    }

    private static void giveIdentifier(Player player, HbmFluid fluid) {
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(fluid, HbmFluids.NONE));
    }

    private static void assertEq(GameTestHelper helper, long actual, long expected, String what) {
        if (actual != expected) helper.fail(what + ": expected " + expected + " but was " + actual);
    }

    private static void assertTrue(GameTestHelper helper, boolean condition, String what) {
        if (!condition) helper.fail(what);
    }

    /// REGISTRATION, PROPERTIES, RECIPES ///

    @GameTest(template = TEMPLATE)
    public static void registrationPropertiesAndRecipeSetMatchOriginal(GameTestHelper helper) {
        Object[][] blocks = {
                {"fluid_pump", FluidValvesRegistration.FLUID_PUMP.get(), FluidValvesRegistration.FLUID_PUMP_ITEM.get(), true},
                {"fluid_valve", FluidValvesRegistration.FLUID_VALVE.get(), FluidValvesRegistration.FLUID_VALVE_ITEM.get(), false},
                {"fluid_switch", FluidValvesRegistration.FLUID_SWITCH.get(), FluidValvesRegistration.FLUID_SWITCH_ITEM.get(), false},
                {"fluid_counter_valve", FluidValvesRegistration.FLUID_COUNTER_VALVE.get(), FluidValvesRegistration.FLUID_COUNTER_VALVE_ITEM.get(), false},
                {"flow_control_pump", FluidValvesRegistration.FLOW_CONTROL_PUMP.get(), FluidValvesRegistration.FLOW_CONTROL_PUMP_ITEM.get(), false},
                {"pipe_anchor", FluidValvesRegistration.PIPE_ANCHOR.get(), FluidValvesRegistration.PIPE_ANCHOR_ITEM.get(), true},
                {"pipe_anchor_exhaust", FluidValvesRegistration.PIPE_ANCHOR_EXHAUST.get(), FluidValvesRegistration.PIPE_ANCHOR_EXHAUST_ITEM.get(), true},
                {"pipe_anchor_pneumatic", FluidValvesRegistration.PIPE_ANCHOR_PNEUMATIC.get(), FluidValvesRegistration.PIPE_ANCHOR_PNEUMATIC_ITEM.get(), true},
        };
        BlockPos abs = helper.absolutePos(P1);
        for (Object[] row : blocks) {
            String id = (String) row[0];
            Block block = (Block) row[1];
            assertTrue(helper, ForgeRegistries.BLOCKS.getKey(block).equals(new ResourceLocation(HbmPort.MOD_ID, id)), id + " block id");
            assertTrue(helper, ForgeRegistries.ITEMS.getKey((net.minecraft.world.item.Item) row[2]).equals(new ResourceLocation(HbmPort.MOD_ID, id)), id + " item id");
            BlockState state = block.defaultBlockState();
            assertEq(helper, (long) (state.getDestroySpeed(helper.getLevel(), abs) * 100), 500L, id + " hardness");
            assertEq(helper, (long) (block.getExplosionResistance() * 100), 1000L, id + " resistance");
            assertTrue(helper, state.requiresCorrectToolForDrops(), id + " requires tool");
            assertTrue(helper, state.is(BlockTags.MINEABLE_WITH_PICKAXE), id + " pickaxe tag");
            SoundType sound = state.getSoundType(helper.getLevel(), abs, null);
            if ((Boolean) row[3]) {
                assertTrue(helper, sound.getVolume() == 0.85F && sound.getPitch() == 0.85F, id + " pipe sound volume/pitch");
                assertTrue(helper, sound.getBreakSound() == HbmSounds.get("block.pipePlaced")
                        && sound.getPlaceSound() == HbmSounds.get("block.pipePlaced"), id + " pipe placed sound");
                assertTrue(helper, sound.getStepSound() == SoundType.STONE.getStepSound(), id + " pipe step sound");
            } else {
                assertTrue(helper, sound.getVolume() == 1.0F && sound.getPitch() == 1.0F
                        && sound.getBreakSound() == SoundType.STONE.getBreakSound()
                        && sound.getPlaceSound() == SoundType.STONE.getPlaceSound()
                        && sound.getStepSound() == SoundType.STONE.getStepSound(), id + " stone sound");
            }
        }
        Block part = FluidValvesRegistration.FLOW_CONTROL_PUMP_PART.get();
        assertTrue(helper, ForgeRegistries.BLOCKS.getKey(part).equals(new ResourceLocation(HbmPort.MOD_ID, "flow_control_pump_part")), "part id");
        assertTrue(helper, part.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "part pickaxe tag");
        assertTrue(helper, FluidValvesRegistration.FLOW_CONTROL_PUMP_PART_ENTITY.get() != null
                && FluidValvesRegistration.FLUID_VALVE_ENTITY.get() != null
                && FluidValvesRegistration.PIPE_ANCHOR_PNEUMATIC_ENTITY.get() != null, "block entity types registered");
        assertTrue(helper, !ForgeRegistries.ITEMS.containsKey(new ResourceLocation(HbmPort.MOD_ID, "flow_control_pump_part")), "part has no item");

        helper.succeed();
    }

    private static ItemStack item(String id) {
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
        if (item == null || item == Items.AIR) throw new IllegalStateException("Missing item " + id);
        return new ItemStack(item);
    }

    private static void assertIngredient(GameTestHelper helper, ShapedRecipe recipe, int index, String itemId, String what) {
        Ingredient ingredient = recipe.getIngredients().get(index);
        if (!ingredient.test(item(itemId))) helper.fail(what + ": slot " + index + " does not accept " + itemId);
    }

    @GameTest(template = TEMPLATE)
    public static void recipesMatchOriginalIngredientsAndCounts(GameTestHelper helper) {
        var manager = helper.getLevel().getRecipeManager();
        var access = helper.getLevel().registryAccess();

        // fluid_valve and fluid_switch need fluid_duct_paintable (not in the port); pipe_anchor_exhaust needs
        // an iron pipe item (not in the port); fluid_pump has no recipe in the original.
        for (String absent : new String[] {"fluid_valve", "fluid_switch", "pipe_anchor_exhaust", "fluid_pump"}) {
            assertTrue(helper, manager.byKey(new ResourceLocation("hbm", absent)).isEmpty(), absent + " recipe skipped");
        }

        // fluid_counter_valve: "S","W" -> circuit chip over fluid_switch, count 1
        Recipe<?> counterRecipe = manager.byKey(new ResourceLocation("hbm", "fluid_counter_valve")).orElse(null);
        assertTrue(helper, counterRecipe instanceof ShapedRecipe, "fluid_counter_valve recipe present");
        if (counterRecipe instanceof ShapedRecipe shaped) {
            assertTrue(helper, shaped.getWidth() == 1 && shaped.getHeight() == 2, "counter valve pattern 1x2");
            assertIngredient(helper, shaped, 0, "circuit_chip", "counter valve chip");
            assertIngredient(helper, shaped, 1, "fluid_switch", "counter valve switch");
            ItemStack result = shaped.getResultItem(access);
            assertTrue(helper, result.is(FluidValvesRegistration.FLUID_COUNTER_VALVE_ITEM.get()) && result.getCount() == 1, "counter valve result");
        }

        // flow_control_pump: " G ","SMS"," G " -> graphite, steel shell, motor, steel shell, graphite, count 1
        Recipe<?> pumpRecipe = manager.byKey(new ResourceLocation("hbm", "flow_control_pump")).orElse(null);
        assertTrue(helper, pumpRecipe instanceof ShapedRecipe, "flow_control_pump recipe present");
        if (pumpRecipe instanceof ShapedRecipe shaped) {
            assertTrue(helper, shaped.getWidth() == 3 && shaped.getHeight() == 3, "flow pump pattern 3x3");
            assertIngredient(helper, shaped, 1, "ingot_graphite", "flow pump graphite top");
            assertIngredient(helper, shaped, 3, "shell_steel", "flow pump shell left");
            assertIngredient(helper, shaped, 4, "motor", "flow pump motor");
            assertIngredient(helper, shaped, 5, "shell_steel", "flow pump shell right");
            assertIngredient(helper, shaped, 7, "ingot_graphite", "flow pump graphite bottom");
            ItemStack result = shaped.getResultItem(access);
            assertTrue(helper, result.is(FluidValvesRegistration.FLOW_CONTROL_PUMP_ITEM.get()) && result.getCount() == 1, "flow pump result");
        }

        // pipe_anchor: "P","P","S" -> steel pipes x2 over steel ingot, count 2
        Recipe<?> anchorRecipe = manager.byKey(new ResourceLocation("hbm", "pipe_anchor")).orElse(null);
        assertTrue(helper, anchorRecipe instanceof ShapedRecipe, "pipe_anchor recipe present");
        if (anchorRecipe instanceof ShapedRecipe shaped) {
            assertTrue(helper, shaped.getWidth() == 1 && shaped.getHeight() == 3, "pipe anchor pattern 1x3");
            assertIngredient(helper, shaped, 0, "pipes_steel", "pipe anchor pipe 1");
            assertIngredient(helper, shaped, 1, "pipes_steel", "pipe anchor pipe 2");
            assertIngredient(helper, shaped, 2, "ingot_steel", "pipe anchor steel ingot");
            ItemStack result = shaped.getResultItem(access);
            assertTrue(helper, result.is(FluidValvesRegistration.PIPE_ANCHOR_ITEM.get()) && result.getCount() == 2, "pipe anchor result 2");
        }

        // pipe_anchor_pneumatic: "P","P","S" -> welded copper plate x2 over rubber bar, count 2
        Recipe<?> pneumaticRecipe = manager.byKey(new ResourceLocation("hbm", "pipe_anchor_pneumatic")).orElse(null);
        assertTrue(helper, pneumaticRecipe instanceof ShapedRecipe, "pipe_anchor_pneumatic recipe present");
        if (pneumaticRecipe instanceof ShapedRecipe shaped) {
            assertTrue(helper, shaped.getWidth() == 1 && shaped.getHeight() == 3, "pneumatic anchor pattern 1x3");
            assertIngredient(helper, shaped, 0, "plate_welded_copper", "pneumatic anchor plate 1");
            assertIngredient(helper, shaped, 1, "plate_welded_copper", "pneumatic anchor plate 2");
            assertIngredient(helper, shaped, 2, "ingot_rubber", "pneumatic anchor rubber");
            ItemStack result = shaped.getResultItem(access);
            assertTrue(helper, result.is(FluidValvesRegistration.PIPE_ANCHOR_PNEUMATIC_ITEM.get()) && result.getCount() == 2, "pneumatic anchor result 2");
        }
        helper.succeed();
    }

    /// VALVES ///

    @GameTest(template = TEMPLATE)
    public static void fluidValveTogglesNetworkAndIdentifierBehavior(GameTestHelper helper) {
        FluidNodespace.clearAll();
        var level = helper.getLevel();
        FluidTestContent.ProviderEntity provider = provider(helper, new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(2, 1, 1), FluidValvesRegistration.FLUID_VALVE.get());
        FluidTestContent.ReceiverEntity receiver = receiver(helper, new BlockPos(3, 1, 1));
        provider.tank.setFill(600);
        receiver.tank.setFill(0);
        FluidValveEntity valve = (FluidValveEntity) helper.getBlockEntity(new BlockPos(2, 1, 1));
        Player player = helper.makeMockPlayer();

        assertTrue(helper, !valve.isOpen() && valve.getFluidType() == HbmFluids.NONE && valve.getNode() == null, "valve default closed, NONE, no node");
        giveIdentifier(player, HbmFluids.FLUE);
        InteractionResult idResult = use(helper, new BlockPos(2, 1, 1), player, InteractionHand.MAIN_HAND);
        assertTrue(helper, idResult == InteractionResult.CONSUME && valve.getFluidType() == HbmFluids.FLUE, "identifier sets type");
        assertTrue(helper, !valve.isOpen(), "identifier click does not toggle");

        // closed valve: no node, no transfer
        valve.tick(level);
        FluidNodespace.tick(level);
        assertEq(helper, provider.tank.getFill(), 600, "closed valve blocks provider");
        assertEq(helper, receiver.tank.getFill(), 0, "closed valve blocks receiver");

        // open with empty hand
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        InteractionResult openResult = use(helper, new BlockPos(2, 1, 1), player, InteractionHand.MAIN_HAND);
        assertTrue(helper, openResult == InteractionResult.CONSUME && valve.isOpen(), "right click opens valve");
        valve.tick(level);
        assertTrue(helper, valve.getNode() != null, "open valve creates node on tick");
        FluidNodespace.tick(level);
        assertEq(helper, provider.tank.getFill(), 0, "open valve provider drained");
        assertEq(helper, receiver.tank.getFill(), 600, "open valve receiver filled");

        // close again: updateState destroys the node immediately, fluid stops
        InteractionResult closeResult = use(helper, new BlockPos(2, 1, 1), player, InteractionHand.MAIN_HAND);
        assertTrue(helper, closeResult == InteractionResult.CONSUME && !valve.isOpen() && valve.getNode() == null, "closing destroys node");
        provider.tank.setFill(300);
        valve.tick(level);
        FluidNodespace.tick(level);
        assertEq(helper, provider.tank.getFill(), 300, "re-closed valve blocks provider");
        assertEq(helper, receiver.tank.getFill(), 600, "re-closed valve blocks receiver");

        // sneaking without identifier does nothing
        player.setShiftKeyDown(true);
        InteractionResult sneakResult = use(helper, new BlockPos(2, 1, 1), player, InteractionHand.MAIN_HAND);
        assertTrue(helper, sneakResult == InteractionResult.PASS && !valve.isOpen(), "sneak click does nothing");
        player.setShiftKeyDown(false);

        // same-type identifier click falls through to the toggle, like the original handleActivation == false
        giveIdentifier(player, HbmFluids.FLUE);
        InteractionResult sameTypeResult = use(helper, new BlockPos(2, 1, 1), player, InteractionHand.MAIN_HAND);
        assertTrue(helper, sameTypeResult == InteractionResult.CONSUME && valve.isOpen(), "same-type identifier falls through to toggle");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void redstoneFluidValveFollowsRedstoneSignal(GameTestHelper helper) {
        FluidNodespace.clearAll();
        var level = helper.getLevel();
        FluidTestContent.ProviderEntity provider = provider(helper, new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(2, 1, 1), FluidValvesRegistration.FLUID_SWITCH.get());
        FluidTestContent.ReceiverEntity receiver = receiver(helper, new BlockPos(3, 1, 1));
        FluidValveEntity valve = (FluidValveEntity) helper.getBlockEntity(new BlockPos(2, 1, 1));
        valve.setFluidType(HbmFluids.FLUE);
        provider.tank.setFill(600);

        // placement next to a powered block starts open (getStateForPlacement)
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.REDSTONE_BLOCK);
        Player player = helper.makeMockPlayer();
        BlockHitResult placementHit = hit(helper, new BlockPos(2, 1, 1));
        BlockState placementState = FluidValvesRegistration.FLUID_SWITCH.get().getStateForPlacement(
                new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(Blocks.REDSTONE_BLOCK.asItem()), placementHit));
        assertTrue(helper, placementState != null && placementState.getValue(FluidValves.OPEN), "powered placement state open");
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);

        // powered by a redstone block above the switch
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.REDSTONE_BLOCK);
        assertTrue(helper, level.getBlockState(helper.absolutePos(new BlockPos(2, 1, 1))).getValue(FluidValves.OPEN), "neighbor change opens switch");
        valve.tick(level);
        FluidNodespace.tick(level);
        assertEq(helper, receiver.tank.getFill(), 600, "powered switch transfers fluid");

        // power removed: closes and disconnects
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.AIR);
        assertTrue(helper, !level.getBlockState(helper.absolutePos(new BlockPos(2, 1, 1))).getValue(FluidValves.OPEN) && valve.getNode() == null, "power loss closes switch and destroys node");
        provider.tank.setFill(300);
        valve.tick(level);
        FluidNodespace.tick(level);
        assertEq(helper, provider.tank.getFill(), 300, "unpowered switch blocks provider");
        assertEq(helper, receiver.tank.getFill(), 600, "unpowered switch blocks receiver");

        // right click never toggles a redstone switch
        InteractionResult click = use(helper, new BlockPos(2, 1, 1), player, InteractionHand.MAIN_HAND);
        assertTrue(helper, click == InteractionResult.PASS && !valve.isOpen(), "right click does not toggle redstone switch");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void counterValveCountsOncePerTickAndCommitsOnClose(GameTestHelper helper) {
        FluidNodespace.clearAll();
        var level = helper.getLevel();
        FluidTestContent.ProviderEntity provider = provider(helper, new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(2, 1, 1), FluidValvesRegistration.FLUID_COUNTER_VALVE.get());
        FluidTestContent.ReceiverEntity receiver = receiver(helper, new BlockPos(3, 1, 1));
        FluidCounterValveEntity valve = (FluidCounterValveEntity) helper.getBlockEntity(new BlockPos(2, 1, 1));
        Player player = helper.makeMockPlayer();
        giveIdentifier(player, HbmFluids.FLUE);
        use(helper, new BlockPos(2, 1, 1), player, InteractionHand.MAIN_HAND);
        assertTrue(helper, valve.getFluidType() == HbmFluids.FLUE, "counter identifier sets type");
        assertTrue(helper, !valve.isOpen() && valve.getState() == 0, "counter starts closed");

        // port-only plain right-click toggle calls setState(1)
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        InteractionResult toggle = use(helper, new BlockPos(2, 1, 1), player, InteractionHand.MAIN_HAND);
        assertTrue(helper, toggle == InteractionResult.CONSUME && valve.isOpen() && valve.getState() == 1, "plain right click toggles counter valve open");

        provider.tank.setFill(600);
        valve.tick(level);
        FluidNodespace.tick(level);
        assertEq(helper, receiver.tank.getFill(), 600, "counter valve transfers while open");
        FluidNode node = valve.getNode();
        assertTrue(helper, node != null && node.net != null, "counter valve node has net");
        assertEq(helper, node.net.fluidTracker, 600, "net fluidTracker is 600");
        // pending counter is visible but not yet committed; updateCounter commits exactly once per game tick
        assertEq(helper, valve.getCounter(), 0, "counter not yet committed");
        assertEq(helper, valve.getCurrentCounter(), 600, "pending counter includes fluidTracker");
        valve.tick(level);
        assertEq(helper, valve.getCounter(), 600, "counter committed after tick");
        valve.tick(level);
        assertEq(helper, valve.getCounter(), 600, "second tick in same world tick does not double count");

        // reset then close with a pending update: updateState commits before disconnecting
        valve.resetCounter();
        assertEq(helper, valve.getCounter(), 0, "reset zeroes counter");
        provider.tank.setFill(250);
        // force a pending update by simulating the next world tick's tracker: same game time cannot accumulate twice,
        // so use the node's tracker directly through a fresh valve phase below; here closing still disconnects.
        valve.setState(0);
        assertTrue(helper, !valve.isOpen() && valve.getNode() == null, "setState(0) closes and destroys node");
        valve.tick(level);
        FluidNodespace.tick(level);
        assertEq(helper, provider.tank.getFill(), 250, "closed counter valve blocks provider");
        assertEq(helper, receiver.tank.getFill(), 600, "closed counter valve blocks receiver");

        // NBT keys and client clamp
        CompoundTag tag = valve.saveWithoutMetadata();
        assertEq(helper, tag.getInt("type"), HbmFluids.FLUE.getId(), "counter NBT type");
        assertEq(helper, tag.getLong("counter"), 0L, "counter NBT counter");
        CompoundTag synced = new CompoundTag();
        synced.putInt("type", HbmFluids.FLUE.getId());
        synced.putLong("counter", -5L);
        valve.handleUpdateTag(synced);
        assertEq(helper, valve.getCounter(), 0L, "client deserialize clamps negative counter");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void counterValveCommitsPendingTrackerWhenClosed(GameTestHelper helper) {
        FluidNodespace.clearAll();
        var level = helper.getLevel();
        FluidTestContent.ProviderEntity provider = provider(helper, new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(2, 1, 1), FluidValvesRegistration.FLUID_COUNTER_VALVE.get());
        FluidTestContent.ReceiverEntity receiver = receiver(helper, new BlockPos(3, 1, 1));
        FluidCounterValveEntity valve = (FluidCounterValveEntity) helper.getBlockEntity(new BlockPos(2, 1, 1));
        valve.setFluidType(HbmFluids.FLUE);
        valve.setState(1);
        valve.tick(level); // creates node, no net yet so no counter update
        provider.tank.setFill(420);
        // Use the real server tick order once: node exists, then nodespace transfers, then no entity tick -> pending.
        FluidNodespace.tick(level);
        assertEq(helper, receiver.tank.getFill(), 420, "transfer before close");
        assertEq(helper, valve.getCounter(), 0, "no commit yet");
        assertEq(helper, valve.getCurrentCounter(), 420, "pending via getCurrentCounter");
        valve.setState(0); // updateState -> updateCounter() += node.net.fluidTracker -> destroy node
        assertEq(helper, valve.getCounter(), 420, "closing commits pending tracker");
        assertEq(helper, valve.getCurrentCounter(), 420, "no pending tracker after close");
        assertTrue(helper, valve.getNode() == null, "node destroyed on close");
        helper.succeed();
    }

    /// FLUID PUMP ///

    @GameTest(template = TEMPLATE)
    public static void fluidPumpExactValuesBufferAndRedstone(GameTestHelper helper) {
        FluidNodespace.clearAll();
        var level = helper.getLevel();
        FluidTestContent.ProviderEntity provider = provider(helper, new BlockPos(0, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), FluidValvesRegistration.FLUID_PUMP.get().defaultBlockState()
                .setValue(FluidPumpBlock.FACING, Direction.EAST));
        FluidTestContent.ReceiverEntity receiver = receiver(helper, new BlockPos(2, 1, 1));
        FluidPumpEntity pump = (FluidPumpEntity) helper.getBlockEntity(new BlockPos(1, 1, 1));

        assertEq(helper, pump.bufferSize, 100, "bufferSize default 100");
        assertEq(helper, pump.tank.getMaxFill(), 100, "tank capacity 100");
        assertTrue(helper, pump.priority == ConnectionPriority.NORMAL && !pump.redstone, "priority NORMAL, redstone false");
        assertTrue(helper, pump.getProviderSpeed(HbmFluids.FLUE, 0) == 1_000_000_000L
                && pump.getReceiverSpeed(HbmFluids.FLUE, 0) == 1_000_000_000L, "speeds 1e9");
        pump.tank.setTankType(HbmFluids.FLUE);
        assertTrue(helper, pump.canConnect(HbmFluids.FLUE, Direction.EAST) && pump.canConnect(HbmFluids.FLUE, Direction.WEST)
                && pump.canConnect(HbmFluids.FLUE, null), "pump connects on facing axis and self");
        assertTrue(helper, !pump.canConnect(HbmFluids.FLUE, Direction.UP) && !pump.canConnect(HbmFluids.WATER, Direction.EAST), "pump rejects other sides/fluids");

        // phase 1: receiver full so only the pump buffer consumes; pump fills to 100 from the 600 provider
        receiver.tank.setFill(1000);
        provider.tank.setFill(600);
        pump.tick(level);
        FluidNodespace.tick(level);
        assertEq(helper, provider.tank.getFill(), 500, "pump pulls its 100 buffer");
        assertEq(helper, pump.tank.getFill(), 100, "pump tank full");
        assertEq(helper, receiver.tank.getFill(), 1000, "full receiver untouched");
        // phase 2: receiver drained; provider (500) + pump (100) fill it with exactly 600
        receiver.tank.setFill(0);
        FluidNodespace.tick(level);
        assertEq(helper, provider.tank.getFill(), 0, "provider drained");
        assertEq(helper, pump.tank.getFill(), 0, "pump buffer drained");
        assertEq(helper, receiver.tank.getFill(), 600, "receiver got 600");

        // redstone zeroes the pump's own speeds, but its node still bridges the net, so the provider
        // still feeds the receiver directly (the original TilePort behaviour); the pump tank stays empty
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.REDSTONE_BLOCK);
        pump.tick(level);
        assertTrue(helper, pump.redstone, "redstone detected");
        assertEq(helper, pump.getProviderSpeed(HbmFluids.FLUE, 0), 0, "redstone provider speed 0");
        assertEq(helper, pump.getReceiverSpeed(HbmFluids.FLUE, 0), 0, "redstone receiver speed 0");
        provider.tank.setFill(200);
        receiver.tank.setFill(0);
        pump.tank.setFill(0);
        FluidNodespace.tick(level);
        assertEq(helper, provider.tank.getFill(), 0, "powered pump still bridges provider to receiver");
        assertEq(helper, receiver.tank.getFill(), 200, "receiver fed directly through the pump node");
        assertEq(helper, pump.tank.getFill(), 0, "powered pump tank takes nothing");
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);
        pump.tick(level);
        assertTrue(helper, !pump.redstone, "redstone cleared");
        provider.tank.setFill(150);
        pump.tank.setFill(100);
        receiver.tank.setFill(0);
        FluidNodespace.tick(level);
        assertEq(helper, receiver.tank.getFill(), 250, "provider 150 + pump buffer 100 fill receiver after redstone removed");
        assertEq(helper, provider.tank.getFill(), 0, "provider drained after redstone removed");
        assertEq(helper, pump.tank.getFill(), 0, "pump buffer drained after redstone removed");

        // control packet: original clamps and enum behaviour
        CompoundTag control = new CompoundTag();
        control.putInt("capacity", 20_000);
        control.putByte("pressure", (byte) 9);
        control.putByte("priority", (byte) 4);
        pump.receiveControl(control);
        assertEq(helper, pump.bufferSize, 10_000, "capacity clamped to 10000");
        assertEq(helper, pump.tank.getPressure(), 5, "pressure clamped to 5");
        assertTrue(helper, pump.priority == ConnectionPriority.HIGHEST, "priority HIGHEST");
        CompoundTag control2 = new CompoundTag();
        control2.putInt("capacity", -5);
        control2.putByte("priority", (byte) -1);
        pump.receiveControl(control2);
        assertEq(helper, pump.bufferSize, 0, "capacity clamped to 0");
        assertTrue(helper, pump.priority == ConnectionPriority.LOW, "negative priority uses abs(index % length) = LOW");
        assertEq(helper, pump.tank.getPressure(), 5, "missing pressure key keeps 5");

        // bufferMismatch: lowering the capacity below the buffered fill keeps max at the fill (original quirk)
        pump.bufferSize = 50;
        pump.tank.changeTankSize(100);
        pump.tank.setFill(100);
        assertTrue(helper, pump.tank.getMaxFill() == 100 && pump.bufferMismatch(), "buffer mismatch true");
        pump.tick(level);
        assertEq(helper, pump.tank.getMaxFill(), 100, "changeTankSize uses max(fill, capacity) = fill");
        assertTrue(helper, pump.bufferMismatch(), "mismatch persists while fill exceeds capacity");
        assertEq(helper, pump.getReceiverSpeed(HbmFluids.FLUE, 0), 0, "mismatch zeroes receiver speed");
        assertEq(helper, pump.getProviderSpeed(HbmFluids.FLUE, 0), 1_000_000_000L, "mismatch keeps provider speed");

        CompoundTag saved = pump.saveWithoutMetadata();
        assertTrue(helper, saved.contains("t_type") && saved.contains("t") && saved.contains("t_max") && saved.contains("t_p")
                && saved.contains("buffer") && saved.contains("p"), "original NBT keys");
        helper.succeed();
    }

    /// FLOW CONTROL PUMP ///

    @GameTest(template = TEMPLATE)
    public static void flowControlPumpStructurePortsAndUnidirectionalFlow(GameTestHelper helper) {
        FluidNodespace.clearAll();
        var level = helper.getLevel();
        BlockPos coreRel = new BlockPos(3, 1, 1);
        FluidTestContent.ProviderEntity provider = provider(helper, new BlockPos(0, 1, 1));
        FluidDuctEntity inDuct = duct(helper, new BlockPos(1, 1, 1), HbmFluids.FLUE);
        BlockState coreState = FluidValvesRegistration.FLOW_CONTROL_PUMP.get().defaultBlockState()
                .setValue(FlowControlPumpBlock.FACING, Direction.EAST);
        helper.setBlock(coreRel, coreState);
        BlockPos coreAbs = helper.absolutePos(coreRel);
        FluidValvesRegistration.FLOW_CONTROL_PUMP.get().setPlacedBy(level, coreAbs, coreState, null, ItemStack.EMPTY);
        FluidDuctEntity outDuct = duct(helper, new BlockPos(5, 1, 1), HbmFluids.FLUE);
        FluidTestContent.ReceiverEntity receiver = receiver(helper, new BlockPos(6, 1, 1));
        FlowControlPumpEntity pump = (FlowControlPumpEntity) helper.getBlockEntity(coreRel);

        // 3 x 1 x 1 structure: invisible full-cube part cells at core +- facing
        BlockState outState = level.getBlockState(helper.absolutePos(new BlockPos(4, 1, 1)));
        BlockState inState = level.getBlockState(helper.absolutePos(new BlockPos(2, 1, 1)));
        assertTrue(helper, outState.is(FluidValvesRegistration.FLOW_CONTROL_PUMP_PART.get()) && outState.getValue(FlowControlPumpPartBlock.OUT)
                && outState.getValue(FlowControlPumpPartBlock.FACING) == Direction.EAST, "out part state");
        assertTrue(helper, inState.is(FluidValvesRegistration.FLOW_CONTROL_PUMP_PART.get()) && !inState.getValue(FlowControlPumpPartBlock.OUT), "in part state");
        assertTrue(helper, outState.getRenderShape() == RenderShape.INVISIBLE && inState.getRenderShape() == RenderShape.INVISIBLE, "parts invisible");
        assertTrue(helper, helper.getBlockEntity(new BlockPos(4, 1, 1)) instanceof FlowControlPumpPartEntity
                && helper.getBlockEntity(new BlockPos(2, 1, 1)) instanceof FlowControlPumpPartEntity, "part entities");
        FlowControlPumpPartEntity outPart = (FlowControlPumpPartEntity) helper.getBlockEntity(new BlockPos(4, 1, 1));
        FlowControlPumpPartEntity inPart = (FlowControlPumpPartEntity) helper.getBlockEntity(new BlockPos(2, 1, 1));
        assertTrue(helper, outPart.getFluidCore() == pump.outView && inPart.getFluidCore() == pump.inView, "part proxies expose role views");
        assertTrue(helper, pump.outPortPos().equals(helper.absolutePos(new BlockPos(4, 1, 1)))
                && pump.inPortPos().equals(helper.absolutePos(new BlockPos(2, 1, 1))), "out/in port positions");

        // exact defaults
        assertEq(helper, pump.bufferSize, 100, "pump bufferSize 100");
        assertEq(helper, pump.tank.getMaxFill(), 100, "pump tank 100");
        assertTrue(helper, pump.priority == ConnectionPriority.NORMAL && !pump.redstone && pump.bottomRail && !pump.topRail, "pump defaults");
        assertTrue(helper, HbmFluids.NONE == pump.tank.getTankType(), "pump tank starts NONE");

        // role isolation: in view is receiver-only, out view is provider-only, both type- and side-gated
        assertTrue(helper, !(pump.inView instanceof IFluidProvider) && !(pump.outView instanceof IFluidReceiver), "views are role-limited");
        pump.tank.setTankType(HbmFluids.FLUE);
        assertTrue(helper, pump.inView.canConnect(HbmFluids.FLUE, Direction.WEST) && !pump.inView.canConnect(HbmFluids.FLUE, Direction.EAST)
                && !pump.inView.canConnect(HbmFluids.WATER, Direction.WEST), "in view gating");
        assertTrue(helper, pump.outView.canConnect(HbmFluids.FLUE, Direction.EAST) && !pump.outView.canConnect(HbmFluids.FLUE, Direction.WEST)
                && !pump.outView.canConnect(HbmFluids.WATER, Direction.EAST), "out view gating");
        assertEq(helper, pump.inView.getReceiverSpeed(HbmFluids.FLUE, 0), 1_000_000_000L, "in view speed 1e9");
        assertEq(helper, pump.outView.getProviderSpeed(HbmFluids.FLUE, 0), 1_000_000_000L, "out view speed 1e9");

        // three ticks: exactly 3 x 100 mB leave the provider; receiver + pump tank hold those 300
        provider.tank.setFill(600);
        receiver.tank.setFill(0);
        inDuct.tick(level);
        outDuct.tick(level);
        for (int i = 0; i < 3; i++) {
            FluidNodespace.tick(level);
            pump.tick();
        }
        assertEq(helper, provider.tank.getFill(), 300, "provider lost 300 mB over 3 ticks");
        assertEq(helper, receiver.tank.getFill() + pump.tank.getFill(), 300, "receiver + tank hold 300 mB");
        assertTrue(helper, receiver.tank.getFill() > 0, "fluid reached the receiver");

        // useUpFluid sets isWorking, tick resets it after the sync
        pump.tank.setFill(50);
        pump.isWorking = false;
        pump.useUpFluid(HbmFluids.FLUE, 0, 20);
        assertEq(helper, pump.tank.getFill(), 30, "useUpFluid drains matching tank");
        assertTrue(helper, pump.isWorking, "useUpFluid marks working");
        pump.isWorking = false;
        pump.useUpFluid(HbmFluids.WATER, 0, 20);
        assertTrue(helper, !pump.isWorking && pump.tank.getFill() == 30, "wrong fluid ignored");
        pump.useUpFluid(HbmFluids.FLUE, 0, 0);
        assertTrue(helper, !pump.isWorking, "zero amount ignored");
        pump.isWorking = true;
        pump.tick();
        assertTrue(helper, !pump.isWorking, "server tick resets isWorking");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void flowControlPumpThrottleControlAndRedstone(GameTestHelper helper) {
        FluidNodespace.clearAll();
        var level = helper.getLevel();
        BlockPos coreRel = new BlockPos(3, 1, 1);
        FluidTestContent.ProviderEntity provider = provider(helper, new BlockPos(0, 1, 1));
        FluidDuctEntity inDuct = duct(helper, new BlockPos(1, 1, 1), HbmFluids.FLUE);
        BlockState coreState = FluidValvesRegistration.FLOW_CONTROL_PUMP.get().defaultBlockState()
                .setValue(FlowControlPumpBlock.FACING, Direction.EAST);
        helper.setBlock(coreRel, coreState);
        BlockPos coreAbs = helper.absolutePos(coreRel);
        FluidValvesRegistration.FLOW_CONTROL_PUMP.get().setPlacedBy(level, coreAbs, coreState, null, ItemStack.EMPTY);
        FluidDuctEntity outDuct = duct(helper, new BlockPos(5, 1, 1), HbmFluids.FLUE);
        FluidTestContent.ReceiverEntity receiver = receiver(helper, new BlockPos(6, 1, 1));
        FlowControlPumpEntity pump = (FlowControlPumpEntity) helper.getBlockEntity(coreRel);

        // the fluid identifier sets the tank type; GUI open is client-only and the chat message is server-only
        Player player = helper.makeMockPlayer();
        giveIdentifier(player, HbmFluids.FLUE);
        InteractionResult idResult = use(helper, coreRel, player, InteractionHand.MAIN_HAND);
        assertTrue(helper, idResult == InteractionResult.CONSUME && pump.tank.getTankType() == HbmFluids.FLUE, "identifier on core sets tank type");
        // identifier on the out part also reaches the core
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.NONE));
        InteractionResult partIdResult = use(helper, new BlockPos(4, 1, 1), player, InteractionHand.MAIN_HAND);
        assertTrue(helper, partIdResult == InteractionResult.CONSUME && pump.tank.getTankType() == HbmFluids.WATER, "identifier on part sets tank type");
        pump.tank.setTankType(HbmFluids.FLUE);

        // control packet: capacity 0..10000, pressure 0..5 voids fill, priority wraps with abs(index % 5)
        pump.tank.setFill(40);
        CompoundTag control = new CompoundTag();
        control.putInt("capacity", 20_000);
        control.putByte("pressure", (byte) 9);
        control.putByte("priority", (byte) 4);
        pump.receiveControl(control);
        assertEq(helper, pump.bufferSize, 10_000, "capacity clamped to 10000");
        assertEq(helper, pump.tank.getPressure(), 5, "pressure clamped to 5");
        assertEq(helper, pump.tank.getFill(), 0, "pressure change voids the tank");
        assertTrue(helper, pump.priority == ConnectionPriority.HIGHEST, "priority HIGHEST");
        CompoundTag control2 = new CompoundTag();
        control2.putInt("capacity", -7);
        control2.putByte("pressure", (byte) -1);
        control2.putByte("priority", (byte) -1);
        pump.receiveControl(control2);
        assertEq(helper, pump.bufferSize, 0, "capacity clamped to 0");
        assertEq(helper, pump.tank.getPressure(), 0, "negative pressure clamps to 0");
        assertTrue(helper, pump.priority == ConnectionPriority.LOW, "negative priority -> LOW");
        CompoundTag onlyCapacity = new CompoundTag();
        onlyCapacity.putInt("capacity", 40);
        pump.tank.withPressure(0);
        pump.receiveControl(onlyCapacity);
        assertEq(helper, pump.bufferSize, 40, "only capacity changed");
        assertTrue(helper, pump.tank.getPressure() == 0 && pump.priority == ConnectionPriority.LOW, "missing keys keep pressure and priority");
        pump.priority = ConnectionPriority.NORMAL;
        pump.tick();
        assertEq(helper, pump.tank.getMaxFill(), 40, "tick resizes tank to bufferSize");
        assertTrue(helper, !pump.bufferMismatch(), "mismatch cleared");

        // throughput = bufferSize per tick: after 5 ticks the provider lost 5 x 40 and receiver + tank hold 200
        provider.tank.setFill(600);
        receiver.tank.setFill(0);
        pump.tank.setFill(0);
        inDuct.tick(level);
        outDuct.tick(level);
        for (int i = 0; i < 5; i++) {
            FluidNodespace.tick(level);
            pump.tick();
        }
        assertEq(helper, provider.tank.getFill(), 400, "throttled pump consumes 40 mB/t");
        assertEq(helper, receiver.tank.getFill() + pump.tank.getFill(), 200, "throttled output + buffer = 200 mB");

        // redstone anywhere on the three cells disables both speeds
        helper.setBlock(new BlockPos(4, 2, 1), Blocks.REDSTONE_BLOCK);
        pump.tick();
        assertTrue(helper, pump.redstone, "redstone at end cell detected");
        assertEq(helper, pump.getReceiverSpeed(HbmFluids.FLUE, 0), 0, "redstone receiver speed 0");
        assertEq(helper, pump.getProviderSpeed(HbmFluids.FLUE, 0), 0, "redstone provider speed 0");
        provider.tank.setFill(100);
        receiver.tank.setFill(0);
        pump.tank.setFill(0);
        FluidNodespace.tick(level);
        assertEq(helper, provider.tank.getFill(), 100, "redstone blocks throttle input");
        assertEq(helper, receiver.tank.getFill(), 0, "redstone blocks throttle output");
        helper.setBlock(new BlockPos(4, 2, 1), Blocks.AIR);
        pump.tick();
        assertTrue(helper, !pump.redstone && pump.getProviderSpeed(HbmFluids.FLUE, 0) == 1_000_000_000L, "redstone cleared");

        // rotor constants of the original client animation (the animation itself runs only on the client)
        assertTrue(helper, FlowControlPumpEntity.ROTOR_ACCELERATION == 1F && FlowControlPumpEntity.MAX_ROTOR_SPEED == 30F, "rotor constants");
        assertEq(helper, pump.tank.getMaxFill(), 40, "tank capacity stays 40");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void flowControlPumpDismantlesFromCoreOrPart(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos coreRel = new BlockPos(4, 1, 2);
        BlockState coreState = FluidValvesRegistration.FLOW_CONTROL_PUMP.get().defaultBlockState()
                .setValue(FlowControlPumpBlock.FACING, Direction.NORTH);
        helper.setBlock(coreRel, coreState);
        BlockPos coreAbs = helper.absolutePos(coreRel);
        FluidValvesRegistration.FLOW_CONTROL_PUMP.get().setPlacedBy(level, coreAbs, coreState, null, ItemStack.EMPTY);
        BlockPos northAbs = helper.absolutePos(coreRel.north());
        BlockPos southAbs = helper.absolutePos(coreRel.south());
        assertTrue(helper, level.getBlockState(northAbs).is(FluidValvesRegistration.FLOW_CONTROL_PUMP_PART.get())
                && level.getBlockState(northAbs).getValue(FlowControlPumpPartBlock.OUT), "north part is OUT");
        assertTrue(helper, level.getBlockState(southAbs).is(FluidValvesRegistration.FLOW_CONTROL_PUMP_PART.get())
                && !level.getBlockState(southAbs).getValue(FlowControlPumpPartBlock.OUT), "south part is IN");

        // breaking a part removes the sibling and drops the pump core item
        level.removeBlock(northAbs, false);
        assertTrue(helper, level.getBlockState(northAbs).isAir() && level.getBlockState(southAbs).isAir()
                && level.getBlockState(coreAbs).isAir(), "breaking a part dismantles the whole pump");

        // build again and break the core: both parts disappear
        helper.setBlock(coreRel, coreState);
        FluidValvesRegistration.FLOW_CONTROL_PUMP.get().setPlacedBy(level, coreAbs, coreState, null, ItemStack.EMPTY);
        level.removeBlock(coreAbs, false);
        assertTrue(helper, level.getBlockState(northAbs).isAir() && level.getBlockState(southAbs).isAir(), "breaking the core removes both parts");
        helper.succeed();
    }

    /// PIPE ANCHORS ///

    @GameTest(template = TEMPLATE)
    public static void pipeAnchorShapesPlacementAndLinkedFlow(GameTestHelper helper) {
        FluidNodespace.clearAll();
        var level = helper.getLevel();
        Player player = helper.makeMockPlayer();

        // placement uses the clicked face and the shape is the original 4..12 px box extended to the opposite side
        for (Direction face : Direction.values()) {
            BlockPos target = helper.absolutePos(new BlockPos(1, 2, 1));
            BlockHitResult faceHit = new BlockHitResult(Vec3.atCenterOf(target), face, target, false);
            BlockState placed = FluidValvesRegistration.PIPE_ANCHOR.get().getStateForPlacement(
                    new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(FluidValvesRegistration.PIPE_ANCHOR_ITEM.get()), faceHit));
            assertTrue(helper, placed != null && placed.getValue(PipeAnchorBlock.FACING) == face, "anchor faces clicked side " + face);
            VoxelShape shape = FluidValvesRegistration.PIPE_ANCHOR.get().getShape(placed, level, target, CollisionContext.empty());
            Direction dir = face.getOpposite();
            double minX = dir == Direction.WEST ? 0.0D : 0.25D, maxX = dir == Direction.EAST ? 1.0D : 0.75D;
            double minY = dir == Direction.DOWN ? 0.0D : 0.25D, maxY = dir == Direction.UP ? 1.0D : 0.75D;
            double minZ = dir == Direction.NORTH ? 0.0D : 0.25D, maxZ = dir == Direction.SOUTH ? 1.0D : 0.75D;
            VoxelShape expected = net.minecraft.world.phys.shapes.Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
            AABB a = shape.bounds(), b = expected.bounds();
            assertTrue(helper, Math.abs(a.minX - b.minX) < 1e-6 && Math.abs(a.maxX - b.maxX) < 1e-6
                    && Math.abs(a.minY - b.minY) < 1e-6 && Math.abs(a.maxY - b.maxY) < 1e-6
                    && Math.abs(a.minZ - b.minZ) < 1e-6 && Math.abs(a.maxZ - b.maxZ) < 1e-6, "anchor shape " + face);
        }

        // flow through two linked anchors: provider below A, receiver below B
        FluidTestContent.ProviderEntity provider = provider(helper, new BlockPos(1, 1, 1));
        FluidTestContent.ReceiverEntity receiver = receiver(helper, new BlockPos(5, 1, 1));
        BlockState up = FluidValvesRegistration.PIPE_ANCHOR.get().defaultBlockState().setValue(PipeAnchorBlock.FACING, Direction.UP);
        helper.setBlock(new BlockPos(1, 2, 1), up);
        helper.setBlock(new BlockPos(5, 2, 1), up);
        FluidPipeAnchorEntity a = (FluidPipeAnchorEntity) helper.getBlockEntity(new BlockPos(1, 2, 1));
        FluidPipeAnchorEntity b = (FluidPipeAnchorEntity) helper.getBlockEntity(new BlockPos(5, 2, 1));
        assertTrue(helper, a.getAttachmentDirection() == Direction.DOWN && a.networkType() == PipeAnchorEntity.NetworkType.FLUID, "anchor attachment DOWN");
        assertTrue(helper, a.canConnect(HbmFluids.NONE, Direction.DOWN) && !a.canConnect(HbmFluids.NONE, Direction.UP), "anchor canConnect side gate");
        giveIdentifier(player, HbmFluids.FLUE);
        assertTrue(helper, use(helper, new BlockPos(1, 2, 1), player, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME && a.getFluidType() == HbmFluids.FLUE, "anchor identifier A");
        assertTrue(helper, use(helper, new BlockPos(5, 2, 1), player, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME && b.getFluidType() == HbmFluids.FLUE, "anchor identifier B");
        assertEq(helper, PipeAnchorLinker.link(a, b), 0, "anchors link within 10 m");
        assertTrue(helper, a.getConnected().size() == 1 && b.getConnected().size() == 1, "both anchors record the link");
        provider.tank.setFill(500);
        a.tick(level);
        b.tick(level);
        FluidNodespace.tick(level);
        assertTrue(helper, a.getNode() != null && b.getNode() != null && a.getNode().net != null && a.getNode().net == b.getNode().net, "linked anchors share one net");
        assertEq(helper, receiver.tank.getFill(), 500, "fluid crosses linked anchors");
        assertEq(helper, provider.tank.getFill(), 0, "provider drained through anchors");

        // NBT keys conCount/con0 and type
        CompoundTag saved = a.saveWithoutMetadata();
        assertEq(helper, saved.getInt("conCount"), 1, "anchor NBT conCount");
        int[] con0 = saved.getIntArray("con0");
        assertTrue(helper, con0.length == 3 && con0[0] == b.getBlockPos().getX() && con0[1] == b.getBlockPos().getY() && con0[2] == b.getBlockPos().getZ(), "anchor NBT con0");
        assertEq(helper, saved.getInt("type"), HbmFluids.FLUE.getId(), "anchor NBT type");

        // removing B disconnects A: A forgets the link and its node, flow stops
        level.removeBlock(b.getBlockPos(), false);
        assertTrue(helper, a.getConnected().isEmpty() && a.getNode() == null, "removing peer clears link and destroys node");
        provider.tank.setFill(200);
        receiver.tank.setFill(0);
        a.tick(level);
        FluidNodespace.tick(level);
        assertEq(helper, receiver.tank.getFill(), 0, "unlinked anchor A transfers nothing");
        assertEq(helper, provider.tank.getFill(), 200, "provider untouched after unlink");

        // exhaust and pneumatic anchors ignore the fluid identifier
        helper.setBlock(new BlockPos(8, 2, 1), FluidValvesRegistration.PIPE_ANCHOR_EXHAUST.get());
        helper.setBlock(new BlockPos(9, 2, 1), FluidValvesRegistration.PIPE_ANCHOR_PNEUMATIC.get());
        assertTrue(helper, use(helper, new BlockPos(8, 2, 1), player, InteractionHand.MAIN_HAND) == InteractionResult.PASS, "exhaust anchor ignores identifier");
        assertTrue(helper, use(helper, new BlockPos(9, 2, 1), player, InteractionHand.MAIN_HAND) == InteractionResult.PASS, "pneumatic anchor ignores identifier");

        // item tooltip: the two original unconditional lines
        List<Component> tooltip = new java.util.ArrayList<>();
        FluidValvesRegistration.PIPE_ANCHOR_ITEM.get().appendHoverText(new ItemStack(FluidValvesRegistration.PIPE_ANCHOR_ITEM.get()),
                level, tooltip, net.minecraft.world.item.TooltipFlag.NORMAL);
        assertTrue(helper, tooltip.stream().anyMatch(c -> c.getString().equals("Connection Type: Single")), "anchor tooltip type");
        assertTrue(helper, tooltip.stream().anyMatch(c -> c.getString().equals("Connection Range: 10m")), "anchor tooltip range");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pipeAnchorLinkRulesMatchWrench(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.setBlock(new BlockPos(1, 1, 1), FluidValvesRegistration.PIPE_ANCHOR.get());
        helper.setBlock(new BlockPos(3, 1, 1), FluidValvesRegistration.PIPE_ANCHOR.get());
        helper.setBlock(new BlockPos(11, 1, 3), FluidValvesRegistration.PIPE_ANCHOR.get());
        helper.setBlock(new BlockPos(6, 1, 1), FluidValvesRegistration.PIPE_ANCHOR_EXHAUST.get());
        helper.setBlock(new BlockPos(7, 1, 1), FluidValvesRegistration.PIPE_ANCHOR_PNEUMATIC.get());
        FluidPipeAnchorEntity a = (FluidPipeAnchorEntity) helper.getBlockEntity(new BlockPos(1, 1, 1));
        FluidPipeAnchorEntity b = (FluidPipeAnchorEntity) helper.getBlockEntity(new BlockPos(3, 1, 1));
        FluidPipeAnchorEntity far = (FluidPipeAnchorEntity) helper.getBlockEntity(new BlockPos(11, 1, 3));
        ExhaustPipeAnchorEntity exhaust = (ExhaustPipeAnchorEntity) helper.getBlockEntity(new BlockPos(6, 1, 1));
        PneumoPipeAnchorEntity pneumatic = (PneumoPipeAnchorEntity) helper.getBlockEntity(new BlockPos(7, 1, 1));

        assertEq(helper, PipeAnchorLinker.canConnect(a, a), 2, "same anchor status 2");
        assertEq(helper, PipeAnchorLinker.canConnect(a, exhaust), 1, "different network type status 1");
        assertEq(helper, PipeAnchorLinker.canConnect(exhaust, pneumatic), 1, "exhaust vs pneumatic status 1");
        assertEq(helper, PipeAnchorLinker.canConnect(a, far), 3, "beyond 10 m status 3");

        // NONE anchor adopts the other anchor's fluid type
        b.setFluidType(HbmFluids.FLUE);
        assertEq(helper, PipeAnchorLinker.link(a, b), 0, "NONE adopts FLUE and links");
        assertTrue(helper, a.getFluidType() == HbmFluids.FLUE && b.getFluidType() == HbmFluids.FLUE, "NONE anchor adopts FLUE");
        assertTrue(helper, a.getConnected().size() == 1 && b.getConnected().size() == 1, "linked pair recorded");

        // mismatching fluid types give status 4
        helper.setBlock(new BlockPos(1, 3, 1), FluidValvesRegistration.PIPE_ANCHOR.get());
        helper.setBlock(new BlockPos(3, 3, 1), FluidValvesRegistration.PIPE_ANCHOR.get());
        FluidPipeAnchorEntity d = (FluidPipeAnchorEntity) helper.getBlockEntity(new BlockPos(1, 3, 1));
        FluidPipeAnchorEntity e = (FluidPipeAnchorEntity) helper.getBlockEntity(new BlockPos(3, 3, 1));
        d.setFluidType(HbmFluids.FLUE);
        e.setFluidType(HbmFluids.WATER);
        assertEq(helper, PipeAnchorLinker.canConnect(d, e), 4, "fluid mismatch status 4");

        // exhaust and pneumatic anchors link within range with their own network type
        helper.setBlock(new BlockPos(6, 2, 1), FluidValvesRegistration.PIPE_ANCHOR_EXHAUST.get());
        helper.setBlock(new BlockPos(7, 2, 1), FluidValvesRegistration.PIPE_ANCHOR_PNEUMATIC.get());
        ExhaustPipeAnchorEntity exhaust2 = (ExhaustPipeAnchorEntity) helper.getBlockEntity(new BlockPos(6, 2, 1));
        PneumoPipeAnchorEntity pneumatic2 = (PneumoPipeAnchorEntity) helper.getBlockEntity(new BlockPos(7, 2, 1));
        assertEq(helper, PipeAnchorLinker.link(exhaust, exhaust2), 0, "exhaust anchors link");
        assertEq(helper, PipeAnchorLinker.link(pneumatic, pneumatic2), 0, "pneumatic anchors link");
        assertTrue(helper, exhaust.getConnected().contains(exhaust2.getBlockPos()) && pneumatic.getConnected().contains(pneumatic2.getBlockPos()), "links recorded");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void exhaustAnchorMaintainsThreeSmokeNodes(GameTestHelper helper) {
        FluidNodespace.clearAll();
        var level = helper.getLevel();
        BlockState up = FluidValvesRegistration.PIPE_ANCHOR_EXHAUST.get().defaultBlockState().setValue(PipeAnchorBlock.FACING, Direction.UP);
        helper.setBlock(new BlockPos(1, 2, 1), up);
        helper.setBlock(new BlockPos(5, 2, 1), up);
        ExhaustPipeAnchorEntity a = (ExhaustPipeAnchorEntity) helper.getBlockEntity(new BlockPos(1, 2, 1));
        ExhaustPipeAnchorEntity b = (ExhaustPipeAnchorEntity) helper.getBlockEntity(new BlockPos(5, 2, 1));
        assertTrue(helper, a.networkType() == PipeAnchorEntity.NetworkType.EXHAUST, "exhaust network type");
        assertTrue(helper, ExhaustPipeAnchorEntity.smokes().length == 3
                && ExhaustPipeAnchorEntity.smokes()[0] == HbmFluids.SMOKE
                && ExhaustPipeAnchorEntity.smokes()[1] == HbmFluids.SMOKE_LEADED
                && ExhaustPipeAnchorEntity.smokes()[2] == HbmFluids.SMOKE_POISON, "three smoke types");
        assertTrue(helper, a.canConnect(HbmFluids.SMOKE, Direction.DOWN) && a.canConnect(HbmFluids.SMOKE_LEADED, Direction.DOWN)
                && a.canConnect(HbmFluids.SMOKE_POISON, Direction.DOWN), "accepts three smokes on attachment side");
        assertTrue(helper, !a.canConnect(HbmFluids.FLUE, Direction.DOWN) && !a.canConnect(HbmFluids.SMOKE, Direction.UP), "rejects other fluid/side");

        a.tick(level);
        b.tick(level);
        for (int i = 0; i < 3; i++) {
            assertTrue(helper, a.getNode(i) != null && b.getNode(i) != null, "three nodes per exhaust anchor " + i);
            assertTrue(helper, FluidNodespace.getNode(level, a.getBlockPos(), ExhaustPipeAnchorEntity.SMOKES[i]) == a.getNode(i), "nodespace node " + i);
        }
        assertEq(helper, PipeAnchorLinker.link(a, b), 0, "exhaust anchors link");
        FluidNodespace.tick(level);
        for (int i = 0; i < 3; i++) {
            FluidNode na = a.getNode(i), nb = b.getNode(i);
            assertTrue(helper, na != null && nb != null && na.net != null && na.net == nb.net, "smoke net linked " + i);
            assertTrue(helper, na.net.getType() == ExhaustPipeAnchorEntity.SMOKES[i], "net type " + i);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pneumaticAnchorLinkBookkeepingWithoutTubeNetwork(GameTestHelper helper) {
        FluidNodespace.clearAll();
        var level = helper.getLevel();
        BlockState north = FluidValvesRegistration.PIPE_ANCHOR_PNEUMATIC.get().defaultBlockState().setValue(PipeAnchorBlock.FACING, Direction.NORTH);
        helper.setBlock(new BlockPos(1, 2, 1), north);
        helper.setBlock(new BlockPos(4, 2, 1), north);
        helper.setBlock(new BlockPos(11, 3, 3), north);
        PneumoPipeAnchorEntity a = (PneumoPipeAnchorEntity) helper.getBlockEntity(new BlockPos(1, 2, 1));
        PneumoPipeAnchorEntity b = (PneumoPipeAnchorEntity) helper.getBlockEntity(new BlockPos(4, 2, 1));
        PneumoPipeAnchorEntity far = (PneumoPipeAnchorEntity) helper.getBlockEntity(new BlockPos(11, 3, 3));
        assertTrue(helper, a.networkType() == PipeAnchorEntity.NetworkType.PNEUMATIC, "pneumatic network type");
        assertTrue(helper, a.getAttachmentDirection() == Direction.SOUTH && a.canConnectPneumatic(Direction.SOUTH) && !a.canConnectPneumatic(Direction.NORTH), "pneumatic attachment gate");
        assertEq(helper, PipeAnchorLinker.canConnect(a, far), 3, "pneumatic beyond 10 m status 3");
        assertEq(helper, PipeAnchorLinker.link(a, b), 0, "pneumatic anchors link");
        assertTrue(helper, a.getConnected().size() == 1 && a.getConnected().get(0).equals(b.getBlockPos()), "pneumatic connected list");
        CompoundTag saved = a.saveWithoutMetadata();
        assertEq(helper, saved.getInt("conCount"), 1, "pneumatic NBT conCount");
        // no pneumatic network in the port: no fluid nodes are created
        assertEq(helper, FluidNodespace.nodeCount(level.dimension()), 0, "pneumatic anchor creates no fluid nodes");
        // removing B clears A's link
        level.removeBlock(b.getBlockPos(), false);
        assertTrue(helper, a.getConnected().isEmpty(), "removing pneumatic peer clears link");
        helper.succeed();
    }

    /// LOOT ///

    @GameTest(template = TEMPLATE)
    public static void lootTablesDropSelf(GameTestHelper helper) {
        var level = helper.getLevel();
        Object[][] blocks = {
                {"fluid_pump", FluidValvesRegistration.FLUID_PUMP.get(), FluidValvesRegistration.FLUID_PUMP_ITEM.get()},
                {"fluid_valve", FluidValvesRegistration.FLUID_VALVE.get(), FluidValvesRegistration.FLUID_VALVE_ITEM.get()},
                {"fluid_switch", FluidValvesRegistration.FLUID_SWITCH.get(), FluidValvesRegistration.FLUID_SWITCH_ITEM.get()},
                {"fluid_counter_valve", FluidValvesRegistration.FLUID_COUNTER_VALVE.get(), FluidValvesRegistration.FLUID_COUNTER_VALVE_ITEM.get()},
                {"flow_control_pump", FluidValvesRegistration.FLOW_CONTROL_PUMP.get(), FluidValvesRegistration.FLOW_CONTROL_PUMP_ITEM.get()},
                {"pipe_anchor", FluidValvesRegistration.PIPE_ANCHOR.get(), FluidValvesRegistration.PIPE_ANCHOR_ITEM.get()},
                {"pipe_anchor_exhaust", FluidValvesRegistration.PIPE_ANCHOR_EXHAUST.get(), FluidValvesRegistration.PIPE_ANCHOR_EXHAUST_ITEM.get()},
                {"pipe_anchor_pneumatic", FluidValvesRegistration.PIPE_ANCHOR_PNEUMATIC.get(), FluidValvesRegistration.PIPE_ANCHOR_PNEUMATIC_ITEM.get()},
        };
        int x = 1;
        for (Object[] row : blocks) {
            BlockPos rel = new BlockPos(x, 1, 2);
            helper.setBlock(rel, (Block) row[1]);
            BlockPos abs = helper.absolutePos(rel);
            BlockState state = level.getBlockState(abs);
            var drops = Block.getDrops(state, level, abs, level.getBlockEntity(abs));
            if (drops.size() != 1 || !drops.get(0).is((net.minecraft.world.item.Item) row[2]) || drops.get(0).getCount() != 1) {
                helper.fail(row[0] + " loot table dropped " + drops);
                return;
            }
            x++;
            if (x > 10) break;
        }
        // the port-only part block has no loot table and never drops anything
        helper.setBlock(new BlockPos(1, 3, 2), FluidValvesRegistration.FLOW_CONTROL_PUMP_PART.get());
        BlockPos partAbs = helper.absolutePos(new BlockPos(1, 3, 2));
        var partDrops = Block.getDrops(level.getBlockState(partAbs), level, partAbs, level.getBlockEntity(partAbs));
        assertTrue(helper, partDrops.isEmpty(), "part drops nothing");
        helper.succeed();
    }
}
