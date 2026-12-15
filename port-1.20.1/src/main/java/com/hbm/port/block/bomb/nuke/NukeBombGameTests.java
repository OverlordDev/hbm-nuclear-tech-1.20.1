package com.hbm.port.block.bomb.nuke;

import com.hbm.port.HbmPort;
import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.block.bomb.ExplosivesRegistration;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeTorex;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for nuclear bomb stage 1: registration and original block values, placement
 * facing, the component arming checks, the GUI/menu layouts, redstone and detonator ignition, the
 * exact per-bomb MK5 strength/speed/length/fallout and cloud parameters, the Ivy Mike two-stage
 * behaviour and the NBT/drop round trips.
 *
 * <p>Detonations happen far outside the game-test grid (y 200, index * 64 blocks apart) and every
 * assertion about the spawned explosion/cloud/item drops runs two ticks later, because 1.20.1 only
 * exposes freshly added entities through the level entity getter once the target chunk has ticked -
 * the same pattern the nuclear missile tests use. The entities are discarded in the first tick they
 * are visible, so no test can erase another test's structure.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class NukeBombGameTests {
    private static final int FAR_BASE = 512;
    private static final float EPSILON = 1.0E-4F;

    private record Blast(BlockPos pos, int radius) { }

    @GameTest(template = "empty")
    public static void bombsAndComponentsAreRegistered(GameTestHelper helper) {
        for (NukeBombKind kind : NukeBombKind.values()) {
            Block block = NukeBombRegistration.block(kind);
            if (block == Blocks.AIR
                    || !BuiltInRegistries.BLOCK.getKey(block).equals(id(kind.id()))) {
                helper.fail("Missing or misnamed bomb block " + kind.id()); return;
            }
            if (!(block instanceof NukeBombBlock bomb) || bomb.kind() != kind) {
                helper.fail(kind.id() + " is not a NukeBombBlock of its kind"); return;
            }
            if (block.getExplosionResistance() != 200F
                    || block.defaultBlockState().getDestroySpeed(helper.getLevel(), BlockPos.ZERO) != 5F) {
                helper.fail(kind.id() + " lost its original hardness 5 / resistance 200"); return;
            }
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(kind.id() + " is missing from the slice-local pickaxe tag"); return;
            }
            if (block.getLootTable().equals(BuiltInLootTables.EMPTY)) {
                helper.fail(kind.id() + " lost its self loot table"); return;
            }
            if (block.defaultBlockState().getValue(NukeBombBlock.FACING) != Direction.NORTH) {
                helper.fail(kind.id() + " default facing is not north"); return;
            }
            Item item = NukeBombRegistration.item(kind);
            if (item == null || !(item instanceof BlockItem)
                    || !new ItemStack(item).getDescriptionId().equals("block.hbm." + kind.id())) {
                helper.fail(kind.id() + " block item is missing or misnamed"); return;
            }
            if (BuiltInRegistries.BLOCK_ENTITY_TYPE.get(id("tileentity_" + kind.id()))
                    != NukeBombRegistration.entityType(kind)) {
                helper.fail(kind.id() + " block entity type is not registered under its original id"); return;
            }
            if (BuiltInRegistries.MENU.get(id(kind.id())) != NukeBombRegistration.menu(kind)) {
                helper.fail(kind.id() + " menu type is not registered under its original id"); return;
            }
            if (block.asItem() != item) {
                helper.fail(kind.id() + " item and block do not match"); return;
            }
        }
        Object[][] components = {
                {NukeBombRegistration.EARLY_LENSES.get(), "early_explosive_lenses", 64, Rarity.COMMON},
                {NukeBombRegistration.EXPLOSIVE_LENSES.get(), "explosive_lenses", 64, Rarity.COMMON},
                {NukeBombRegistration.GADGET_WIRING.get(), "gadget_wireing", 1, Rarity.COMMON},
                {NukeBombRegistration.GADGET_CORE.get(), "gadget_core", 1, Rarity.UNCOMMON},
                {NukeBombRegistration.BOY_SHIELDING.get(), "boy_shielding", 1, Rarity.COMMON},
                {NukeBombRegistration.BOY_TARGET.get(), "boy_target", 1, Rarity.UNCOMMON},
                {NukeBombRegistration.BOY_BULLET.get(), "boy_bullet", 1, Rarity.UNCOMMON},
                {NukeBombRegistration.BOY_PROPELLANT.get(), "boy_propellant", 1, Rarity.COMMON},
                {NukeBombRegistration.BOY_IGNITER.get(), "boy_igniter", 1, Rarity.COMMON},
                {NukeBombRegistration.MAN_IGNITER.get(), "man_igniter", 1, Rarity.COMMON},
                {NukeBombRegistration.MAN_CORE.get(), "man_core", 1, Rarity.UNCOMMON},
                {NukeBombRegistration.MIKE_CORE.get(), "mike_core", 1, Rarity.COMMON},
                {NukeBombRegistration.MIKE_DEUT.get(), "mike_deut", 1, Rarity.COMMON},
                {NukeBombRegistration.MIKE_COOLING_UNIT.get(), "mike_cooling_unit", 1, Rarity.COMMON}};
        for (Object[] component : components) {
            Item item = (Item) component[0];
            String id = (String) component[1];
            if (!BuiltInRegistries.ITEM.getKey(item).equals(id(id))) {
                helper.fail("Component " + id + " is not registered under its original id"); return;
            }
            if (item.getMaxStackSize() != (int) component[2]) {
                helper.fail("Component " + id + " lost its original stack size"); return;
            }
            if (item.getRarity(new ItemStack(item)) != component[3]) {
                helper.fail("Component " + id + " lost its original rarity"); return;
            }
        }
        if (NukeBombRegistration.creativeItems().size() != 18) {
            helper.fail("Expected 4 bombs + 14 components in the creative list, got "
                    + NukeBombRegistration.creativeItems().size()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void placementFacingMatchesTheOriginalMetadataTable(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        float[] yaws = {0F, 90F, 180F, 270F, 359F, -90F};
        Direction[] expected = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH,
                Direction.EAST, Direction.NORTH};
        int index = 0;
        for (NukeBombKind kind : NukeBombKind.values()) {
            for (int i = 0; i < yaws.length; i++) {
                BlockPos pos = far(index++, 0, 0, 0);
                player.setYRot(yaws[i]);
                ItemStack stack = new ItemStack(NukeBombRegistration.item(kind));
                BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                        stack, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                if (!((BlockItem) stack.getItem()).place(context).consumesAction()) {
                    helper.fail("Could not place " + kind.id() + " at " + pos + " with yaw " + yaws[i]);
                    return;
                }
                BlockState state = level.getBlockState(pos);
                if (!state.is(NukeBombRegistration.block(kind))) {
                    helper.fail("Placement did not create " + kind.id()); return;
                }
                if (state.getValue(NukeBombBlock.FACING) != expected[i]) {
                    helper.fail(kind.id() + " yaw " + yaws[i] + " produced "
                            + state.getValue(NukeBombBlock.FACING) + " instead of " + expected[i]); return;
                }
                level.removeBlock(pos, false);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armingRequiresTheExactOriginalComponents(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int index = 200;
        for (NukeBombKind kind : NukeBombKind.values()) {
            BlockPos pos = far(index++, 0, 0, 0);
            level.setBlockAndUpdate(pos, NukeBombRegistration.block(kind).defaultBlockState());
            if (!(level.getBlockEntity(pos) instanceof NukeBombEntity bomb)) {
                helper.fail("Missing block entity for " + kind.id()); return;
            }
            if (bomb.isReady() || bomb.isFilled()) {
                helper.fail(kind.id() + " is ready while empty"); return;
            }
            bomb.setItem(0, new ItemStack(Items.DIRT));
            if (bomb.isReady()) {
                helper.fail(kind.id() + " accepted a dirt block as a component"); return;
            }
            bomb.clearSlots();
            if (kind == NukeBombKind.MIKE) {
                bomb.setItem(5, new ItemStack(NukeBombRegistration.MIKE_CORE.get()));
                bomb.setItem(6, new ItemStack(NukeBombRegistration.MIKE_DEUT.get()));
                bomb.setItem(7, new ItemStack(NukeBombRegistration.MIKE_COOLING_UNIT.get()));
                if (bomb.isFilled()) {
                    helper.fail("Ivy Mike reported filled without its lenses and core"); return;
                }
                bomb.clearSlots();
            }
            arm(kind, bomb);
            if (!bomb.isReady()) {
                helper.fail(kind.id() + " did not arm with the original component set"); return;
            }
            if (bomb.isFilled()) {
                helper.fail(kind.id() + " reported filled without the Mike stage 2 parts"); return;
            }
            if (kind == NukeBombKind.MIKE) {
                bomb.setItem(5, new ItemStack(NukeBombRegistration.MIKE_CORE.get()));
                if (bomb.isFilled()) {
                    helper.fail("Ivy Mike reported filled with only one stage 2 part"); return;
                }
                bomb.setItem(6, new ItemStack(NukeBombRegistration.MIKE_DEUT.get()));
                if (bomb.isFilled()) {
                    helper.fail("Ivy Mike reported filled with only two stage 2 parts"); return;
                }
                bomb.setItem(7, new ItemStack(NukeBombRegistration.MIKE_COOLING_UNIT.get()));
                if (!bomb.isFilled()) {
                    helper.fail("Ivy Mike did not report filled with all stage 2 parts"); return;
                }
            }
            int expectedCount = kind == NukeBombKind.BOY ? 5 : 1;
            bomb.setItem(0, new ItemStack(bomb.getItem(0).getItem(), 5));
            if (bomb.getItem(0).getCount() != expectedCount) {
                helper.fail(kind.id() + " slot limit is not " + expectedCount); return;
            }
            bomb.clearSlots();
            level.removeBlock(pos, false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guiMenusMatchTheOriginalLayout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        Inventory inventory = player.getInventory();
        int index = 40;
        for (NukeBombKind kind : NukeBombKind.values()) {
            BlockPos pos = far(index++, 0, 0, 0);
            level.setBlockAndUpdate(pos, NukeBombRegistration.block(kind).defaultBlockState());
            if (!(level.getBlockEntity(pos) instanceof NukeBombEntity bomb)) {
                helper.fail("Missing block entity for " + kind.id()); return;
            }
            arm(kind, bomb);
            NukeBombMenu menu = new NukeBombMenu(0, inventory, bomb, kind);
            if (menu.slots.size() != kind.slots() + 36) {
                helper.fail(kind.id() + " menu has " + menu.slots.size() + " slots instead of "
                        + (kind.slots() + 36)); return;
            }
            if (!menu.ready()) {
                helper.fail(kind.id() + " menu does not see the armed state"); return;
            }
            int[][] bombSlots = slotTable(kind);
            for (int i = 0; i < kind.slots(); i++) {
                if (menu.getSlot(i).x != bombSlots[i][0] || menu.getSlot(i).y != bombSlots[i][1]) {
                    helper.fail(kind.id() + " slot " + i + " moved"); return;
                }
            }
            int inventoryY = kind == NukeBombKind.BOY ? 140 : kind == NukeBombKind.MIKE ? 135 : 84;
            if (menu.getSlot(kind.slots()).x != 8 || menu.getSlot(kind.slots()).y != inventoryY
                    || menu.getSlot(menu.slots.size() - 9).y != inventoryY + 58) {
                helper.fail(kind.id() + " player inventory offsets moved"); return;
            }
            if (!(bomb.getDisplayName().getContents() instanceof TranslatableContents title)
                    || !title.getKey().equals(kind.titleKey())) {
                helper.fail(kind.id() + " display name lost its original translation key"); return;
            }
            if (!menu.stillValid(player)) {
                player.moveTo(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
            }
            if (!menu.stillValid(player)) {
                helper.fail(kind.id() + " menu rejected a player next to the bomb"); return;
            }

            Item component = bomb.getItem(0).getItem();
            ItemStack moved = menu.quickMoveStack(player, 0);
            if (!moved.is(component)) {
                helper.fail(kind.id() + " shift-click out of a bomb slot failed"); return;
            }
            if (!bomb.getItem(0).isEmpty()) {
                helper.fail(kind.id() + " shift-click left the bomb slot occupied"); return;
            }
            if (countItem(inventory, component) == 0) {
                helper.fail(kind.id() + " shift-click did not reach the player inventory"); return;
            }
            ItemStack blocked = menu.quickMoveStack(player, kind.slots());
            if (!blocked.isEmpty() || countItem(inventory, component) == 0) {
                helper.fail(kind.id() + " shift-click into a bomb slot must do nothing"); return;
            }
            bomb.clearSlots();
            level.removeBlock(pos, false);
            clearInventory(inventory);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void redstoneIgnitesOnlyArmedBombs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<Blast> blasts = new ArrayList<>();
        int index = 60;
        for (NukeBombKind kind : NukeBombKind.values()) {
            BlockPos pos = far(index++, 0, 0, 0);
            level.setBlockAndUpdate(pos, NukeBombRegistration.block(kind).defaultBlockState());
            if (!(level.getBlockEntity(pos) instanceof NukeBombEntity bomb)) {
                helper.fail("Missing block entity for " + kind.id()); return;
            }
            level.setBlockAndUpdate(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            if (!level.getBlockState(pos).is(NukeBombRegistration.block(kind))) {
                helper.fail(kind.id() + " detonated without components"); return;
            }
            bomb.setItem(0, new ItemStack(NukeBombRegistration.EARLY_LENSES.get()));
            level.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
            if (!level.getBlockState(pos).is(NukeBombRegistration.block(kind))) {
                helper.fail(kind.id() + " detonated while only partly armed"); return;
            }
            arm(kind, bomb);
            level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
            if (!level.getBlockState(pos).isAir()) {
                helper.fail(kind.id() + " did not detonate from redstone while armed"); return;
            }
            blasts.add(new Blast(pos, kind.radius()));
            level.removeBlock(pos.east(), false);
        }
        for (Blast blast : blasts) assertExplosion(helper, level, blast);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eachBombSpawnsTheExactOriginalExplosion(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<Blast> blasts = new ArrayList<>();
        int index = 80;
        for (NukeBombKind kind : NukeBombKind.values()) {
            BlockPos pos = far(index++, 0, 0, 0);
            level.setBlockAndUpdate(pos, NukeBombRegistration.block(kind).defaultBlockState());
            if (!(level.getBlockEntity(pos) instanceof NukeBombEntity bomb)) {
                helper.fail("Missing block entity for " + kind.id()); return;
            }
            arm(kind, bomb);
            BombBlock.BombReturnCode code = ((BombBlock) NukeBombRegistration.block(kind)).explode(level, pos);
            if (code != BombBlock.BombReturnCode.DETONATED) {
                helper.fail(kind.id() + " did not detonate while armed: " + code); return;
            }
            if (!level.getBlockState(pos).isAir()) {
                helper.fail(kind.id() + " did not remove its block"); return;
            }
            blasts.add(new Blast(pos, kind.radius()));

            BlockPos empty = far(index++, 0, 0, 0);
            level.setBlockAndUpdate(empty, NukeBombRegistration.block(kind).defaultBlockState());
            BombBlock.BombReturnCode missing = ((BombBlock) NukeBombRegistration.block(kind)).explode(level, empty);
            if (missing != BombBlock.BombReturnCode.ERROR_MISSING_COMPONENT) {
                helper.fail(kind.id() + " unarmed return code is " + missing); return;
            }
            level.removeBlock(empty, false);
        }
        for (Blast blast : blasts) assertExplosion(helper, level, blast);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mikeUsesTheMikeRadiusForBothStages(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<Blast> blasts = new ArrayList<>();
        BlockPos stageOne = far(100, 0, 0, 0);
        level.setBlockAndUpdate(stageOne, NukeBombRegistration.block(NukeBombKind.MIKE).defaultBlockState());
        if (!(level.getBlockEntity(stageOne) instanceof NukeBombEntity first)) {
            helper.fail("Missing Ivy Mike block entity"); return;
        }
        arm(NukeBombKind.MIKE, first);
        if (!first.isReady() || first.isFilled()) {
            helper.fail("Ivy Mike stage 1 flags are wrong"); return;
        }
        if (((BombBlock) NukeBombRegistration.block(NukeBombKind.MIKE)).explode(level, stageOne)
                != BombBlock.BombReturnCode.DETONATED) {
            helper.fail("Stage 1 Ivy Mike did not detonate"); return;
        }
        blasts.add(new Blast(stageOne, NukeBombKind.MIKE.radius()));

        BlockPos stageTwo = far(101, 0, 0, 0);
        level.setBlockAndUpdate(stageTwo, NukeBombRegistration.block(NukeBombKind.MIKE).defaultBlockState());
        if (!(level.getBlockEntity(stageTwo) instanceof NukeBombEntity second)) {
            helper.fail("Missing Ivy Mike block entity"); return;
        }
        arm(NukeBombKind.MIKE, second);
        second.setItem(5, new ItemStack(NukeBombRegistration.MIKE_CORE.get()));
        second.setItem(6, new ItemStack(NukeBombRegistration.MIKE_DEUT.get()));
        second.setItem(7, new ItemStack(NukeBombRegistration.MIKE_COOLING_UNIT.get()));
        if (!second.isFilled()) {
            helper.fail("Ivy Mike stage 2 did not fill"); return;
        }
        if (((BombBlock) NukeBombRegistration.block(NukeBombKind.MIKE)).explode(level, stageTwo)
                != BombBlock.BombReturnCode.DETONATED) {
            helper.fail("Stage 2 Ivy Mike did not detonate"); return;
        }
        blasts.add(new Blast(stageTwo, NukeBombKind.MIKE.radius()));
        for (Blast blast : blasts) assertExplosion(helper, level, blast);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void detonatorTriggersOnlyArmedBombs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        BlockPos pos = far(110, 0, 0, 0);
        Block bombBlock = NukeBombRegistration.block(NukeBombKind.MAN);
        level.setBlockAndUpdate(pos, bombBlock.defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof NukeBombEntity bomb)) {
            helper.fail("Missing Fat Man block entity"); return;
        }
        ItemStack detonator = new ItemStack(ExplosivesRegistration.DETONATOR.get());
        CompoundTag link = detonator.getOrCreateTag();
        link.putInt("x", pos.getX());
        link.putInt("y", pos.getY());
        link.putInt("z", pos.getZ());
        player.setItemInHand(InteractionHand.MAIN_HAND, detonator);
        ExplosivesRegistration.DETONATOR.get().use(level, player, InteractionHand.MAIN_HAND);
        if (!level.getBlockState(pos).is(bombBlock)) {
            helper.fail("The detonator fired an unarmed bomb"); return;
        }
        arm(NukeBombKind.MAN, bomb);
        ExplosivesRegistration.DETONATOR.get().use(level, player, InteractionHand.MAIN_HAND);
        if (!level.getBlockState(pos).isAir()) {
            helper.fail("The linked detonator did not fire the armed bomb"); return;
        }
        helper.runAfterDelay(2, () -> {
            assertExplosion(helper, level, new Blast(pos, NukeBombKind.MAN.radius()));
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void nbtAndDropsSurvive(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        Block block = NukeBombRegistration.block(NukeBombKind.GADGET);
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof NukeBombEntity bomb)) {
            helper.fail("Missing Gadget block entity"); return;
        }
        arm(NukeBombKind.GADGET, bomb);
        bomb.setCustomName("Palace Sketcher");
        CompoundTag tag = bomb.saveWithFullMetadata();
        if (!tag.contains("Items") || !tag.getString("name").equals("Palace Sketcher")) {
            helper.fail("The bomb NBT lost its items or custom name"); return;
        }
        NukeBombEntity restored = new NukeBombEntity(pos, block.defaultBlockState());
        restored.load(tag);
        if (!restored.isReady() || !"Palace Sketcher".equals(restored.customName())
                || !restored.getItem(0).is(NukeBombRegistration.GADGET_WIRING.get())
                || !restored.getItem(5).is(NukeBombRegistration.GADGET_CORE.get())) {
            helper.fail("The bomb NBT did not round-trip"); return;
        }

        level.destroyBlock(pos, true);
        helper.runAfterDelay(2, () -> {
            List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4D));
            Item[] expected = {NukeBombRegistration.NUKE_GADGET_ITEM.get(),
                    NukeBombRegistration.GADGET_WIRING.get(), NukeBombRegistration.GADGET_CORE.get(),
                    NukeBombRegistration.EARLY_LENSES.get()};
            for (Item item : expected) {
                if (countItem(drops, item) < 1) {
                    StringBuilder seen = new StringBuilder();
                    for (ItemEntity drop : drops) seen.append(drop.getItem()).append(' ');
                    drops.forEach(ItemEntity::discard);
                    helper.fail("Breaking the bomb did not drop " + BuiltInRegistries.ITEM.getKey(item)
                            + "; drops=[" + seen + "]");
                    return;
                }
            }
            drops.forEach(ItemEntity::discard);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void nukeEntitiesBecomeVisibleAfterTheChunkTicks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = far(300, 0, 0, 0);
        level.getChunkAt(pos);
        int forceX = pos.getX() >> 4;
        int forceZ = pos.getZ() >> 4;
        level.setChunkForced(forceX, forceZ, true);
        NukeExplosion nuke = NukeExplosion.statFac(level, NukeBombKind.MAN.radius(),
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        boolean addedNuke = level.addFreshEntity(nuke);
        NukeTorex torex = NukeTorex.statFacStandard(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                NukeBombKind.MAN.radius());
        AABB diagBox = new AABB(pos).inflate(3D);
        int allNukeNow = 0; int allTorexNow = 0;
        for (net.minecraft.world.entity.Entity e : level.getAllEntities()) {
            if (e instanceof NukeExplosion) allNukeNow++;
            if (e instanceof NukeTorex) allTorexNow++;
        }
        System.out.println("NUKEVIS added=" + addedNuke + " nukeRemoved=" + nuke.isRemoved() + " torexRemoved=" + torex.isRemoved()
                + " nukePos=" + nuke.position() + " torexPos=" + torex.position()
                + " nowGec=" + level.getEntitiesOfClass(NukeExplosion.class, diagBox).size() + "/" + level.getEntitiesOfClass(NukeTorex.class, diagBox).size()
                + " nowAll=" + allNukeNow + "/" + allTorexNow + " hasChunk=" + level.getChunkSource().hasChunk(forceX, forceZ));
        helper.runAfterDelay(5, () -> {
            AABB box = new AABB(pos).inflate(3D);
            List<NukeExplosion> nukes = level.getEntitiesOfClass(NukeExplosion.class, box);
            List<NukeTorex> clouds = level.getEntitiesOfClass(NukeTorex.class, box);
            int allNuke = 0; int allTorex = 0;
            for (net.minecraft.world.entity.Entity e : level.getAllEntities()) {
                if (e instanceof NukeExplosion) allNuke++;
                if (e instanceof NukeTorex) allTorex++;
            }
            System.out.println("NUKEVIS delayed nukeRemoved=" + nuke.isRemoved() + " nukeTick=" + nuke.tickCount
                    + " torexRemoved=" + torex.isRemoved() + " torexTick=" + torex.tickCount
                    + " gec=" + nukes.size() + "/" + clouds.size() + " all=" + allNuke + "/" + allTorex
                    + " nukePos=" + nuke.position() + " torexPos=" + torex.position());
            level.setChunkForced(forceX, forceZ, false);
            nukes.forEach(NukeExplosion::discard);
            clouds.forEach(NukeTorex::discard);
            nuke.discard();
            if (nukes.size() != 1 || clouds.size() != 1) {
                helper.fail("Directly spawned nuke entities are not visible: " + nukes.size()
                        + " explosions, " + clouds.size() + " clouds"); return;
            }
            helper.succeed();
        });
    }

    /* ------------------------------------------------------------------ helpers */

    private static void assertExplosion(GameTestHelper helper, ServerLevel level, Blast blast) {
        BlockPos pos = blast.pos();
        int radius = blast.radius();
        AABB box = new AABB(pos).inflate(3D);
        List<NukeExplosion> nukes = level.getEntitiesOfClass(NukeExplosion.class, box);
        List<NukeTorex> clouds = level.getEntitiesOfClass(NukeTorex.class, box);
        int strength = radius * 2;
        boolean correct = nukes.size() == 1 && clouds.size() == 1;
        NukeExplosion nuke = correct ? nukes.get(0) : null;
        if (correct && (nuke.strength != strength || nuke.length != strength / 2
                || nuke.speed != (int) Math.ceil(100_000D / strength) || !nuke.fallout
                || nuke.falloutAdd != 0)) {
            correct = false;
        }
        if (correct && (Math.abs(nuke.getX() - (pos.getX() + 0.5D)) > EPSILON
                || Math.abs(nuke.getY() - (pos.getY() + 0.5D)) > EPSILON
                || Math.abs(nuke.getZ() - (pos.getZ() + 0.5D)) > EPSILON)) {
            correct = false;
        }
        float expectedScale = radius == 120
                ? 1.5F
                : (float) Math.max(0.5D, Math.min(5D, NukeTorex.squirt(radius * 0.01D) * 1.5D));
        NukeTorex cloud = correct ? clouds.get(0) : null;
        if (correct && (Math.abs(cloud.getScale() - expectedScale) > EPSILON
                || (radius == 120 && Math.abs(cloud.getY() - (pos.getY() + 1.0D)) > EPSILON))) {
            correct = false;
        }
        nukes.forEach(NukeExplosion::discard);
        clouds.forEach(NukeTorex::discard);
        if (nukes.size() != 1 || clouds.size() != 1) {
            StringBuilder seen = new StringBuilder();
            for (Entity entity : level.getEntitiesOfClass(Entity.class, box)) {
                seen.append(entity.getClass().getSimpleName()).append('@').append(entity.position()).append(' ');
            }
            helper.fail("Expected one MK5 explosion and one cloud, got " + nukes.size()
                    + " and " + clouds.size() + "; block=" + level.getBlockState(pos)
                    + "; entities=[" + seen + "]");
        } else if (!correct) {
            helper.fail("Explosion or cloud parameters do not match radius " + radius);
        }
    }

    private static void arm(NukeBombKind kind, Container container) {
        switch (kind) {
            case GADGET -> {
                for (int i = 1; i <= 4; i++) container.setItem(i, stack(NukeBombRegistration.EARLY_LENSES.get()));
                container.setItem(0, new ItemStack(NukeBombRegistration.GADGET_WIRING.get()));
                container.setItem(5, new ItemStack(NukeBombRegistration.GADGET_CORE.get()));
            }
            case BOY -> {
                container.setItem(0, new ItemStack(NukeBombRegistration.BOY_SHIELDING.get()));
                container.setItem(1, new ItemStack(NukeBombRegistration.BOY_TARGET.get()));
                container.setItem(2, new ItemStack(NukeBombRegistration.BOY_BULLET.get()));
                container.setItem(3, new ItemStack(NukeBombRegistration.BOY_PROPELLANT.get()));
                container.setItem(4, new ItemStack(NukeBombRegistration.BOY_IGNITER.get()));
            }
            case MAN -> {
                for (int i = 1; i <= 4; i++) container.setItem(i, stack(NukeBombRegistration.EARLY_LENSES.get()));
                container.setItem(0, new ItemStack(NukeBombRegistration.MAN_IGNITER.get()));
                container.setItem(5, new ItemStack(NukeBombRegistration.MAN_CORE.get()));
            }
            case MIKE -> {
                for (int i = 0; i <= 3; i++) container.setItem(i, stack(NukeBombRegistration.EXPLOSIVE_LENSES.get()));
                container.setItem(4, new ItemStack(NukeBombRegistration.MAN_CORE.get()));
            }
        }
    }

    private static ItemStack stack(Item item) { return new ItemStack(item); }

    private static int[][] slotTable(NukeBombKind kind) {
        return switch (kind) {
            case GADGET, MAN -> new int[][]{{26, 35}, {8, 17}, {44, 17}, {8, 53}, {44, 53}, {98, 35}};
            case BOY -> new int[][]{{26, 36}, {44, 36}, {62, 36}, {80, 36}, {98, 36}};
            case MIKE -> new int[][]{{26, 83}, {26, 101}, {44, 83}, {44, 101}, {39, 35}, {98, 91},
                    {116, 91}, {134, 91}};
        };
    }

    private static int countItem(Inventory inventory, Item item) {
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static int countItem(List<ItemEntity> entities, Item item) {
        int count = 0;
        for (ItemEntity entity : entities) {
            if (entity.getItem().is(item)) count += entity.getItem().getCount();
        }
        return count;
    }

    private static void clearInventory(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) inventory.setItem(i, ItemStack.EMPTY);
    }

    private static BlockPos far(int index, int x, int y, int z) {
        return new BlockPos(FAR_BASE + index * 64 + x, 200 + y, FAR_BASE + z);
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
