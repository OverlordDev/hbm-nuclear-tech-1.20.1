package com.hbm.port.block.bomb.multi;

import com.hbm.port.HbmPort;
import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.block.bomb.ExplosivesRegistration;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeTorex;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.Guns8Registration;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.util.MutableHashedLinkedMap;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the multi purpose bomb ({@code bomb_multi}): registration and original block
 * values, placement facing, the TNT casing gate, the complete 7 x 7 payload table, the GUI/menu
 * layout, redstone/detonator ignition without any fuse delay, the secondary effects (cluster
 * bullets, fire sphere, poison waste sphere, chlorine mist), the chlorine mist damage behaviour and
 * the NBT/drop round trips.
 *
 * <p>Detonations happen far outside the game-test grid (y 200, 96 blocks apart) and every assertion
 * about freshly spawned entities runs two ticks later, because 1.20.1 only exposes freshly added
 * entities through the level entity getter once the target chunk ticks - the same pattern the nuke
 * bomb tests use. Spawned bullets and mist entities are discarded at the first observation, so no
 * test can erase another test's structure.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class BombMultiGameTests {
    /** Own far region: none of the other slices uses 300,000. */
    private static final int FAR_BASE = 300_000;
    private static final int FAR_STEP = 96;
    private static final float EPSILON = 1.0E-4F;

    /* ------------------------------------------------------------------ registration */

    @GameTest(template = "empty")
    public static void bombMultiIsRegisteredWithOriginalValues(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Block block = BombMultiRegistration.BOMB_MULTI.get();
        if (block == Blocks.AIR || !BuiltInRegistries.BLOCK.getKey(block).equals(id("bomb_multi"))) {
            helper.fail("Missing or misnamed bomb_multi block"); return;
        }
        if (!(block instanceof BombMultiBlock)) {
            helper.fail("bomb_multi is not a BombMultiBlock"); return;
        }
        BlockPos probe = helper.absolutePos(new BlockPos(1, 1, 1));
        if (block.defaultBlockState().getDestroySpeed(level, probe) != 0.0F) {
            helper.fail("bomb_multi hardness must be 0.0F (ModBlocks never called setHardness)"); return;
        }
        if (block.getExplosionResistance() != 200.0F) {
            helper.fail("bomb_multi resistance must be 200.0F"); return;
        }
        if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("bomb_multi is missing from the slice-local pickaxe tag"); return;
        }
        if (block.getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("bomb_multi lost its self loot table"); return;
        }
        if (block.defaultBlockState().getValue(BombMultiBlock.FACING) != Direction.NORTH) {
            helper.fail("bomb_multi default facing is not north"); return;
        }
        VoxelShape shape = block.defaultBlockState().getShape(level, probe);
        VoxelShape collision = block.defaultBlockState().getCollisionShape(level, probe);
        if (Math.abs(shape.max(Direction.Axis.Y) - 0.5D) > 1.0E-6D
                || Math.abs(collision.max(Direction.Axis.Y) - 0.5D) > 1.0E-6D
                || Math.abs(shape.max(Direction.Axis.X) - 1.0D) > 1.0E-6D) {
            helper.fail("bomb_multi lost its 8/16 high, full-footprint shape"); return;
        }
        Item item = BombMultiRegistration.BOMB_MULTI_ITEM.get();
        if (!(item instanceof BlockItem) || block.asItem() != item
                || !new ItemStack(item).getDescriptionId().equals("block.hbm.bomb_multi")) {
            helper.fail("bomb_multi block item is missing or misnamed"); return;
        }
        if (BuiltInRegistries.BLOCK_ENTITY_TYPE.get(id("tileentity_bombmulti"))
                != BombMultiRegistration.BOMB_MULTI_ENTITY.get()) {
            helper.fail("block entity type is not registered under tileentity_bombmulti"); return;
        }
        if (BuiltInRegistries.MENU.get(id("bomb_multi")) != BombMultiRegistration.BOMB_MULTI_MENU.get()) {
            helper.fail("menu type is not registered under bomb_multi"); return;
        }
        if (BuiltInRegistries.ENTITY_TYPE.get(id("entity_chlorine_mist"))
                != BombMultiRegistration.CHLORINE_MIST.get()) {
            helper.fail("chlorine mist entity type is not registered"); return;
        }
        for (String name : new String[]{"pellet_cluster", "powder_fire", "powder_poison", "pellet_gas"}) {
            if (MissingItems2Registration.item(name) == null) {
                helper.fail("Payload component " + name + " is missing from the port"); return;
            }
        }
        if (Blocks.TNT.asItem() != Items.TNT) {
            helper.fail("Blocks.TNT is no longer Items.TNT"); return;
        }
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(CreativeModeTabs.COMBAT);
        MutableHashedLinkedMap<ItemStack, CreativeModeTab.TabVisibility> entries = new MutableHashedLinkedMap<>();
        BuildCreativeModeTabContentsEvent event = new BuildCreativeModeTabContentsEvent(tab,
                CreativeModeTabs.COMBAT, new CreativeModeTab.ItemDisplayParameters(
                FeatureFlags.DEFAULT_FLAGS, false, level.registryAccess()), entries);
        BombMultiRegistration.addCreativeItems(event);
        boolean accepted = false;
        for (Map.Entry<ItemStack, CreativeModeTab.TabVisibility> entry : event.getEntries()) {
            if (entry.getKey().is(item)) accepted = true;
        }
        if (!accepted) {
            helper.fail("bomb_multi is missing from the COMBAT creative tab"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void placementFacingMatchesOriginalMetadataTable(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        float[] yaws = {0F, 90F, 180F, 270F, 359F, -90F};
        // onBlockPlacedBy: floor(yaw * 4 / 360 + 0.5) & 3 -> metadata 5, 3, 4, 2.
        Direction[] expected = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH,
                Direction.EAST, Direction.NORTH};
        for (int i = 0; i < yaws.length; i++) {
            BlockPos pos = far(1 + i, 0, 0, 0);
            player.setYRot(yaws[i]);
            ItemStack stack = new ItemStack(BombMultiRegistration.BOMB_MULTI_ITEM.get());
            BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                    stack, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            if (!((BlockItem) stack.getItem()).place(context).consumesAction()) {
                helper.fail("Could not place bomb_multi with yaw " + yaws[i]); return;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.is(BombMultiRegistration.BOMB_MULTI.get())
                    || state.getValue(BombMultiBlock.FACING) != expected[i]) {
                helper.fail("yaw " + yaws[i] + " produced " + state + " instead of facing " + expected[i]);
                return;
            }
            if (!(level.getBlockEntity(pos) instanceof BombMultiEntity)) {
                helper.fail("Placed bomb_multi has no BombMultiEntity"); return;
            }
            level.removeBlock(pos, false);
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ components and payloads */

    @GameTest(template = "empty")
    public static void componentGatingMatchesOriginalIsLoaded(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = far(10, 0, 0, 0);
        BombMultiEntity bomb = placeBomb(helper, level, pos);
        if (bomb == null) return;

        if (bomb.getContainerSize() != 6 || bomb.getMaxStackSize() != 1) {
            helper.fail("BombMultiEntity must have 6 slots and stack limit 1"); return;
        }
        if (bomb.isLoaded() || !bomb.isEmpty()) {
            helper.fail("Empty bomb must not be loaded"); return;
        }
        bomb.setItem(0, new ItemStack(Items.TNT));
        bomb.setItem(1, new ItemStack(Items.TNT));
        bomb.setItem(3, new ItemStack(Items.TNT));
        if (bomb.isLoaded()) {
            helper.fail("Three TNT blocks must not load the bomb"); return;
        }
        bomb.setItem(4, new ItemStack(Items.TNT));
        if (!bomb.isLoaded()) {
            helper.fail("TNT in slots 0, 1, 3, 4 must load the bomb even with empty payload slots"); return;
        }
        if (bomb.return2type() != 0 || bomb.return5type() != 0) {
            helper.fail("Empty payload slots must read as type 0"); return;
        }
        // Every one of the four casing slots is required.
        for (int required : BombMultiLogic.TNT_SLOTS) {
            ItemStack saved = bomb.getItem(required);
            bomb.setItem(required, new ItemStack(Items.DIRT));
            if (bomb.isLoaded()) {
                helper.fail("Dirt in casing slot " + required + " still loaded the bomb"); return;
            }
            bomb.setItem(required, ItemStack.EMPTY);
            if (bomb.isLoaded()) {
                helper.fail("An empty casing slot " + required + " still loaded the bomb"); return;
            }
            bomb.setItem(required, saved);
            if (!bomb.isLoaded()) {
                helper.fail("Restoring casing slot " + required + " did not reload the bomb"); return;
            }
        }
        // Payload items in the other two slots never count as casing.
        bomb.setItem(4, ItemStack.EMPTY);
        bomb.setItem(2, new ItemStack(Items.TNT));
        bomb.setItem(5, new ItemStack(Items.TNT));
        if (bomb.isLoaded()) {
            helper.fail("TNT in payload slots 2/5 must not substitute for casing slot 4"); return;
        }
        bomb.setItem(4, new ItemStack(Items.TNT));
        // Stack limit 1 is enforced on insertion.
        bomb.setItem(0, new ItemStack(Items.TNT, 5));
        if (bomb.getItem(0).getCount() != 1) {
            helper.fail("Slot stack limit is not 1, got " + bomb.getItem(0).getCount()); return;
        }
        // GUI placement is allowed; automation is not exposed at all.
        if (!bomb.canPlaceItem(0, new ItemStack(Items.DIRT)) || bomb.getItem(0).getCount() != 1) {
            helper.fail("canPlaceItem must stay true for the GUI"); return;
        }
        bomb.clearSlots();
        if (bomb.isLoaded() || !bomb.isEmpty()) {
            helper.fail("clearSlots must empty all six slots"); return;
        }
        level.removeBlock(pos, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void payloadTypesAndBlastTableMatchOriginal(GameTestHelper helper) {
        // return2type()/return5type(): gunpowder 1, TNT 2, pellet_cluster 3, powder_fire 4,
        // powder_poison 5, pellet_gas 6, everything else 0.
        Object[][] typeTable = {
                {ItemStack.EMPTY, 0},
                {new ItemStack(Items.GUNPOWDER), 1},
                {new ItemStack(Items.TNT), 2},
                {new ItemStack(MissingItems2Registration.item("pellet_cluster")), 3},
                {new ItemStack(MissingItems2Registration.item("powder_fire")), 4},
                {new ItemStack(MissingItems2Registration.item("powder_poison")), 5},
                {new ItemStack(MissingItems2Registration.item("pellet_gas")), 6},
                {new ItemStack(Items.DIRT), 0},
                {new ItemStack(Items.STONE), 0}};
        for (Object[] row : typeTable) {
            ItemStack stack = (ItemStack) row[0];
            int expected = (int) row[1];
            for (int slot : new int[]{BombMultiLogic.PAYLOAD_SLOT_A, BombMultiLogic.PAYLOAD_SLOT_B}) {
                Container container = new SimpleContainer(6);
                container.setItem(slot, stack.copy());
                int actual = BombMultiLogic.payloadType(container, slot);
                if (actual != expected) {
                    helper.fail("Payload slot " + slot + " with " + stack + " read as type " + actual
                            + " instead of " + expected); return;
                }
            }
        }

        // The two switches of igniteTestBomb over all 7 x 7 payload combinations.
        float[] blastBonus = {0F, 1.0F, 4.0F, 0F, 0F, 0F, 0F};
        int[] cluster = {0, 0, 0, 50, 0, 0, 0};
        int[] fire = {0, 0, 0, 0, 10, 0, 0};
        int[] poison = {0, 0, 0, 0, 0, 15, 0};
        int[] gas = {0, 0, 0, 0, 0, 0, 50};
        for (int type2 = 0; type2 <= 6; type2++) {
            for (int type5 = 0; type5 <= 6; type5++) {
                Container container = new SimpleContainer(6);
                for (int casing : BombMultiLogic.TNT_SLOTS) container.setItem(casing, new ItemStack(Items.TNT));
                container.setItem(2, BombMultiLogic.stackForType(type2));
                container.setItem(5, BombMultiLogic.stackForType(type5));
                BombMultiLogic.Payload payload = BombMultiLogic.payload(container);
                float expectedExplosion = 8.0F + blastBonus[type2] + blastBonus[type5];
                int expectedCluster = cluster[type2] + cluster[type5];
                int expectedFire = fire[type2] + fire[type5];
                int expectedPoison = poison[type2] + poison[type5];
                int expectedGas = gas[type2] + gas[type5];
                if (Math.abs(payload.explosionValue() - expectedExplosion) > EPSILON
                        || payload.clusterCount() != expectedCluster || payload.fireRadius() != expectedFire
                        || payload.poisonRadius() != expectedPoison || payload.gasCloud() != expectedGas) {
                    helper.fail("Payload (" + type2 + "," + type5 + ") gave " + payload + " instead of "
                            + new BombMultiLogic.Payload(expectedExplosion, expectedCluster, expectedFire,
                            expectedPoison, expectedGas)); return;
                }
            }
        }

        // Named reference cases.
        expectPayload(helper, 0, 0, 8.0F, 0, 0, 0, 0);
        expectPayload(helper, 1, 2, 13.0F, 0, 0, 0, 0);
        expectPayload(helper, 2, 2, 16.0F, 0, 0, 0, 0);
        expectPayload(helper, 3, 3, 8.0F, 100, 0, 0, 0);
        expectPayload(helper, 4, 4, 8.0F, 0, 20, 0, 0);
        expectPayload(helper, 5, 5, 8.0F, 0, 0, 30, 0);
        expectPayload(helper, 6, 6, 8.0F, 0, 0, 0, 100);

        if (Math.abs(BombMultiLogic.EXPLOSION_BASE_VALUE - 8.0F) > EPSILON
                || Math.abs(BombMultiEffects.mistWidth(50) - 15.0F) > EPSILON
                || Math.abs(BombMultiEffects.mistHeight(50) - 7.5F) > EPSILON
                || Math.abs(BombMultiEffects.mistWidth(100) - 30.0F) > EPSILON
                || Math.abs(BombMultiEffects.mistHeight(100) - 15.0F) > EPSILON) {
            helper.fail("Base explosion or mist area formulas changed"); return;
        }

        // GUIBombMulti indicator rows: matching type -> type - 1, mismatch -> row 7, type 0 -> none.
        if (BombMultiLogic.indicatorRow(0, 0) != -1 || BombMultiLogic.indicatorRow(1, 1) != 0
                || BombMultiLogic.indicatorRow(2, 2) != 1 || BombMultiLogic.indicatorRow(3, 3) != 2
                || BombMultiLogic.indicatorRow(4, 4) != 3 || BombMultiLogic.indicatorRow(5, 5) != 4
                || BombMultiLogic.indicatorRow(6, 6) != 5 || BombMultiLogic.indicatorRow(1, 6) != 7
                || BombMultiLogic.indicatorRow(0, 3) != 7) {
            helper.fail("GUI payload indicator row table changed"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ GUI */

    @GameTest(template = "empty")
    public static void guiMenusMatchOriginalLayout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        Inventory inventory = player.getInventory();
        BlockPos pos = far(12, 0, 0, 0);
        BombMultiEntity bomb = placeBomb(helper, level, pos);
        if (bomb == null) return;
        bomb.setItem(0, new ItemStack(Items.TNT));
        bomb.setItem(1, new ItemStack(Items.TNT));
        bomb.setItem(2, new ItemStack(MissingItems2Registration.item("pellet_gas")));
        bomb.setItem(3, new ItemStack(Items.TNT));
        bomb.setItem(4, new ItemStack(Items.TNT));
        bomb.setItem(5, new ItemStack(Items.GUNPOWDER));

        BombMultiMenu menu = new BombMultiMenu(0, inventory, bomb);
        if (menu.slots.size() != 42) {
            helper.fail("Menu has " + menu.slots.size() + " slots instead of 42"); return;
        }
        int[][] bombSlots = {{44, 26}, {62, 26}, {80, 26}, {44, 44}, {62, 44}, {80, 44}};
        for (int i = 0; i < 6; i++) {
            if (menu.getSlot(i).x != bombSlots[i][0] || menu.getSlot(i).y != bombSlots[i][1]) {
                helper.fail("Bomb slot " + i + " moved to (" + menu.getSlot(i).x + ","
                        + menu.getSlot(i).y + ")"); return;
            }
        }
        // Player inventory: rows at y = 84 + i*18, hotbar at y = 142.
        for (int i = 0; i < 27; i++) {
            int expectedX = 8 + (i % 9) * 18;
            int expectedY = 84 + (i / 9) * 18;
            if (menu.getSlot(6 + i).x != expectedX || menu.getSlot(6 + i).y != expectedY) {
                helper.fail("Player inventory slot " + i + " moved"); return;
            }
        }
        for (int i = 0; i < 9; i++) {
            if (menu.getSlot(33 + i).x != 8 + i * 18 || menu.getSlot(33 + i).y != 142) {
                helper.fail("Hotbar slot " + i + " moved"); return;
            }
        }
        if (!menu.isLoaded() || menu.payloadType(2) != BombMultiLogic.TYPE_GAS
                || menu.payloadType(5) != BombMultiLogic.TYPE_GUNPOWDER) {
            helper.fail("Menu does not mirror the bomb payload state"); return;
        }
        if (Math.abs(menu.payload().explosionValue() - 9.0F) > EPSILON || menu.payload().gasCloud() != 50) {
            helper.fail("Menu payload does not match the bomb slots"); return;
        }
        if (!(bomb.getDisplayName().getContents() instanceof TranslatableContents title)
                || !title.getKey().equals("container.hbm.bomb_multi")) {
            helper.fail("Bomb display name lost its container.hbm.bomb_multi key"); return;
        }
        bomb.setCustomName("Big Boom");
        if (!bomb.getDisplayName().getString().equals("Big Boom")) {
            helper.fail("Custom bomb name is not used as the GUI title"); return;
        }
        // stillValid: within 8 blocks of the block centre.
        player.moveTo(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        if (!menu.stillValid(player)) {
            helper.fail("Menu rejected a player standing on the bomb"); return;
        }
        player.moveTo(pos.getX() + 9.0D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        if (menu.stillValid(player)) {
            helper.fail("Menu accepted a player more than 8 blocks away"); return;
        }
        // Shift-click: bomb slot -> player inventory works; player slot -> bomb does nothing.
        ItemStack moved = menu.quickMoveStack(player, 2);
        if (!moved.is(MissingItems2Registration.item("pellet_gas")) || !bomb.getItem(2).isEmpty()
                || countItem(inventory, MissingItems2Registration.item("pellet_gas")) != 1) {
            helper.fail("Shift-click out of a bomb slot failed"); return;
        }
        ItemStack blocked = menu.quickMoveStack(player, 6);
        if (!blocked.isEmpty() || !menu.quickMoveStack(player, 7).isEmpty()
                || countItem(inventory, MissingItems2Registration.item("pellet_gas")) != 1) {
            helper.fail("Shift-click from the player inventory into the bomb must do nothing"); return;
        }
        // Client-side factory (no block entity): same 42 slots, same slot limit.
        BombMultiMenu clientMenu = new BombMultiMenu(0, inventory);
        if (clientMenu.slots.size() != 42 || clientMenu.container().getMaxStackSize() != 1) {
            helper.fail("Client-side bomb menu layout or slot limit changed"); return;
        }
        // Right-click opens the GUI, sneaking passes.
        BombMultiBlock block = (BombMultiBlock) BombMultiRegistration.BOMB_MULTI.get();
        if (block.use(level.getBlockState(pos), level, pos, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false))
                == net.minecraft.world.InteractionResult.PASS) {
            helper.fail("Non-sneaking right-click must open the GUI, not pass"); return;
        }
        player.setShiftKeyDown(true);
        if (block.use(level.getBlockState(pos), level, pos, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false))
                != net.minecraft.world.InteractionResult.PASS) {
            helper.fail("Sneaking right-click must pass"); return;
        }
        player.setShiftKeyDown(false);
        level.removeBlock(pos, false);
        clearInventory(inventory);
        helper.succeed();
    }

    /* ------------------------------------------------------------------ ignition */

    @GameTest(template = "empty")
    public static void redstoneIgnitesOnlyLoadedBombs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // 1. Unloaded bomb survives a redstone block.
        BlockPos unloadedPos = far(20, 0, 0, 0);
        BombMultiEntity unloaded = placeBomb(helper, level, unloadedPos);
        if (unloaded == null) return;
        level.setBlockAndUpdate(unloadedPos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        if (!level.getBlockState(unloadedPos).is(BombMultiRegistration.BOMB_MULTI.get())) {
            helper.fail("An empty bomb detonated from redstone"); return;
        }
        level.removeBlock(unloadedPos.east(), false);
        level.removeBlock(unloadedPos, false);

        // 2. Partly loaded bomb survives until the fourth TNT is placed.
        BlockPos partialPos = far(21, 0, 0, 0);
        BombMultiEntity partial = placeBomb(helper, level, partialPos);
        if (partial == null) return;
        forceLoad(level, partialPos);
        partial.setItem(0, new ItemStack(Items.TNT));
        partial.setItem(1, new ItemStack(Items.TNT));
        partial.setItem(3, new ItemStack(Items.TNT));
        level.setBlockAndUpdate(partialPos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(partialPos.above(), Blocks.STONE.defaultBlockState());
        if (!level.getBlockState(partialPos).is(BombMultiRegistration.BOMB_MULTI.get())) {
            helper.fail("A partly loaded bomb detonated from redstone"); return;
        }
        level.setBlockAndUpdate(partialPos.above(), Blocks.AIR.defaultBlockState());
        if (!level.getBlockState(partialPos).is(BombMultiRegistration.BOMB_MULTI.get())) {
            helper.fail("A neighbour update detonated the bomb without its fourth TNT"); return;
        }
        partial.setItem(4, new ItemStack(Items.TNT));
        partial.setItem(2, new ItemStack(MissingItems2Registration.item("pellet_gas")));
        partial.setItem(5, new ItemStack(Items.GUNPOWDER));
        BlockPos blastProbe = partialPos.offset(0, 0, 2);
        level.setBlockAndUpdate(blastProbe, Blocks.STONE.defaultBlockState());
        // The still-powered bomb is now loaded: a neighbour update ignites it immediately.
        level.setBlockAndUpdate(partialPos.above(), Blocks.STONE.defaultBlockState());
        if (!level.getBlockState(partialPos).isAir()) {
            helper.fail("The loaded bomb did not detonate from redstone"); return;
        }
        // 3. The 9.0F blast (8.0F base + 1.0F gunpowder) reaches a stone block two blocks away.
        if (!level.getBlockState(blastProbe).isAir()) {
            helper.fail("The 9.0F redstone blast did not destroy the stone probe 2 blocks away"); return;
        }
        helper.runAfterDelay(2, () -> {
            releaseForceLoad(level, partialPos);
            List<ChlorineMistEntity> mists = level.getEntitiesOfClass(ChlorineMistEntity.class,
                    new AABB(partialPos).inflate(4D));
            if (mists.size() != 1) {
                helper.fail("Redstone detonation with a gas payload spawned " + mists.size()
                        + " chlorine mist entities instead of 1"); return;
            }
            ChlorineMistEntity mist = mists.get(0);
            boolean ok = Math.abs(mist.getWidth() - 15.0F) < EPSILON
                    && Math.abs(mist.getHeight() - 7.5F) < EPSILON
                    && mist.getDuration() == 150
                    && Math.abs(mist.getX() - (partialPos.getX() + 0.5D)) < EPSILON
                    && Math.abs(mist.getY() - (partialPos.getY() + 0.5D)) < EPSILON
                    && Math.abs(mist.getZ() - (partialPos.getZ() + 0.5D)) < EPSILON;
            mists.forEach(ChlorineMistEntity::discard);
            List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(partialPos).inflate(5D));
            int leaked = countBombComponents(drops);
            drops.forEach(ItemEntity::discard);
            if (!ok) {
                helper.fail("Chlorine mist area/position/duration does not match gasCloud 50"); return;
            }
            if (leaked != 0) {
                helper.fail("Detonation dropped " + leaked + " bomb components"); return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void detonatorAndExplodeUseOriginalReturnCodes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        Block block = BombMultiRegistration.BOMB_MULTI.get();
        BombBlock bombBlock = (BombBlock) block;

        // Unloaded: explode() and the detonator both refuse.
        BlockPos emptyPos = far(30, 0, 0, 0);
        if (placeBomb(helper, level, emptyPos) == null) return;
        if (bombBlock.explode(level, emptyPos) != BombBlock.BombReturnCode.ERROR_MISSING_COMPONENT) {
            helper.fail("Unloaded explode() must return ERROR_MISSING_COMPONENT"); return;
        }
        if (bombBlock.explode(level, emptyPos.offset(30, 0, 0)) != BombBlock.BombReturnCode.ERROR_MISSING_COMPONENT) {
            helper.fail("explode() on a non-bomb position must return ERROR_MISSING_COMPONENT"); return;
        }
        ItemStack detonator = new ItemStack(ExplosivesRegistration.DETONATOR.get());
        CompoundTag link = detonator.getOrCreateTag();
        link.putInt("x", emptyPos.getX());
        link.putInt("y", emptyPos.getY());
        link.putInt("z", emptyPos.getZ());
        player.setItemInHand(InteractionHand.MAIN_HAND, detonator);
        ExplosivesRegistration.DETONATOR.get().use(level, player, InteractionHand.MAIN_HAND);
        if (!level.getBlockState(emptyPos).is(block)) {
            helper.fail("The detonator fired an unloaded bomb"); return;
        }
        level.removeBlock(emptyPos, false);

        // Loaded with TNT in both payload slots: 16.0F, instant, no MK5, no cluster, no mist.
        BlockPos maxPos = far(31, 0, 0, 0);
        BombMultiEntity maxBomb = placeBomb(helper, level, maxPos);
        if (maxBomb == null) return;
        forceLoad(level, maxPos);
        armTntCasing(maxBomb);
        maxBomb.setItem(2, new ItemStack(Items.TNT));
        maxBomb.setItem(5, new ItemStack(Items.TNT));
        BlockPos nearStone = maxPos.offset(2, 0, 0);
        BlockPos obsidianProbe = maxPos.offset(0, 0, 2);
        BlockPos farStone = maxPos.offset(40, 0, 0);
        level.setBlockAndUpdate(nearStone, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(obsidianProbe, Blocks.OBSIDIAN.defaultBlockState());
        level.setBlockAndUpdate(farStone, Blocks.STONE.defaultBlockState());
        if (bombBlock.explode(level, maxPos) != BombBlock.BombReturnCode.DETONATED) {
            helper.fail("Loaded explode() must return DETONATED"); return;
        }
        // No fuse: the block is already gone in the same tick.
        if (!level.getBlockState(maxPos).isAir() || level.getBlockEntity(maxPos) != null) {
            helper.fail("explode() must remove the bomb and its block entity immediately"); return;
        }
        if (!level.getBlockState(nearStone).isAir()) {
            helper.fail("The bomb blast did not destroy a stone block 2 blocks away"); return;
        }
        if (!level.getBlockState(obsidianProbe).is(Blocks.OBSIDIAN)) {
            helper.fail("The bomb blast destroyed an obsidian probe - strength is too high"); return;
        }
        if (!level.getBlockState(farStone).is(Blocks.STONE)) {
            helper.fail("The bomb blast reached 40 blocks"); return;
        }
        level.removeBlock(obsidianProbe, false);
        level.removeBlock(farStone, false);

        // Loaded with cluster in both payload slots, triggered through the detonator: 100 bullets.
        BlockPos clusterPos = far(32, 0, 0, 0);
        BombMultiEntity clusterBomb = placeBomb(helper, level, clusterPos);
        if (clusterBomb == null) return;
        forceLoad(level, clusterPos);
        armTntCasing(clusterBomb);
        clusterBomb.setItem(2, new ItemStack(MissingItems2Registration.item("pellet_cluster")));
        clusterBomb.setItem(5, new ItemStack(MissingItems2Registration.item("pellet_cluster")));
        link.putInt("x", clusterPos.getX());
        link.putInt("y", clusterPos.getY());
        link.putInt("z", clusterPos.getZ());
        ExplosivesRegistration.DETONATOR.get().use(level, player, InteractionHand.MAIN_HAND);
        if (!level.getBlockState(clusterPos).isAir()) {
            helper.fail("The detonator did not fire the loaded cluster bomb"); return;
        }

        helper.runAfterDelay(2, () -> {
            releaseForceLoad(level, maxPos);
            releaseForceLoad(level, clusterPos);
            AABB maxBox = new AABB(maxPos).inflate(24D);
            List<NukeExplosion> nukes = level.getEntitiesOfClass(NukeExplosion.class, maxBox);
            List<NukeTorex> clouds = level.getEntitiesOfClass(NukeTorex.class, maxBox);
            nukes.forEach(NukeExplosion::discard);
            clouds.forEach(NukeTorex::discard);
            List<ChlorineMistEntity> maxMists = level.getEntitiesOfClass(ChlorineMistEntity.class, maxBox);
            maxMists.forEach(ChlorineMistEntity::discard);
            List<ItemEntity> maxDrops = level.getEntitiesOfClass(ItemEntity.class, new AABB(maxPos).inflate(6D));
            int leaked = countBombComponents(maxDrops);
            maxDrops.forEach(ItemEntity::discard);
            if (!nukes.isEmpty() || !clouds.isEmpty()) {
                helper.fail("bomb_multi spawned an MK5 NukeExplosion - the original used ExplosionLarge only");
                return;
            }
            if (!maxMists.isEmpty()) {
                helper.fail("TNT payloads must not spawn a gas cloud"); return;
            }
            if (leaked != 0) {
                helper.fail("The cleared bomb slots dropped " + leaked + " components"); return;
            }

            AABB clusterBox = new AABB(clusterPos).inflate(24D);
            List<BulletMK4Entity> bullets = level.getEntitiesOfClass(BulletMK4Entity.class, clusterBox);
            int wrongConfig = 0;
            int wrongDamage = 0;
            int wrongStart = 0;
            for (BulletMK4Entity bullet : bullets) {
                if (bullet.getBulletConfig() != Guns8Registration.CLUSTER_SUBMUNITION) wrongConfig++;
                if (Math.abs(bullet.getDamage() - 50F) > EPSILON) wrongDamage++;
            }
            if (bullets.size() != 100 || wrongConfig != 0 || wrongDamage != 0) {
                int size = bullets.size();
                bullets.forEach(BulletMK4Entity::discard);
                helper.fail("Cluster payload x2 spawned " + size + " bullets (config errors " + wrongConfig
                        + ", damage errors " + wrongDamage + ") instead of 100 submunition bullets"); return;
            }
            // Every bullet started at x+0.5, y+0.5, z+0.5 and moved at speed 0.375 * 10 per tick.
            double maxDistance = 0D;
            for (BulletMK4Entity bullet : bullets) {
                double dx = bullet.getX() - (clusterPos.getX() + 0.5D);
                double dy = bullet.getY() - (clusterPos.getY() + 0.5D);
                double dz = bullet.getZ() - (clusterPos.getZ() + 0.5D);
                maxDistance = Math.max(maxDistance, Math.sqrt(dx * dx + dy * dy + dz * dz));
                if (bullet.getDeltaMovement().length() > 4.0D) wrongStart++;
            }
            bullets.forEach(BulletMK4Entity::discard);
            if (wrongStart != 0 || maxDistance > 16.0D) {
                helper.fail("Cluster bullets did not keep the 0.375 speed scale (start errors "
                        + wrongStart + ", max travel " + maxDistance + ")"); return;
            }
            helper.succeed();
        });
    }

    /* ------------------------------------------------------------------ secondary effects */

    @GameTest(template = "empty")
    public static void fireAndPoisonSpheresMatchOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // ExplosionChaos.igniteAllBlocks with bound 10: ZZ < r*r/2 = 50, fire above every non-air block.
        BlockPos c1 = far(40, 0, 0, 0);
        level.setBlockAndUpdate(c1.offset(0, -1, 0), Blocks.OBSIDIAN.defaultBlockState());
        level.setBlockAndUpdate(c1.offset(1, -1, 0), Blocks.OBSIDIAN.defaultBlockState());
        level.setBlockAndUpdate(c1.offset(3, -1, 0), Blocks.OBSIDIAN.defaultBlockState());
        level.setBlockAndUpdate(c1.offset(8, -1, 0), Blocks.OBSIDIAN.defaultBlockState());
        level.setBlockAndUpdate(c1.offset(1, 0, 0), Blocks.SNOW.defaultBlockState());
        BombMultiEffects.igniteAllBlocks(level, c1.getX(), c1.getY(), c1.getZ(), 10);
        if (!level.getBlockState(c1).is(Blocks.FIRE)) {
            helper.fail("igniteAllBlocks(10) did not place fire above the block below the centre"); return;
        }
        if (!level.getBlockState(c1.offset(3, 0, 0)).is(Blocks.FIRE)) {
            helper.fail("igniteAllBlocks(10) missed a block inside the r^2/2 sphere"); return;
        }
        if (!level.getBlockState(c1.offset(1, 0, 0)).is(Blocks.FIRE)) {
            helper.fail("igniteAllBlocks(10) did not replace a snow layer with fire"); return;
        }
        if (!level.getBlockState(c1.offset(8, 0, 0)).isAir()) {
            helper.fail("igniteAllBlocks(10) placed fire outside the r^2/2 sphere"); return;
        }

        // fireRadius 20: r*r/2 = 200.
        BlockPos c2 = far(41, 0, 0, 0);
        level.setBlockAndUpdate(c2.offset(11, -1, 0), Blocks.OBSIDIAN.defaultBlockState());
        level.setBlockAndUpdate(c2.offset(15, -1, 0), Blocks.OBSIDIAN.defaultBlockState());
        BombMultiEffects.igniteAllBlocks(level, c2.getX(), c2.getY(), c2.getZ(), 20);
        if (!level.getBlockState(c2.offset(11, 0, 0)).is(Blocks.FIRE)) {
            helper.fail("igniteAllBlocks(20) missed the fireRadius 20 sphere (133 < 200)"); return;
        }
        if (!level.getBlockState(c2.offset(15, 0, 0)).isAir()) {
            helper.fail("igniteAllBlocks(20) placed fire outside the r^2/2 sphere (226 >= 200)"); return;
        }

        // ExplosionNukeGeneric.wasteNoSchrab with poisonRadius 15: r22 = 112, + rand(22).
        BlockPos w = far(42, 0, 0, 0);
        level.setBlockAndUpdate(w.offset(-3, -1, 0), Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(w.offset(-3, 0, 2), Blocks.MYCELIUM.defaultBlockState());
        level.setBlockAndUpdate(w.offset(0, 0, -3), Blocks.GLASS.defaultBlockState());
        level.setBlockAndUpdate(w.offset(1, 0, -3), Blocks.RED_STAINED_GLASS.defaultBlockState());
        level.setBlockAndUpdate(w.offset(2, 0, 2), Blocks.OAK_LEAVES.defaultBlockState());
        level.setBlockAndUpdate(w.offset(-2, -1, -2), Blocks.CLAY.defaultBlockState());
        level.setBlockAndUpdate(w.offset(2, -1, -2), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        level.setBlockAndUpdate(w.offset(-2, 0, 2), Blocks.OAK_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(w.offset(-4, 0, -2), Blocks.OAK_LOG.defaultBlockState());
        BlockState fullCap = Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState()
                .setValue(BlockStateProperties.UP, true).setValue(BlockStateProperties.DOWN, true)
                .setValue(BlockStateProperties.NORTH, true).setValue(BlockStateProperties.EAST, true)
                .setValue(BlockStateProperties.SOUTH, true).setValue(BlockStateProperties.WEST, true);
        level.setBlockAndUpdate(w.offset(3, 0, -1), fullCap);
        BlockState partialCap = fullCap.setValue(BlockStateProperties.WEST, false);
        level.setBlockAndUpdate(w.offset(-1, 0, 3), partialCap);
        level.setBlockAndUpdate(w.offset(1, 0, 1), Blocks.COAL_ORE.defaultBlockState());
        level.setBlockAndUpdate(w.offset(20, 0, 0), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(w.offset(16, 0, 0), Blocks.GLASS.defaultBlockState());
        BombMultiEffects.wasteNoSchrab(level, w.getX(), w.getY(), w.getZ(), 15);
        if (!level.getBlockState(w.offset(-3, -1, 0)).is(DecoRegistration.WASTE_EARTH.get())) {
            helper.fail("wasteNoSchrab did not turn grass into waste_earth"); return;
        }
        if (!level.getBlockState(w.offset(-3, 0, 2)).is(DecoRegistration.WASTE_MYCELIUM.get())) {
            helper.fail("wasteNoSchrab did not turn mycelium into waste_mycelium"); return;
        }
        if (!level.getBlockState(w.offset(0, 0, -3)).isAir()
                || !level.getBlockState(w.offset(1, 0, -3)).isAir()
                || !level.getBlockState(w.offset(2, 0, 2)).isAir()) {
            helper.fail("wasteNoSchrab did not clear glass, stained glass and leaves"); return;
        }
        if (!level.getBlockState(w.offset(-2, -1, -2)).is(Blocks.TERRACOTTA)) {
            helper.fail("wasteNoSchrab did not turn clay into terracotta"); return;
        }
        if (!level.getBlockState(w.offset(2, -1, -2)).is(Blocks.COAL_ORE)) {
            helper.fail("wasteNoSchrab did not turn mossy cobblestone into coal ore"); return;
        }
        if (!level.getBlockState(w.offset(-2, 0, 2)).is(DecoRegistration.WASTE_PLANKS.get())) {
            helper.fail("wasteNoSchrab did not turn planks into waste_planks"); return;
        }
        if (!level.getBlockState(w.offset(-4, 0, -2)).is(DecoRegistration.WASTE_LOG.get())) {
            helper.fail("wasteNoSchrab did not turn a log into waste_log"); return;
        }
        if (!level.getBlockState(w.offset(3, 0, -1)).is(DecoRegistration.WASTE_LOG.get())) {
            helper.fail("wasteNoSchrab did not turn the all-pores mushroom cap into waste_log"); return;
        }
        if (!level.getBlockState(w.offset(-1, 0, 3)).isAir()) {
            helper.fail("wasteNoSchrab did not clear a non-cap mushroom block"); return;
        }
        BlockState coal = level.getBlockState(w.offset(1, 0, 1));
        if (!coal.is(Blocks.COAL_ORE) && !coal.is(Blocks.DIAMOND_ORE) && !coal.is(Blocks.EMERALD_ORE)) {
            helper.fail("wasteNoSchrab changed coal ore into " + coal); return;
        }
        if (!level.getBlockState(w.offset(20, 0, 0)).is(Blocks.STONE)) {
            helper.fail("wasteNoSchrab(15) reached 20 blocks away"); return;
        }
        if (!level.getBlockState(w.offset(16, 0, 0)).is(Blocks.GLASS)) {
            helper.fail("wasteNoSchrab(15) reached 16 blocks away (outside r22 + rand(22))"); return;
        }

        // poisonRadius 30: r22 = 450, so a block 21 blocks away (441) is always converted.
        BlockPos w2 = far(43, 0, 0, 0);
        level.setBlockAndUpdate(w2.offset(21, 0, 0), Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(w2.offset(24, 0, 0), Blocks.GRASS_BLOCK.defaultBlockState());
        BombMultiEffects.wasteNoSchrab(level, w2.getX(), w2.getY(), w2.getZ(), 30);
        if (!level.getBlockState(w2.offset(21, 0, 0)).is(DecoRegistration.WASTE_EARTH.get())) {
            helper.fail("wasteNoSchrab(30) missed the 21-block guaranteed sphere"); return;
        }
        if (!level.getBlockState(w2.offset(24, 0, 0)).is(Blocks.GRASS_BLOCK)) {
            helper.fail("wasteNoSchrab(30) reached 24 blocks away (576 >= 540)"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ chlorine mist */

    @GameTest(template = "empty")
    public static void chlorineMistMatchesOriginalAreaAndDamage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = far(50, 0, 0, 0);
        forceLoad(level, pos);
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 0.5D;
        double cz = pos.getZ() + 0.5D;

        ChlorineMistEntity probe = new ChlorineMistEntity(BombMultiRegistration.CHLORINE_MIST.get(), level);
        probe.setPos(cx, cy, cz);
        probe.setArea(BombMultiEffects.mistWidth(50), BombMultiEffects.mistHeight(50));
        AABB box = probe.getBoundingBox();
        AABB area = probe.affectedArea();
        boolean shapeOk = Math.abs(probe.getWidth() - 15.0F) < EPSILON
                && Math.abs(probe.getHeight() - 7.5F) < EPSILON
                && probe.getDuration() == 150
                && Math.abs(box.getXsize() - 15.0D) < 1.0E-4D
                && Math.abs(box.getYsize() - 7.5D) < 1.0E-4D
                && Math.abs(box.minX - (cx - 7.5D)) < 1.0E-4D
                && Math.abs(box.minY - cy) < 1.0E-4D
                && Math.abs(box.maxY - (cy + 7.5D)) < 1.0E-4D
                // The original aabb.offset(-width/2, 0, -width/2) quadrant.
                && Math.abs(area.minX - (cx - 15.0D)) < 1.0E-4D
                && Math.abs(area.maxX - cx) < 1.0E-4D
                && Math.abs(area.minZ - (cz - 15.0D)) < 1.0E-4D
                && Math.abs(area.maxZ - cz) < 1.0E-4D
                && Math.abs(area.minY - cy) < 1.0E-4D
                && Math.abs(area.maxY - (cy + 7.5D)) < 1.0E-4D;
        probe.discard();
        if (!shapeOk) {
            helper.fail("Chlorine mist dimensions or the original offset scan box are wrong"); return;
        }
        ChlorineMistEntity wide = new ChlorineMistEntity(BombMultiRegistration.CHLORINE_MIST.get(), level);
        wide.setArea(BombMultiEffects.mistWidth(100), BombMultiEffects.mistHeight(100));
        if (Math.abs(wide.getWidth() - 30.0F) > EPSILON || Math.abs(wide.getHeight() - 15.0F) > EPSILON) {
            helper.fail("Double gas payload must produce the 30 x 15 cloud"); return;
        }

        // Damage scan: one villager in the shifted quadrant, one on the +X/+Z side.
        ChlorineMistEntity mist = new ChlorineMistEntity(BombMultiRegistration.CHLORINE_MIST.get(), level);
        mist.setPos(cx, cy, cz);
        mist.setArea(15.0F, 7.5F);
        level.addFreshEntity(mist);
        Villager inside = new Villager(EntityType.VILLAGER, level);
        inside.setNoAi(true);
        inside.setNoGravity(true);
        inside.setPos(cx - 4.0D, cy, cz - 4.0D);
        level.addFreshEntity(inside);
        Villager outside = new Villager(EntityType.VILLAGER, level);
        outside.setNoAi(true);
        outside.setNoGravity(true);
        outside.setPos(cx + 4.0D, cy, cz + 4.0D);
        level.addFreshEntity(outside);

        // A short-lived second cloud proves the 150-tick lifetime check.
        ChlorineMistEntity shortLived = new ChlorineMistEntity(BombMultiRegistration.CHLORINE_MIST.get(), level);
        shortLived.setPos(cx + 4.0D, cy + 40.0D, cz);
        shortLived.setArea(1.0F, 1.0F);
        shortLived.setDuration(3);
        level.addFreshEntity(shortLived);

        helper.runAfterDelay(10, () -> {
            releaseForceLoad(level, pos);
            float insideHealth = inside.getHealth();
            float outsideHealth = outside.getHealth();
            boolean shortGone = !shortLived.isAlive();
            boolean mistAlive = mist.isAlive();
            inside.discard();
            outside.discard();
            mist.discard();
            shortLived.discard();
            if (insideHealth >= 20.0F - 0.5F) {
                helper.fail("Chlorine mist did not corrode the villager inside its quadrant (health "
                        + insideHealth + ")"); return;
            }
            if (outsideHealth != 20.0F) {
                helper.fail("Chlorine mist damaged the villager outside the original scan quadrant (health "
                        + outsideHealth + ")"); return;
            }
            if (!shortGone || !mistAlive) {
                helper.fail("Chlorine mist duration handling is wrong (shortGone=" + shortGone
                        + ", mistAlive=" + mistAlive + ")"); return;
            }
            helper.succeed();
        });
    }

    /* ------------------------------------------------------------------ NBT and drops */

    @GameTest(template = "empty")
    public static void nbtAndDropsSurvive(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = far(60, 0, 0, 0);
        BombMultiEntity bomb = placeBomb(helper, level, pos);
        if (bomb == null) return;
        forceLoad(level, pos);
        armTntCasing(bomb);
        bomb.setItem(2, new ItemStack(Items.GUNPOWDER));
        bomb.setItem(5, new ItemStack(MissingItems2Registration.item("pellet_gas")));
        bomb.setCustomName("Kitchen Sink");
        CompoundTag tag = bomb.saveWithFullMetadata();
        if (!tag.contains("Items") || !tag.getString("name").equals("Kitchen Sink")) {
            helper.fail("The bomb NBT lost its items or custom name"); return;
        }
        BombMultiEntity restored = new BombMultiEntity(pos, BombMultiRegistration.BOMB_MULTI.get().defaultBlockState());
        restored.load(tag);
        if (!restored.isLoaded() || !"Kitchen Sink".equals(restored.customName())
                || restored.return2type() != BombMultiLogic.TYPE_GUNPOWDER
                || restored.return5type() != BombMultiLogic.TYPE_GAS
                || !restored.getItem(0).is(Items.TNT) || !restored.getItem(4).is(Items.TNT)
                || !restored.getItem(5).is(MissingItems2Registration.item("pellet_gas"))) {
            helper.fail("The bomb NBT did not round-trip"); return;
        }

        level.destroyBlock(pos, true);
        helper.runAfterDelay(2, () -> {
            releaseForceLoad(level, pos);
            List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4D));
            Item[] expected = {BombMultiRegistration.BOMB_MULTI_ITEM.get(), Items.TNT,
                    Items.GUNPOWDER, MissingItems2Registration.item("pellet_gas")};
            int[] counts = {1, 4, 1, 1};
            for (int i = 0; i < expected.length; i++) {
                if (countItem(drops, expected[i]) != counts[i]) {
                    StringBuilder seen = new StringBuilder();
                    for (ItemEntity drop : drops) seen.append(drop.getItem()).append(' ');
                    drops.forEach(ItemEntity::discard);
                    helper.fail("Breaking the bomb dropped " + countItem(drops, expected[i]) + " x "
                            + BuiltInRegistries.ITEM.getKey(expected[i]) + " instead of " + counts[i]
                            + "; drops=[" + seen + "]");
                    return;
                }
            }
            drops.forEach(ItemEntity::discard);
            helper.succeed();
        });
    }

    /* ------------------------------------------------------------------ helpers */

    private static void expectPayload(GameTestHelper helper, int type2, int type5, float explosion,
            int cluster, int fire, int poison, int gas) {
        Container container = new SimpleContainer(6);
        for (int casing : BombMultiLogic.TNT_SLOTS) container.setItem(casing, new ItemStack(Items.TNT));
        container.setItem(2, BombMultiLogic.stackForType(type2));
        container.setItem(5, BombMultiLogic.stackForType(type5));
        BombMultiLogic.Payload payload = BombMultiLogic.payload(container);
        if (Math.abs(payload.explosionValue() - explosion) > EPSILON || payload.clusterCount() != cluster
                || payload.fireRadius() != fire || payload.poisonRadius() != poison
                || payload.gasCloud() != gas) {
            throw new AssertionError("(type2=" + type2 + ", type5=" + type5 + ") gave " + payload
                    + " instead of (" + explosion + ", " + cluster + ", " + fire + ", " + poison
                    + ", " + gas + ")");
        }
    }

    /**
     * Force-loads the 3 x 3 chunk area around a far position. Far chunks loaded only by
     * {@code setBlockAndUpdate} are FULL but not entity-ticking, so freshly spawned entities in
     * them are not visible to {@code getEntitiesOfClass} and do not tick; forcing them gives the
     * same entity-ticking chunk the {@code NukeExplosion} force ticket produces for the nuke tests.
     */
    private static void forceLoad(ServerLevel level, BlockPos pos) {
        int chunkX = pos.getX() >> 4;
        int chunkZ = pos.getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                // Load the chunk for the entity-add calls, then make it entity-ticking.
                level.getChunkAt(new BlockPos((chunkX + dx) * 16, pos.getY(), (chunkZ + dz) * 16));
                level.setChunkForced(chunkX + dx, chunkZ + dz, true);
            }
        }
    }

    private static void releaseForceLoad(ServerLevel level, BlockPos pos) {
        int chunkX = pos.getX() >> 4;
        int chunkZ = pos.getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setChunkForced(chunkX + dx, chunkZ + dz, false);
            }
        }
    }

    private static BombMultiEntity placeBomb(GameTestHelper helper, ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, BombMultiRegistration.BOMB_MULTI.get().defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof BombMultiEntity bomb)) {
            helper.fail("Missing BombMultiEntity at " + pos);
            return null;
        }
        return bomb;
    }

    private static void armTntCasing(Container container) {
        for (int slot : BombMultiLogic.TNT_SLOTS) container.setItem(slot, new ItemStack(Items.TNT));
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

    private static int countBombComponents(List<ItemEntity> entities) {
        int count = 0;
        for (ItemEntity entity : entities) {
            ItemStack stack = entity.getItem();
            if (stack.is(BombMultiRegistration.BOMB_MULTI_ITEM.get()) || stack.is(Items.TNT)
                    || stack.is(Items.GUNPOWDER)
                    || stack.is(MissingItems2Registration.item("pellet_cluster"))
                    || stack.is(MissingItems2Registration.item("powder_fire"))
                    || stack.is(MissingItems2Registration.item("powder_poison"))
                    || stack.is(MissingItems2Registration.item("pellet_gas"))) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void clearInventory(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) inventory.setItem(i, ItemStack.EMPTY);
    }

    private static BlockPos far(int index, int x, int y, int z) {
        return new BlockPos(FAR_BASE + index * FAR_STEP + x, 200 + y, FAR_BASE + z);
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
