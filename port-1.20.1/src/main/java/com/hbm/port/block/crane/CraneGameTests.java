package com.hbm.port.block.crane;

import com.hbm.port.HbmPort;
import com.hbm.port.block.conveyor.ConveyorBlockBase;
import com.hbm.port.block.conveyor.ConveyorRegistration;
import com.hbm.port.block.conveyor.EntityMovingItem;
import com.hbm.port.block.conveyor.EntityMovingPackage;
import com.hbm.port.machine.oreproc.OreProcRegistration;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the crane logistics slice. Positions are inside the 3 x 3 x 3 {@code empty}
 * template: (1,1,1) is the machine, (0,1,1) west, (2,1,1) east, (1,1,0) north, (1,1,2) south.
 *
 * <p>The machines are ticked by calling the original arithmetic directly ({@code pull},
 * {@code ejectBuffered}, {@code grab(amount)}, {@code packFullStacks}, {@code ejectTick},
 * {@code splitStack}, {@code tick}) and belt endpoints are asserted through the real moving
 * entities they spawn, which
 * is deterministic: the original 20-tick gates depend on {@code getTotalWorldTime}, unavailable in a
 * one-tick game test. {@code delayTicks()} and {@code amountPerOperation()} are asserted separately
 * so the timing tables are still covered.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class CraneGameTests {
    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    private static final BlockPos WEST = new BlockPos(0, 1, 1);
    private static final BlockPos EAST = new BlockPos(2, 1, 1);
    private static final BlockPos NORTH = new BlockPos(1, 1, 0);
    private static final BlockPos SOUTH = new BlockPos(1, 1, 2);

    @GameTest(template = "empty")
    public static void registrationsKeepOriginalIdsAndValues(GameTestHelper helper) {
        List<Block> blocks = List.of(CraneRegistration.CRANE_EXTRACTOR.get(), CraneRegistration.CRANE_INSERTER.get(),
                CraneRegistration.CRANE_GRABBER.get(), CraneRegistration.CRANE_ROUTER.get(),
                CraneRegistration.CRANE_BOXER.get(), CraneRegistration.CRANE_UNBOXER.get(),
                CraneRegistration.CRANE_SPLITTER.get(), CraneRegistration.CRANE_PARTITIONER.get());
        String[] ids = {"crane_extractor", "crane_inserter", "crane_grabber", "crane_router",
                "crane_boxer", "crane_unboxer", "crane_splitter", "crane_partitioner"};
        TagKey<Block> pickaxe = TagKey.create(Registries.BLOCK, new ResourceLocation("hbm", "cranes_mineable"));

        for (int i = 0; i < blocks.size(); i++) {
            Block block = blocks.get(i);
            if (!BuiltInRegistries.BLOCK.getKey(block).equals(new ResourceLocation("hbm", ids[i]))) {
                helper.fail(ids[i] + " block id is " + BuiltInRegistries.BLOCK.getKey(block)); return;
            }
            if (block.defaultDestroyTime() != 5.0F || block.getExplosionResistance() != 10.0F) {
                helper.fail(ids[i] + " lost hardness 5 / resistance 10"); return;
            }
            if (!block.defaultBlockState().is(pickaxe)) {
                helper.fail(ids[i] + " is not in hbm:cranes_mineable"); return;
            }
            if (!block.defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(ids[i] + " is not in minecraft:mineable/pickaxe"); return;
            }
            if (!block.getDescriptionId().equals("block.hbm." + ids[i])) {
                helper.fail(ids[i] + " description id is " + block.getDescriptionId()); return;
            }
            if (!block.getLootTable().equals(new ResourceLocation("hbm", "blocks/" + ids[i]))) {
                helper.fail(ids[i] + " loot table is " + block.getLootTable()); return;
            }
            if (!(BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", ids[i])) instanceof CraneBlockItem)
                    || BuiltInRegistries.ITEM.containsKey(new ResourceLocation("hbm", ids[i] + "_part"))) {
                helper.fail(ids[i] + " item form differs from the original single block item: "
                        + BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", ids[i])).getClass().getName()); return;
            }
        }
        String[] menus = {"crane_extractor", "crane_inserter", "crane_grabber", "crane_router", "crane_boxer", "crane_unboxer"};
        for (String menu : menus) {
            if (ForgeRegistries.MENU_TYPES.getValue(new ResourceLocation("hbm", menu)) == null) {
                helper.fail("Menu hbm:" + menu + " is missing"); return;
            }
        }
        if (ForgeRegistries.MENU_TYPES.getValue(new ResourceLocation("hbm", "crane_splitter")) != null
                || ForgeRegistries.MENU_TYPES.getValue(new ResourceLocation("hbm", "crane_partitioner")) != null) {
            helper.fail("The splitter/partitioner got a GUI"); return;
        }

        checkUpgrade(helper, CraneRegistration.UPGRADE_STACK_1.get(), CraneUpgradeItem.Kind.STACK, 0, "upgrade_stack_1");
        checkUpgrade(helper, CraneRegistration.UPGRADE_STACK_2.get(), CraneUpgradeItem.Kind.STACK, 1, "upgrade_stack_2");
        checkUpgrade(helper, CraneRegistration.UPGRADE_STACK_3.get(), CraneUpgradeItem.Kind.STACK, 2, "upgrade_stack_3");
        checkUpgrade(helper, CraneRegistration.UPGRADE_EJECTOR_1.get(), CraneUpgradeItem.Kind.EJECTOR, 0, "upgrade_ejector_1");
        checkUpgrade(helper, CraneRegistration.UPGRADE_EJECTOR_2.get(), CraneUpgradeItem.Kind.EJECTOR, 1, "upgrade_ejector_2");
        checkUpgrade(helper, CraneRegistration.UPGRADE_EJECTOR_3.get(), CraneUpgradeItem.Kind.EJECTOR, 2, "upgrade_ejector_3");
        helper.succeed();
    }

    private static void checkUpgrade(GameTestHelper helper, net.minecraft.world.item.Item item, CraneUpgradeItem.Kind kind,
            int tier, String id) {
        if (!(item instanceof CraneUpgradeItem upgrade) || upgrade.kind() != kind || upgrade.tier() != tier) {
            helper.fail(id + " does not carry " + kind + " tier " + tier); return;
        }
        if (!BuiltInRegistries.ITEM.getKey(item).equals(new ResourceLocation("hbm", id))) {
            helper.fail(id + " registry id is " + BuiltInRegistries.ITEM.getKey(item));
        }
    }

    @GameTest(template = "empty")
    public static void extractorTransfersAtOriginalRate(GameTestHelper helper) {
        helper.setBlock(WEST, Blocks.CHEST);
        helper.setBlock(CENTER, CraneRegistration.CRANE_EXTRACTOR.get().defaultBlockState().setValue(CraneBlock.FACING, Direction.EAST));
        helper.setBlock(EAST, Blocks.CHEST);
        Container source = (Container) helper.getBlockEntity(WEST);
        Container target = (Container) helper.getBlockEntity(EAST);
        CraneExtractorEntity extractor = (CraneExtractorEntity) helper.getBlockEntity(CENTER);
        if (extractor == null || source == null || target == null) { helper.fail("Extractor chain was not created"); return; }

        if (extractor.delayTicks() != 20 || extractor.amountPerOperation() != 1) {
            helper.fail("Default extractor rate is not 1 item every 20 ticks"); return;
        }
        if (extractor.getInputSide() != Direction.EAST || extractor.getOutputSide() != Direction.WEST) {
            helper.fail("The extractor input/output sides are not east/west"); return;
        }

        source.setItem(0, new ItemStack(Items.STONE, 10));
        if (!extractor.pull(source, Direction.WEST, 1)) { helper.fail("The extractor pulled nothing"); return; }
        if (source.getItem(0).getCount() != 9 || extractor.getItem(9).getCount() != 1) {
            helper.fail("pull() did not move exactly one item into buffer slot 9"); return;
        }
        if (extractor.ejectBuffered(1)) {
            helper.fail("ejectBuffered() sent an item although the input face has a chest, not a belt"); return;
        }
        if (extractor.getItem(9).getCount() != 1 || countOf(target, Items.STONE) != 0) {
            helper.fail("Without a belt the buffered item left the extractor or reached the chest directly"); return;
        }

        /* With a belt on the input face the buffered stack is ejected onto it as a moving item. */
        helper.setBlock(EAST, ConveyorRegistration.CONVEYOR.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.WEST));
        if (!extractor.ejectBuffered(1) || !extractor.getItem(9).isEmpty()) {
            helper.fail("ejectBuffered() did not send the buffered item onto the belt"); return;
        }
        List<EntityMovingItem> ejected = movingItems(helper, EAST);
        if (ejected.size() != 1 || !ejected.get(0).getItemStack().is(Items.STONE)
                || ejected.get(0).getItemStack().getCount() != 1) {
            helper.fail("No single moving stone item appeared on the output belt"); return;
        }
        ejected.get(0).discard();

        /* With the belt present, pull() sends straight onto it instead of buffering. */
        source.setItem(0, new ItemStack(Items.STONE, 10));
        if (!extractor.pull(source, Direction.WEST, 1)) { helper.fail("The belt-fed pull sent nothing"); return; }
        if (source.getItem(0).getCount() != 9 || !extractor.getItem(9).isEmpty()) {
            helper.fail("The belt-fed pull buffered instead of sending, or took the wrong count"); return;
        }
        List<EntityMovingItem> sent = movingItems(helper, EAST);
        if (sent.size() != 1 || sent.get(0).getItemStack().getCount() != 1) {
            helper.fail("The belt-fed pull did not spawn exactly one moving item"); return;
        }
        sent.get(0).discard();
        helper.setBlock(EAST, Blocks.AIR);

        extractor.setItem(18, new ItemStack(CraneRegistration.UPGRADE_STACK_2.get()));
        if (extractor.amountPerOperation() != 16) { helper.fail("Stack upgrade Mk.II is not 16 items"); return; }
        extractor.setItem(18, new ItemStack(CraneRegistration.UPGRADE_STACK_3.get()));
        if (extractor.amountPerOperation() != 64) { helper.fail("Stack upgrade Mk.III is not 64 items"); return; }
        extractor.setItem(19, new ItemStack(CraneRegistration.UPGRADE_EJECTOR_1.get()));
        if (extractor.delayTicks() != 10) { helper.fail("Ejector upgrade Mk.I is not 10 ticks"); return; }
        extractor.setItem(19, new ItemStack(CraneRegistration.UPGRADE_EJECTOR_2.get()));
        if (extractor.delayTicks() != 5) { helper.fail("Ejector upgrade Mk.II is not 5 ticks"); return; }
        extractor.setItem(19, new ItemStack(CraneRegistration.UPGRADE_EJECTOR_3.get()));
        if (extractor.delayTicks() != 2) { helper.fail("Ejector upgrade Mk.III is not 2 ticks"); return; }

        extractor.setItem(18, ItemStack.EMPTY);
        extractor.setItem(19, ItemStack.EMPTY);
        extractor.clearContent();
        source.setItem(0, new ItemStack(Items.STONE, 3));
        extractor.maxEject = true;
        if (extractor.pull(source, Direction.WEST, 64)) {
            helper.fail("maxEject pulled a source stack smaller than the requested amount"); return;
        }
        extractor.maxEject = false;
        if (!extractor.pull(source, Direction.WEST, 64)) { helper.fail("The extractor refused a valid pull"); return; }
        if (source.getItem(0).getCount() != 0 || extractor.getItem(9).getCount() != 3) {
            helper.fail("A 64-item pull did not move the whole 3-item source stack"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void extractorFiltersAndPatternModes(GameTestHelper helper) {
        helper.setBlock(CENTER, CraneRegistration.CRANE_EXTRACTOR.get());
        CraneExtractorEntity extractor = (CraneExtractorEntity) helper.getBlockEntity(CENTER);
        if (extractor == null) { helper.fail("Extractor was not created"); return; }

        extractor.setItem(0, new ItemStack(Items.STONE));
        if (!extractor.matchesFilter(new ItemStack(Items.STONE)) || extractor.matchesFilter(new ItemStack(Items.DIRT))) {
            helper.fail("matchesFilter does not see the stone filter"); return;
        }
        extractor.isWhitelist = false;
        if (extractor.canPlaceItem(9, new ItemStack(Items.STONE))) {
            helper.fail("A blacklist machine accepted a matching item"); return;
        }
        if (!extractor.canPlaceItem(9, new ItemStack(Items.DIRT))) {
            helper.fail("A blacklist machine rejected a non-matching item"); return;
        }
        extractor.isWhitelist = true;
        if (!extractor.canPlaceItem(9, new ItemStack(Items.STONE)) || extractor.canPlaceItem(9, new ItemStack(Items.DIRT))) {
            helper.fail("The whitelist buffer check is inverted"); return;
        }
        int[] bufferSlots = extractor.getSlotsForFace(Direction.UP);
        if (bufferSlots.length != 9 || bufferSlots[0] != 9 || bufferSlots[8] != 17
                || extractor.canTakeItemThroughFace(8, new ItemStack(Items.STONE), Direction.UP)) {
            helper.fail("The extractor sided inventory is not buffer slots 9..17"); return;
        }

        CranePatternMatcher matcher = new CranePatternMatcher(2);
        ItemStack steel = new ItemStack(HbmPort.INGOT_STEEL.get());
        matcher.initPatternSmart(steel, 0);
        if (!"forge:ingots/steel".equals(matcher.mode(0))) {
            helper.fail("Smart pattern did not pick the ingot tag: " + matcher.mode(0)); return;
        }
        if (!matcher.isValidForFilter(steel, 0, steel)
                || matcher.isValidForFilter(steel, 0, new ItemStack(HbmPort.INGOT_COPPER.get()))) {
            helper.fail("Tag matching does not use the tag contents"); return;
        }
        matcher.nextMode(steel, 0);
        if (!CranePatternMatcher.MODE_EXACT.equals(matcher.mode(0))) {
            helper.fail("The tag mode did not cycle back to exact"); return;
        }
        ItemStack diamond = new ItemStack(Items.DIAMOND);
        ItemStack tagged = diamond.copy();
        CompoundTag tag = new CompoundTag();
        tag.putString("foo", "bar");
        tagged.setTag(tag);
        if (!matcher.isValidForFilter(diamond, 0, tagged)) {
            helper.fail("Exact mode compared NBT, but the original isItemEqual ignores it"); return;
        }
        matcher.nextMode(diamond, 0);
        if (!CranePatternMatcher.MODE_WILDCARD.equals(matcher.mode(0))) {
            helper.fail("Exact did not cycle to wildcard"); return;
        }
        if (matcher.isValidForFilter(diamond, 0, new ItemStack(Items.EMERALD))) {
            helper.fail("Wildcard matched a different item"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void inserterMovesWholeStacksAndSingles(GameTestHelper helper) {
        helper.setBlock(EAST, Blocks.CHEST);
        helper.setBlock(CENTER, CraneRegistration.CRANE_INSERTER.get().defaultBlockState().setValue(CraneBlock.FACING, Direction.WEST));
        Container target = (Container) helper.getBlockEntity(EAST);
        CraneInserterEntity inserter = (CraneInserterEntity) helper.getBlockEntity(CENTER);
        if (inserter == null || target == null) { helper.fail("Inserter chain was not created"); return; }

        inserter.setItem(0, new ItemStack(Items.DIRT, 64));
        if (!inserter.insertTick(target, Direction.EAST)) { helper.fail("The inserter moved nothing"); return; }
        if (!inserter.getItem(0).isEmpty() || target.getItem(0).getCount() != 64) {
            helper.fail("The inserter did not move a whole stack"); return;
        }

        SingleItemContainer single = new SingleItemContainer();
        inserter.setItem(0, new ItemStack(Items.DIRT, 5));
        if (!inserter.insertTick(single, Direction.EAST)) { helper.fail("The single-item retry did not run"); return; }
        if (single.getItem(0).getCount() != 1 || inserter.getItem(0).getCount() != 4) {
            helper.fail("The single-item retry moved " + single.getItem(0).getCount() + " and kept "
                    + inserter.getItem(0).getCount()); return;
        }

        inserter.clearContent();
        inserter.destroyer = true;
        inserter.acceptPackage(List.of(new ItemStack(Items.STONE, 64)));
        Container chest = (Container) helper.getBlockEntity(EAST);
        int stones = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) if (chest.getItem(i).is(Items.STONE)) stones += chest.getItem(i).getCount();
        if (stones != 64 || !inserter.isEmpty()) {
            helper.fail("destroyer=true did not void the overflow-free package"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void grabberCooldownFilterAndAmount(GameTestHelper helper) {
        helper.setBlock(EAST, ConveyorRegistration.CONVEYOR.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.EAST));
        helper.setBlock(CENTER, CraneRegistration.CRANE_GRABBER.get().defaultBlockState().setValue(CraneBlock.FACING, Direction.EAST));
        helper.setBlock(WEST, ConveyorRegistration.CONVEYOR.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.EAST));
        CraneGrabberEntity grabber = (CraneGrabberEntity) helper.getBlockEntity(CENTER);
        if (grabber == null) { helper.fail("Grabber chain was not created"); return; }

        if (grabber.delayTicks() != 20 || grabber.amountPerOperation() != 1) {
            helper.fail("Default grabber rate is not 1 item every 20 ticks"); return;
        }

        /* Belt branch: the whole first matching stack is re-spawned on the output belt. */
        EntityMovingItem dirt = spawnMoving(helper, EAST, new ItemStack(Items.DIRT, 10));
        if (grabber.grab(1) != 10) {
            helper.fail("The belt-branch grabber did not take the whole stack"); return;
        }
        if (!dirt.isRemoved() || grabber.lastGrabbedTick != helper.getLevel().getGameTime()) {
            helper.fail("The belt-branch grabber kept the source item or did not stamp lastGrabbedTick"); return;
        }
        List<EntityMovingItem> respawned = movingItems(helper, WEST);
        if (respawned.size() != 1 || !respawned.get(0).getItemStack().is(Items.DIRT)
                || respawned.get(0).getItemStack().getCount() != 10) {
            helper.fail("The belt-branch grabber did not respawn the stack on the output belt"); return;
        }
        respawned.get(0).discard();

        /* Whitelist: a non-matching lane item is skipped and stays alive. */
        grabber.setItem(0, new ItemStack(Items.STONE));
        grabber.isWhitelist = true;
        grabber.matcher.modes()[0] = CranePatternMatcher.MODE_EXACT;
        EntityMovingItem skipped = spawnMoving(helper, EAST, new ItemStack(Items.DIRT, 4));
        if (grabber.grab(1) != 0 || skipped.isRemoved() || skipped.getItemStack().getCount() != 4) {
            helper.fail("The whitelist grabber took or damaged a blacklisted lane item"); return;
        }
        skipped.discard();
        EntityMovingItem stone = spawnMoving(helper, EAST, new ItemStack(Items.STONE, 3));
        if (grabber.grab(1) != 3 || !stone.isRemoved()) {
            helper.fail("The whitelist grabber did not take the matching stone stack"); return;
        }
        for (EntityMovingItem item : movingItems(helper, WEST)) item.discard();

        /* Container branch: up to the amount budget is inserted, the lane stack shrinks by what fit. */
        grabber.setItem(9, new ItemStack(CraneRegistration.UPGRADE_STACK_2.get()));
        if (grabber.amountPerOperation() != 16) { helper.fail("Grabber stack upgrade Mk.II is not 16"); return; }
        grabber.setItem(0, ItemStack.EMPTY);
        grabber.isWhitelist = false;
        helper.setBlock(WEST, Blocks.CHEST);
        Container target = (Container) helper.getBlockEntity(WEST);
        EntityMovingItem lane = spawnMoving(helper, EAST, new ItemStack(Items.STONE, 20));
        if (grabber.grab(1) != 1 || countOf(target, Items.STONE) != 1 || lane.isRemoved()
                || lane.getItemStack().getCount() != 19) {
            helper.fail("The container-branch grabber did not move exactly one item"); return;
        }
        if (grabber.grab(16) != 16 || countOf(target, Items.STONE) != 17 || lane.getItemStack().getCount() != 3) {
            helper.fail("The grabber 16-item budget left the wrong count"); return;
        }

        grabber.setItem(10, new ItemStack(CraneRegistration.UPGRADE_EJECTOR_3.get()));
        if (grabber.delayTicks() != 2) { helper.fail("Grabber ejector upgrade Mk.III is not 2 ticks"); return; }
        grabber.lastGrabbedTick = helper.getLevel().getGameTime() + 100;
        grabber.tick();
        if (countOf(target, Items.STONE) != 17 || lane.getItemStack().getCount() != 3) {
            helper.fail("The grabber ignored its cooldown"); return;
        }
        helper.succeed();
    }

    /** A moving item freshly placed in the middle of the given template cell, registered in the level. */
    private static EntityMovingItem spawnMoving(GameTestHelper helper, BlockPos cell, ItemStack stack) {
        BlockPos abs = helper.absolutePos(cell);
        EntityMovingItem item = new EntityMovingItem(helper.getLevel());
        item.setItemStack(stack);
        item.setPos(abs.getX() + 0.5D, abs.getY() + 0.25D, abs.getZ() + 0.5D);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    private static List<EntityMovingItem> movingItems(GameTestHelper helper, BlockPos cell) {
        BlockPos abs = helper.absolutePos(cell);
        return helper.getLevel().getEntitiesOfClass(EntityMovingItem.class, new AABB(abs).inflate(1.0D)).stream()
                .filter(item -> BlockPos.containing(item.position()).equals(abs)).toList();
    }

    private static List<EntityMovingPackage> movingPackages(GameTestHelper helper, BlockPos cell) {
        BlockPos abs = helper.absolutePos(cell);
        return helper.getLevel().getEntitiesOfClass(EntityMovingPackage.class, new AABB(abs).inflate(1.0D)).stream()
                .filter(item -> BlockPos.containing(item.position()).equals(abs)).toList();
    }

    /** A port-test container whose per-slot limit is one and which rejects multi-item placements. */
    private static class SingleItemContainer extends SimpleContainer {
        SingleItemContainer() { super(1); }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return stack.getCount() == 1; }
        @Override public int getMaxStackSize() { return 1; }
    }

    @GameTest(template = "empty")
    public static void routerRulesAndRouting(GameTestHelper helper) {
        helper.setBlock(CENTER, CraneRegistration.CRANE_ROUTER.get());
        CraneRouterEntity router = (CraneRouterEntity) helper.getBlockEntity(CENTER);
        if (router == null) { helper.fail("Router was not created"); return; }
        ItemStack dirt = new ItemStack(Items.DIRT);
        ItemStack stone = new ItemStack(Items.STONE);
        RandomSource random = RandomSource.create(1234);

        router.modes[Direction.DOWN.get3DDataValue()] = CraneRouterEntity.MODE_NONE;
        router.modes[Direction.UP.get3DDataValue()] = CraneRouterEntity.MODE_NONE;
        router.modes[Direction.NORTH.get3DDataValue()] = CraneRouterEntity.MODE_WHITELIST;
        router.modes[Direction.SOUTH.get3DDataValue()] = CraneRouterEntity.MODE_NONE;
        router.modes[Direction.WEST.get3DDataValue()] = CraneRouterEntity.MODE_NONE;
        router.modes[Direction.EAST.get3DDataValue()] = CraneRouterEntity.MODE_WILDCARD;
        router.setItem(Direction.NORTH.get3DDataValue() * CraneRouterEntity.PATTERN_SLOTS, dirt);
        router.patterns[Direction.NORTH.get3DDataValue()].modes()[0] = CranePatternMatcher.MODE_EXACT;

        if (router.getOutputDir(dirt, random) != Direction.NORTH) {
            helper.fail("A whitelist match did not pick the matching side"); return;
        }
        if (router.getOutputDir(stone, random) != Direction.EAST) {
            helper.fail("Wildcard was not used when no filter matched"); return;
        }
        for (int i = 0; i < 32; i++) {
            if (router.getOutputDir(dirt, RandomSource.create(i)) != Direction.NORTH) {
                helper.fail("Wildcard stole a route that a whitelist already matched"); return;
            }
        }

        router.modes[Direction.NORTH.get3DDataValue()] = CraneRouterEntity.MODE_BLACKLIST;
        if (router.getOutputDir(stone, random) != Direction.NORTH || router.getOutputDir(dirt, random) != Direction.EAST) {
            helper.fail("Blacklist routing is not the inverse of whitelist routing"); return;
        }
        router.modes[Direction.NORTH.get3DDataValue()] = CraneRouterEntity.MODE_NONE;
        router.modes[Direction.EAST.get3DDataValue()] = CraneRouterEntity.MODE_NONE;
        if (router.getOutputDir(dirt, random) != null) {
            helper.fail("A router with no valid side still returned a direction"); return;
        }

        router.modes[Direction.NORTH.get3DDataValue()] = CraneRouterEntity.MODE_WHITELIST;
        router.modes[Direction.EAST.get3DDataValue()] = CraneRouterEntity.MODE_WILDCARD;
        helper.setBlock(NORTH, ConveyorRegistration.CONVEYOR.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.SOUTH));
        helper.setBlock(EAST, ConveyorRegistration.CONVEYOR.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.WEST));
        router.setItem(CraneRouterEntity.BUFFER_SLOT, new ItemStack(Items.DIRT, 5));
        router.tick();
        if (!router.getItem(CraneRouterEntity.BUFFER_SLOT).isEmpty()) {
            helper.fail("The router kept its buffer stack"); return;
        }
        List<EntityMovingItem> northItems = movingItems(helper, NORTH);
        if (northItems.size() != 1 || !northItems.get(0).getItemStack().is(Items.DIRT)
                || northItems.get(0).getItemStack().getCount() != 5) {
            helper.fail("The router did not send the buffer stack onto the whitelist belt"); return;
        }
        northItems.get(0).discard();
        router.setItem(CraneRouterEntity.BUFFER_SLOT, new ItemStack(Items.STONE, 3));
        router.tick();
        List<EntityMovingItem> eastItems = movingItems(helper, EAST);
        if (eastItems.size() != 1 || !eastItems.get(0).getItemStack().is(Items.STONE)
                || eastItems.get(0).getItemStack().getCount() != 3) {
            helper.fail("The router did not send the wildcard stack onto the east belt"); return;
        }
        eastItems.get(0).discard();
        router.acceptPackage(List.of(new ItemStack(Items.DIRT, 2), new ItemStack(Items.STONE, 2)));
        List<EntityMovingPackage> northPackages = movingPackages(helper, NORTH);
        List<EntityMovingPackage> eastPackages = movingPackages(helper, EAST);
        if (northPackages.size() != 1 || northPackages.get(0).getItemStacks().length != 1
                || !northPackages.get(0).getItemStacks()[0].is(Items.DIRT)
                || northPackages.get(0).getItemStacks()[0].getCount() != 2
                || eastPackages.size() != 1 || eastPackages.get(0).getItemStacks().length != 1
                || !eastPackages.get(0).getItemStacks()[0].is(Items.STONE)
                || eastPackages.get(0).getItemStacks()[0].getCount() != 2) {
            helper.fail("Package routing did not split the stacks into per-side packages on the belts"); return;
        }
        helper.succeed();
    }

    private static int movingCount(GameTestHelper helper, BlockPos cell, net.minecraft.world.item.Item item) {
        int total = 0;
        for (EntityMovingItem moving : movingItems(helper, cell)) {
            if (moving.getItemStack().is(item)) total += moving.getItemStack().getCount();
        }
        return total;
    }

    private static int countOf(Container container, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) if (container.getItem(i).is(item)) total += container.getItem(i).getCount();
        return total;
    }

    @GameTest(template = "empty")
    public static void splitterRatioStateMachine(GameTestHelper helper) {
        helper.setBlock(CENTER, CraneRegistration.CRANE_SPLITTER.get().defaultBlockState().setValue(CraneBlock.FACING, Direction.NORTH));
        CraneSplitterEntity splitter = (CraneSplitterEntity) helper.getBlockEntity(CENTER);
        if (splitter == null) { helper.fail("Splitter was not created"); return; }

        ItemStack[] even = splitter.splitStack(new ItemStack(Items.STONE, 64));
        if (even[0].getCount() != 32 || even[1].getCount() != 32) {
            helper.fail("1:1 split produced " + even[0].getCount() + "/" + even[1].getCount()); return;
        }
        if (splitter.prefersRight() || splitter.remaining() != 1) {
            helper.fail("The 1:1 state machine ended at the wrong position"); return;
        }

        splitter.leftRatio = 1;
        splitter.rightRatio = 3;
        splitter.setState(false, (byte) 0);
        ItemStack[] uneven = splitter.splitStack(new ItemStack(Items.STONE, 8));
        if (uneven[0].getCount() != 2 || uneven[1].getCount() != 6) {
            helper.fail("1:3 split produced " + uneven[0].getCount() + "/" + uneven[1].getCount()); return;
        }

        splitter.leftRatio = 1;
        splitter.rightRatio = 1;
        Player player = helper.makeMockPlayer();
        if (!splitter.adjustRatio(helper.getLevel(), player, Direction.NORTH, SpecialToolType.SCREWDRIVER) || splitter.leftRatio != 2) {
            helper.fail("The front screwdriver click did not raise the left ratio"); return;
        }
        player.setShiftKeyDown(true);
        if (!splitter.adjustRatio(helper.getLevel(), player, Direction.NORTH, SpecialToolType.SCREWDRIVER) || splitter.leftRatio != 1) {
            helper.fail("Shift-click did not lower the left ratio"); return;
        }
        player.setShiftKeyDown(false);
        if (!splitter.adjustRatio(helper.getLevel(), player, Direction.SOUTH, SpecialToolType.SCREWDRIVER) || splitter.rightRatio != 2) {
            helper.fail("The back screwdriver click did not raise the right ratio"); return;
        }
        for (int i = 0; i < 32; i++) splitter.adjustRatio(helper.getLevel(), player, Direction.NORTH, SpecialToolType.SCREWDRIVER);
        for (int i = 0; i < 32; i++) splitter.adjustRatio(helper.getLevel(), player, Direction.SOUTH, SpecialToolType.SCREWDRIVER);
        if (splitter.leftRatio != 16 || splitter.rightRatio != 16) {
            helper.fail("Ratios did not clamp to 1..16: " + splitter.leftRatio + ":" + splitter.rightRatio); return;
        }
        if (splitter.adjustRatio(helper.getLevel(), player, Direction.NORTH, SpecialToolType.HAND_DRILL)) {
            helper.fail("A non-screwdriver tool edited the splitter ratio"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void partitionerSortsAndEjectsBatches(GameTestHelper helper) {
        helper.setBlock(CENTER, CraneRegistration.CRANE_PARTITIONER.get().defaultBlockState().setValue(CraneBlock.FACING, Direction.EAST));
        CranePartitionerEntity partitioner = (CranePartitionerEntity) helper.getBlockEntity(CENTER);
        if (partitioner == null) { helper.fail("Partitioner chain was not created"); return; }

        if (partitioner.itemAmount(new ItemStack(Items.ROTTEN_FLESH)) != 1) {
            helper.fail("The crystallizer batch size for rotten flesh is not 1"); return;
        }
        if (partitioner.itemAmount(new ItemStack(Items.DIRT)) != 0) {
            helper.fail("Dirt was accepted by the crystallizer lookup"); return;
        }
        if (!partitioner.canPlaceItem(0, new ItemStack(Items.ROTTEN_FLESH))
                || partitioner.canPlaceItem(0, new ItemStack(Items.DIRT))
                || partitioner.canPlaceItem(45, new ItemStack(Items.ROTTEN_FLESH))) {
            helper.fail("The partitioner queue validity is wrong"); return;
        }
        if (!partitioner.canTakeItemThroughFace(45, new ItemStack(Items.DIRT), Direction.UP)
                || partitioner.canTakeItemThroughFace(0, new ItemStack(Items.ROTTEN_FLESH), Direction.UP)) {
            helper.fail("Only the declog queue may be extracted"); return;
        }
        if (OreProcRegistration.CRYSTALLIZER_TYPE.get() == null) { helper.fail("Crystallizer recipe type missing"); return; }

        partitioner.setItem(0, new ItemStack(Items.ROTTEN_FLESH, 5));
        partitioner.setItem(1, new ItemStack(Items.REDSTONE_BLOCK, 3));
        partitioner.tick();
        int flesh = movingCount(helper, CENTER, Items.ROTTEN_FLESH);
        int redstone = movingCount(helper, CENTER, Items.REDSTONE_BLOCK);
        if (flesh != 5 || redstone != 3) {
            helper.fail("Partitioner ejected " + flesh + " flesh and " + redstone + " redstone instead of 5/3"); return;
        }
        if (!partitioner.getItem(0).isEmpty() || !partitioner.getItem(1).isEmpty()) {
            helper.fail("Partitioner left processed stacks behind"); return;
        }
        if (partitioner.itemAmount(ItemStack.EMPTY) != 0) {
            helper.fail("An empty stack has a crystallizer batch size"); return;
        }
        for (EntityMovingItem item : movingItems(helper, CENTER)) item.discard();

        partitioner.setItem(0, new ItemStack(Items.DIRT, 2));
        partitioner.tick();
        if (movingCount(helper, CENTER, Items.DIRT) != 2 || !partitioner.getItem(0).isEmpty()) {
            helper.fail("The partitioner did not eject an invalid leftover stack"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void boxerPacksAndUnboxerUnpacks(GameTestHelper helper) {
        BlockPos outBelt = new BlockPos(3, 1, 1);
        helper.setBlock(WEST, CraneRegistration.CRANE_BOXER.get().defaultBlockState().setValue(CraneBlock.FACING, Direction.WEST));
        helper.setBlock(CENTER, ConveyorRegistration.CONVEYOR.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.WEST));
        helper.setBlock(EAST, CraneRegistration.CRANE_UNBOXER.get().defaultBlockState().setValue(CraneBlock.FACING, Direction.EAST));
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(outBelt), ConveyorRegistration.CONVEYOR.get()
                .defaultBlockState().setValue(ConveyorBlockBase.FACING, Direction.WEST));
        CraneBoxerEntity boxer = (CraneBoxerEntity) helper.getBlockEntity(WEST);
        CraneUnboxerEntity unboxer = (CraneUnboxerEntity) helper.getBlockEntity(EAST);
        if (boxer == null || unboxer == null) { helper.fail("Boxer/unboxer chain was not created"); return; }

        boxer.mode = CraneBoxerEntity.MODE_4;
        boxer.setItem(0, new ItemStack(Items.DIRT, 64));
        boxer.setItem(1, new ItemStack(Items.STONE, 64));
        boxer.setItem(2, new ItemStack(Items.SAND, 64));
        boxer.setItem(3, new ItemStack(Items.GRAVEL, 64));
        boxer.setItem(4, new ItemStack(Items.COBBLESTONE, 32));
        if (!boxer.packFullStacks()) { helper.fail("The boxer did not pack four full stacks"); return; }
        List<EntityMovingPackage> packed = movingPackages(helper, CENTER);
        if (packed.size() != 1) { helper.fail("No package spawned on the belt between boxer and unboxer"); return; }
        ItemStack[] contents = packed.get(0).getItemStacks();
        if (contents.length != 4 || !contents[0].is(Items.GRAVEL) || !contents[1].is(Items.SAND)
                || !contents[2].is(Items.STONE) || !contents[3].is(Items.DIRT)
                || contents[0].getCount() != 64 || contents[3].getCount() != 64) {
            helper.fail("The boxer package order is not the reversed slot order"); return;
        }
        if (boxer.getItem(4).getCount() != 32) { helper.fail("The boxer packed a partial stack"); return; }
        if (boxer.packFullStacks()) { helper.fail("The boxer packed again without four full stacks"); return; }

        tickUntilRemoved(packed.get(0));
        if (!packed.get(0).isRemoved()) { helper.fail("The package never reached the unboxer"); return; }
        if (!unboxer.getItem(0).is(Items.GRAVEL) || !unboxer.getItem(1).is(Items.SAND)
                || !unboxer.getItem(2).is(Items.STONE) || !unboxer.getItem(3).is(Items.DIRT)) {
            helper.fail("The unboxer did not unpack the travelling package in order"); return;
        }

        if (!unboxer.ejectTick()) { helper.fail("The unboxer did not eject"); return; }
        if (movingCount(helper, outBelt, Items.GRAVEL) != 1 || unboxer.getItem(0).getCount() != 63) {
            helper.fail("The default unboxer amount is not one moving item"); return;
        }
        for (EntityMovingItem item : movingItems(helper, outBelt)) item.discard();
        unboxer.setItem(21, new ItemStack(CraneRegistration.UPGRADE_STACK_2.get()));
        if (unboxer.amountPerOperation() != 16) { helper.fail("Unboxer stack upgrade Mk.II is not 16"); return; }
        if (!unboxer.ejectTick()) { helper.fail("The 16-item unboxer batch did not eject"); return; }
        if (movingCount(helper, outBelt, Items.GRAVEL) != 16) {
            helper.fail("The 16-item unboxer batch is not on the output belt"); return;
        }
        for (EntityMovingItem item : movingItems(helper, outBelt)) item.discard();
        unboxer.setItem(22, new ItemStack(CraneRegistration.UPGRADE_EJECTOR_3.get()));
        if (unboxer.delayTicks() != 2) { helper.fail("Unboxer ejector upgrade Mk.III is not 2 ticks"); return; }

        unboxer.clearContent();
        boxer.clearContent();
        boxer.mode = CraneBoxerEntity.MODE_REDSTONE;
        boxer.lastRedstone = false;
        boxer.setItem(0, new ItemStack(Items.DIRT, 3));
        boxer.setItem(1, new ItemStack(Items.STONE, 2));
        boxer.setItem(2, new ItemStack(Items.SAND, 1));
        helper.setBlock(WEST.above(), Blocks.REDSTONE_BLOCK);
        boxer.tick();
        List<EntityMovingPackage> redstonePacked = movingPackages(helper, CENTER);
        if (redstonePacked.size() != 1) { helper.fail("Redstone mode spawned no package on the belt"); return; }
        tickUntilRemoved(redstonePacked.get(0));
        if (!unboxer.getItem(0).is(Items.SAND) || !unboxer.getItem(1).is(Items.STONE)
                || !unboxer.getItem(2).is(Items.DIRT)) {
            helper.fail("Redstone mode did not pack all non-empty slots in reverse order"); return;
        }
        boxer.tick();
        if (!movingPackages(helper, CENTER).isEmpty()) {
            helper.fail("The redstone boxer packed twice on one signal edge"); return;
        }
        helper.succeed();
    }

    private static void tickUntilRemoved(EntityMovingPackage moving) {
        for (int i = 0; i < 60 && !moving.isRemoved(); i++) moving.tick();
    }

    @GameTest(template = "empty")
    public static void machinesKeepOriginalNbtKeys(GameTestHelper helper) {
        BlockState extractorState = CraneRegistration.CRANE_EXTRACTOR.get().defaultBlockState();
        CraneExtractorEntity extractor = new CraneExtractorEntity(CENTER, extractorState);
        extractor.isWhitelist = true;
        extractor.maxEject = true;
        extractor.setItem(0, new ItemStack(Items.STONE));
        extractor.matcher.modes()[0] = CranePatternMatcher.MODE_EXACT;
        extractor.setItem(9, new ItemStack(Items.DIRT, 7));
        extractor.setOutputOverride(Direction.NORTH);
        CompoundTag extractorTag = extractor.saveWithoutMetadata();
        CraneExtractorEntity loadedExtractor = new CraneExtractorEntity(CENTER, extractorState);
        loadedExtractor.load(extractorTag);
        if (!loadedExtractor.isWhitelist || !loadedExtractor.maxEject
                || !CranePatternMatcher.MODE_EXACT.equals(loadedExtractor.matcher.mode(0))
                || loadedExtractor.getItem(9).getCount() != 7
                || loadedExtractor.getOutputOverride() != Direction.NORTH
                || extractorTag.getByte(CraneBlockEntity.NBT_OUTPUT_OVERRIDE) != Direction.NORTH.get3DDataValue()) {
            helper.fail("The extractor NBT round-trip lost a value"); return;
        }
        CraneExtractorEntity defaultExtractor = new CraneExtractorEntity(CENTER, extractorState);
        if (defaultExtractor.saveWithoutMetadata().getByte(CraneBlockEntity.NBT_OUTPUT_OVERRIDE) != 6) {
            helper.fail("An unset output override is not the original byte 6"); return;
        }

        BlockState inserterState = CraneRegistration.CRANE_INSERTER.get().defaultBlockState();
        CraneInserterEntity inserter = new CraneInserterEntity(CENTER, inserterState);
        inserter.destroyer = false;
        inserter.setItem(3, new ItemStack(Items.DIRT, 12));
        CraneInserterEntity loadedInserter = new CraneInserterEntity(CENTER, inserterState);
        loadedInserter.load(inserter.saveWithoutMetadata());
        if (loadedInserter.destroyer || loadedInserter.getItem(3).getCount() != 12) {
            helper.fail("The inserter NBT round-trip lost destroyer/items"); return;
        }

        BlockState grabberState = CraneRegistration.CRANE_GRABBER.get().defaultBlockState();
        CraneGrabberEntity grabber = new CraneGrabberEntity(CENTER, grabberState);
        grabber.isWhitelist = true;
        grabber.lastGrabbedTick = 123456L;
        grabber.matcher.modes()[4] = CranePatternMatcher.MODE_WILDCARD;
        CraneGrabberEntity loadedGrabber = new CraneGrabberEntity(CENTER, grabberState);
        loadedGrabber.load(grabber.saveWithoutMetadata());
        if (!loadedGrabber.isWhitelist || loadedGrabber.lastGrabbedTick != 123456L
                || !CranePatternMatcher.MODE_WILDCARD.equals(loadedGrabber.matcher.mode(4))) {
            helper.fail("The grabber NBT round-trip lost a value"); return;
        }

        BlockState routerState = CraneRegistration.CRANE_ROUTER.get().defaultBlockState();
        CraneRouterEntity router = new CraneRouterEntity(CENTER, routerState);
        router.modes[2] = CraneRouterEntity.MODE_WHITELIST;
        router.modes[5] = CraneRouterEntity.MODE_WILDCARD;
        router.patterns[2].modes()[0] = CranePatternMatcher.MODE_EXACT;
        router.setItem(CraneRouterEntity.BUFFER_SLOT, new ItemStack(Items.STONE, 4));
        CompoundTag routerTag = router.saveWithoutMetadata();
        CraneRouterEntity loadedRouter = new CraneRouterEntity(CENTER, routerState);
        loadedRouter.load(routerTag);
        if (loadedRouter.modes[2] != CraneRouterEntity.MODE_WHITELIST || loadedRouter.modes[5] != CraneRouterEntity.MODE_WILDCARD
                || !CranePatternMatcher.MODE_EXACT.equals(loadedRouter.patterns[2].mode(0))
                || loadedRouter.getItem(CraneRouterEntity.BUFFER_SLOT).getCount() != 4
                || !routerTag.contains("pattern2") || routerTag.getIntArray("modes").length != 6) {
            helper.fail("The router NBT round-trip lost a value"); return;
        }

        BlockState boxerState = CraneRegistration.CRANE_BOXER.get().defaultBlockState();
        CraneBoxerEntity boxer = new CraneBoxerEntity(CENTER, boxerState);
        boxer.mode = CraneBoxerEntity.MODE_16;
        boxer.lastRedstone = true;
        boxer.setItem(0, new ItemStack(Items.DIRT, 5));
        CraneBoxerEntity loadedBoxer = new CraneBoxerEntity(CENTER, boxerState);
        loadedBoxer.load(boxer.saveWithoutMetadata());
        if (loadedBoxer.mode != CraneBoxerEntity.MODE_16 || !loadedBoxer.lastRedstone || loadedBoxer.getItem(0).getCount() != 5) {
            helper.fail("The boxer NBT round-trip lost a value"); return;
        }

        BlockState unboxerState = CraneRegistration.CRANE_UNBOXER.get().defaultBlockState();
        CraneUnboxerEntity unboxer = new CraneUnboxerEntity(CENTER, unboxerState);
        unboxer.setItem(20, new ItemStack(Items.GRAVEL, 9));
        CraneUnboxerEntity loadedUnboxer = new CraneUnboxerEntity(CENTER, unboxerState);
        loadedUnboxer.load(unboxer.saveWithoutMetadata());
        if (loadedUnboxer.getItem(20).getCount() != 9) { helper.fail("The unboxer NBT round-trip lost items"); return; }

        BlockState splitterState = CraneRegistration.CRANE_SPLITTER.get().defaultBlockState();
        CraneSplitterEntity splitter = new CraneSplitterEntity(CENTER, splitterState);
        splitter.leftRatio = 7;
        splitter.rightRatio = 9;
        splitter.setState(true, (byte) 5);
        CompoundTag splitterTag = splitter.saveWithoutMetadata();
        CraneSplitterEntity loadedSplitter = new CraneSplitterEntity(CENTER, splitterState);
        loadedSplitter.load(splitterTag);
        if (loadedSplitter.leftRatio != 7 || loadedSplitter.rightRatio != 9
                || !loadedSplitter.prefersRight() || loadedSplitter.remaining() != 5
                || splitterTag.getByte("count") != 5) {
            helper.fail("The splitter NBT round-trip lost pos/count/left/right"); return;
        }

        BlockState partitionerState = CraneRegistration.CRANE_PARTITIONER.get().defaultBlockState();
        CranePartitionerEntity partitioner = new CranePartitionerEntity(CENTER, partitionerState);
        partitioner.setItem(89, new ItemStack(Items.SAND, 3));
        CranePartitionerEntity loadedPartitioner = new CranePartitionerEntity(CENTER, partitionerState);
        loadedPartitioner.load(partitioner.saveWithoutMetadata());
        if (loadedPartitioner.getItem(89).getCount() != 3) { helper.fail("The partitioner NBT round-trip lost items"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menusKeepOriginalSlots(GameTestHelper helper) {
        helper.setBlock(CENTER, CraneRegistration.CRANE_EXTRACTOR.get());
        CraneExtractorEntity extractor = (CraneExtractorEntity) helper.getBlockEntity(CENTER);
        Player player = helper.makeMockPlayer();
        if (extractor == null) { helper.fail("Extractor was not created"); return; }

        AbstractContainerMenu extractorMenu = new CraneExtractorMenu(0, player.getInventory(), extractor, extractor.data());
        if (extractorMenu.slots.size() != 56 || extractorMenu.slots.get(0).x != 71 || extractorMenu.slots.get(0).y != 17
                || extractorMenu.slots.get(8).x != 107 || extractorMenu.slots.get(9).x != 8
                || extractorMenu.slots.get(18).x != 152 || extractorMenu.slots.get(18).y != 23
                || extractorMenu.slots.get(19).y != 47 || extractorMenu.slots.get(20).x != 26
                || extractorMenu.slots.get(20).y != 103) {
            helper.fail("Extractor menu slots differ from ContainerCraneExtractor"); return;
        }
        if (extractorMenu.slots.get(18).mayPlace(new ItemStack(Items.DIRT))
                || !extractorMenu.slots.get(18).mayPlace(new ItemStack(CraneRegistration.UPGRADE_STACK_1.get()))) {
            helper.fail("The extractor stack upgrade slot accepts the wrong items"); return;
        }

        helper.setBlock(CENTER, CraneRegistration.CRANE_GRABBER.get());
        CraneGrabberEntity grabber = (CraneGrabberEntity) helper.getBlockEntity(CENTER);
        AbstractContainerMenu grabberMenu = new CraneGrabberMenu(0, player.getInventory(), grabber, grabber.data());
        if (grabberMenu.slots.size() != 47 || grabberMenu.slots.get(0).x != 40 || grabberMenu.slots.get(0).y != 17
                || grabberMenu.slots.get(9).x != 121 || grabberMenu.slots.get(10).y != 47) {
            helper.fail("Grabber menu slots differ from ContainerCraneGrabber"); return;
        }

        helper.setBlock(CENTER, CraneRegistration.CRANE_INSERTER.get());
        CraneInserterEntity inserter = (CraneInserterEntity) helper.getBlockEntity(CENTER);
        AbstractContainerMenu inserterMenu = new CraneInserterMenu(0, player.getInventory(), inserter, inserter.data());
        if (inserterMenu.slots.size() != 57 || inserterMenu.slots.get(0).x != 8 || inserterMenu.slots.get(6).x != 116
                || inserterMenu.slots.get(21).y != 103) {
            helper.fail("Inserter menu slots differ from ContainerCraneInserter"); return;
        }

        helper.setBlock(CENTER, CraneRegistration.CRANE_BOXER.get());
        CraneBoxerEntity boxer = (CraneBoxerEntity) helper.getBlockEntity(CENTER);
        AbstractContainerMenu boxerMenu = new CraneBoxerMenu(0, player.getInventory(), boxer, boxer.data());
        if (boxerMenu.slots.size() != 57 || boxerMenu.slots.get(0).x != 8 || boxerMenu.slots.get(21).y != 103) {
            helper.fail("Boxer menu slots differ from ContainerCraneBoxer"); return;
        }

        helper.setBlock(CENTER, CraneRegistration.CRANE_UNBOXER.get());
        CraneUnboxerEntity unboxer = (CraneUnboxerEntity) helper.getBlockEntity(CENTER);
        AbstractContainerMenu unboxerMenu = new CraneUnboxerMenu(0, player.getInventory(), unboxer);
        if (unboxerMenu.slots.size() != 59 || unboxerMenu.slots.get(21).x != 152 || unboxerMenu.slots.get(22).y != 47
                || unboxerMenu.slots.get(23).y != 103) {
            helper.fail("Unboxer menu slots differ from ContainerCraneUnboxer"); return;
        }

        helper.setBlock(CENTER, CraneRegistration.CRANE_ROUTER.get());
        CraneRouterEntity router = (CraneRouterEntity) helper.getBlockEntity(CENTER);
        AbstractContainerMenu routerMenu = new CraneRouterMenu(0, player.getInventory(), router, router.data());
        if (routerMenu.slots.size() != 66 || routerMenu.slots.get(0).x != 34 || routerMenu.slots.get(0).y != 17
                || routerMenu.slots.get(15).x != 132 || routerMenu.slots.get(29).x != 204
                || routerMenu.slots.get(30).y != 119) {
            helper.fail("Router menu slots differ from ContainerCraneRouter"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void outputOverrideKeepsOriginalSwaps(GameTestHelper helper) {
        helper.setBlock(CENTER, CraneRegistration.CRANE_EXTRACTOR.get());
        CraneExtractorEntity extractor = (CraneExtractorEntity) helper.getBlockEntity(CENTER);
        Player player = helper.makeMockPlayer();
        if (extractor == null) { helper.fail("Extractor was not created"); return; }

        if (extractor.getInputSide() != Direction.NORTH || extractor.getOutputSide() != Direction.SOUTH) {
            helper.fail("Default faces are not north input / south output"); return;
        }
        extractor.setOutputOverride(Direction.WEST);
        if (extractor.getOutputSide() != Direction.WEST || extractor.getInputSide() != Direction.NORTH) {
            helper.fail("setOutputOverride(WEST) did not move only the output"); return;
        }
        extractor.setInput(Direction.EAST);
        if (extractor.getInputSide() != Direction.EAST || extractor.getOutputSide() != Direction.WEST) {
            helper.fail("setInput(EAST) did not keep the saved WEST output"); return;
        }
        extractor.setInput(Direction.EAST);
        if (extractor.getInputSide() != Direction.WEST) {
            helper.fail("Clicking the current input did not flip it to the opposite side"); return;
        }
        helper.getLevel().setBlock(helper.absolutePos(CENTER),
                helper.getLevel().getBlockState(helper.absolutePos(CENTER)).setValue(CraneBlock.FACING, Direction.NORTH), 3);
        if (!((CraneBlock) CraneRegistration.CRANE_EXTRACTOR.get()).onToolUse(helper.getLevel(), player, helper.absolutePos(CENTER),
                Direction.NORTH, 0.5F, 0.5F, 0.5F, SpecialToolType.SCREWDRIVER)) {
            helper.fail("The screwdriver did not reach the crane"); return;
        }
        helper.succeed();
    }
}
