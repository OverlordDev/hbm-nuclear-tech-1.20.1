package com.hbm.port.block.bomb.nuke;

import com.hbm.port.HbmPort;
import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.block.bomb.ExplosivesRegistration;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeTorex;
import com.hbm.port.weapon.LingeringFireEntity;
import java.util.ArrayList;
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
 * Contract tests for nuclear bomb stage 2: registration and original block values, placement facing,
 * the component arming checks, the GUI/menu layouts and shift-click rules, the custom nuke's
 * component table and level caps, every original detonation radius/fallout/cloud parameter, the
 * balefire timer, the prototype igniter, redstone and detonator ignition, the NBT and drop round
 * trips, the MK3 carve/solinium conversion and the falling custom bomb.
 *
 * <p>The heavy effects are asserted through the {@link NukeBomb2Effects} return value: each effect
 * entity is inspected synchronously and discarded before the level ticks, so a 250 block balefire
 * crater or a 500 block Tsar blast never actually runs inside the test world. Block-path tests only
 * check the synchronous block removal, so no test depends on a chunk having ticked.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class NukeBomb2GameTests {
    private static final int FAR_BASE = 100_000;
    private static final float EPSILON = 1.0E-4F;

    @GameTest(template = "empty")
    public static void bombsAndComponentsAreRegistered(GameTestHelper helper) {
        for (NukeBomb2Kind kind : NukeBomb2Kind.values()) {
            Block block = NukeBomb2Registration.block(kind);
            if (block == Blocks.AIR
                    || !BuiltInRegistries.BLOCK.getKey(block).equals(id(kind.id()))) {
                helper.fail("Missing or misnamed bomb block " + kind.id()); return;
            }
            if (!(block instanceof NukeBomb2Block bomb) || bomb.kind() != kind) {
                helper.fail(kind.id() + " is not a NukeBomb2Block of its kind"); return;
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
            if (block.defaultBlockState().getValue(NukeBomb2Block.FACING) != Direction.NORTH) {
                helper.fail(kind.id() + " default facing is not north"); return;
            }
            Item item = NukeBomb2Registration.item(kind);
            if (item == null || !(item instanceof BlockItem)
                    || !new ItemStack(item).getDescriptionId().equals("block.hbm." + kind.id())) {
                helper.fail(kind.id() + " block item is missing or misnamed"); return;
            }
            if (BuiltInRegistries.BLOCK_ENTITY_TYPE.get(id("tileentity_" + kind.id()))
                    != NukeBomb2Registration.entityType(kind)) {
                helper.fail(kind.id() + " block entity type is not registered under its original id"); return;
            }
            if (BuiltInRegistries.MENU.get(id(kind.id())) != NukeBomb2Registration.menu(kind)) {
                helper.fail(kind.id() + " menu type is not registered under its original id"); return;
            }
            if (block.asItem() != item) {
                helper.fail(kind.id() + " item and block do not match"); return;
            }
            if (kind == NukeBomb2Kind.PROTOTYPE && !(item instanceof NukePrototypeItem)) {
                helper.fail("The Prototype lost its ItemPrototypeBlock behaviour"); return;
            }
        }
        Object[][] components = {
                {NukeBomb2Registration.TSAR_CORE.get(), "tsar_core", 1, Rarity.COMMON},
                {NukeBomb2Registration.FLEIJA_IGNITER.get(), "fleija_igniter", 1, Rarity.COMMON},
                {NukeBomb2Registration.FLEIJA_PROPELLANT.get(), "fleija_propellant", 1, Rarity.RARE},
                {NukeBomb2Registration.FLEIJA_CORE.get(), "fleija_core", 1, Rarity.COMMON},
                {NukeBomb2Registration.SOLINIUM_IGNITER.get(), "solinium_igniter", 1, Rarity.COMMON},
                {NukeBomb2Registration.SOLINIUM_PROPELLANT.get(), "solinium_propellant", 1, Rarity.COMMON},
                {NukeBomb2Registration.SOLINIUM_CORE.get(), "solinium_core", 1, Rarity.COMMON},
                {NukeBomb2Registration.N2_CHARGE.get(), "n2_charge", 1, Rarity.COMMON},
                {NukeBomb2Registration.EGG_BALEFIRE.get(), "egg_balefire", 1, Rarity.COMMON},
                {NukeBomb2Registration.EGG_BALEFIRE_SHARD.get(), "egg_balefire_shard", 16, Rarity.COMMON},
                {NukeBomb2Registration.BATTERY_SPARK.get(), "battery_spark", 1, Rarity.COMMON},
                {NukeBomb2Registration.BATTERY_TRIXITE.get(), "battery_trixite", 1, Rarity.COMMON},
                {NukeBomb2Registration.IGNITER.get(), "igniter", 1, Rarity.COMMON},
                {NukeBomb2Registration.ROD_QUAD_LEAD.get(), "rod_quad_lead", 64, Rarity.COMMON},
                {NukeBomb2Registration.ROD_QUAD_URANIUM.get(), "rod_quad_uranium", 64, Rarity.COMMON},
                {NukeBomb2Registration.ROD_QUAD_NP237.get(), "rod_quad_np237", 64, Rarity.COMMON},
                {NukeBomb2Registration.CUSTOM_TNT.get(), "custom_tnt", 1, Rarity.COMMON},
                {NukeBomb2Registration.CUSTOM_NUKE.get(), "custom_nuke", 1, Rarity.COMMON},
                {NukeBomb2Registration.CUSTOM_HYDRO.get(), "custom_hydro", 1, Rarity.COMMON},
                {NukeBomb2Registration.CUSTOM_AMAT.get(), "custom_amat", 1, Rarity.COMMON},
                {NukeBomb2Registration.CUSTOM_DIRTY.get(), "custom_dirty", 1, Rarity.COMMON},
                {NukeBomb2Registration.CUSTOM_SCHRAB.get(), "custom_schrab", 1, Rarity.COMMON},
                {NukeBomb2Registration.CUSTOM_FALL.get(), "custom_fall", 1, Rarity.COMMON}};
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
        if (NukeBomb2Registration.creativeItems().size() != 30) {
            helper.fail("Expected 7 bombs + 23 components in the creative list, got "
                    + NukeBomb2Registration.creativeItems().size()); return;
        }
        if (BuiltInRegistries.ENTITY_TYPE.get(id("entity_nuke_mk3"))
                != NukeBomb2Registration.MK3_EXPLOSION.get()
                || BuiltInRegistries.ENTITY_TYPE.get(id("entity_balefire"))
                != NukeBomb2Registration.BALEFIRE_EXPLOSION.get()
                || BuiltInRegistries.ENTITY_TYPE.get(id("entity_falling_bomb"))
                != NukeBomb2Registration.FALLING_BOMB.get()) {
            helper.fail("An effect entity type is not registered under its original id"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void placementFacingMatchesTheOriginalMetadataTables(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        float[] yaws = {0F, 90F, 180F, 270F};
        Direction[] containerTable = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};
        Direction[] machineTable = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        int index = 0;
        for (NukeBomb2Kind kind : NukeBomb2Kind.values()) {
            Direction[] expected = kind == NukeBomb2Kind.BALEFIRE ? machineTable : containerTable;
            for (int i = 0; i < yaws.length; i++) {
                BlockPos pos = far(index++, yaws.length);
                player.setYRot(yaws[i]);
                ItemStack stack = new ItemStack(NukeBomb2Registration.item(kind));
                BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                        stack, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                if (!((BlockItem) stack.getItem()).place(context).consumesAction()) {
                    helper.fail("Could not place " + kind.id() + " at " + pos); return;
                }
                BlockState state = level.getBlockState(pos);
                if (!state.is(NukeBomb2Registration.block(kind))) {
                    helper.fail("Placement did not create " + kind.id()); return;
                }
                if (state.getValue(NukeBomb2Block.FACING) != expected[i]) {
                    helper.fail(kind.id() + " yaw " + yaws[i] + " produced "
                            + state.getValue(NukeBomb2Block.FACING) + " instead of " + expected[i]);
                    return;
                }
                level.removeBlock(pos, false);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armingRequiresTheExactOriginalComponents(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int index = 100;
        for (NukeBomb2Kind kind : NukeBomb2Kind.values()) {
            BlockPos pos = far(index++, 0);
            level.setBlockAndUpdate(pos, NukeBomb2Registration.block(kind).defaultBlockState());
            if (!(level.getBlockEntity(pos) instanceof NukeBomb2Entity bomb)) {
                helper.fail("Missing block entity for " + kind.id()); return;
            }
            if (kind == NukeBomb2Kind.CUSTOM) {
                if (!bomb.isReady()) {
                    helper.fail("The custom nuke must have no arming check"); return;
                }
            } else if (kind == NukeBomb2Kind.BALEFIRE) {
                if (bomb.isReady() || bomb.isLoaded()) {
                    helper.fail("Balefire bomb armed while empty"); return;
                }
            } else if (bomb.isReady() || bomb.isFilled()) {
                helper.fail(kind.id() + " is ready while empty"); return;
            }
            bomb.setItem(0, new ItemStack(Items.DIRT));
            if (kind != NukeBomb2Kind.CUSTOM && bomb.isReady()) {
                helper.fail(kind.id() + " accepted a dirt block as a component"); return;
            }
            bomb.clearSlots();
            if (kind == NukeBomb2Kind.BALEFIRE) {
                bomb.setItem(0, new ItemStack(NukeBomb2Registration.EGG_BALEFIRE.get()));
                if (bomb.isLoaded()) {
                    helper.fail("Balefire bomb loaded with an egg but no battery"); return;
                }
                bomb.setItem(1, new ItemStack(NukeBomb2Registration.BATTERY_TRIXITE.get()));
                if (!bomb.isLoaded() || bomb.getBattery() != 2) {
                    helper.fail("Balefire bomb did not load from the trixite battery"); return;
                }
                bomb.setItem(1, new ItemStack(NukeBomb2Registration.BATTERY_SPARK.get()));
                if (!bomb.isLoaded() || bomb.getBattery() != 1) {
                    helper.fail("Balefire bomb did not load from the spark battery"); return;
                }
                level.removeBlock(pos, false);
                continue;
            }
            arm(kind, bomb);
            if (kind != NukeBomb2Kind.CUSTOM && !bomb.isReady()) {
                helper.fail(kind.id() + " did not arm with the original component set"); return;
            }
            if (kind == NukeBomb2Kind.TSAR) {
                if (bomb.isFilled()) {
                    helper.fail("Tsar Bomba reported filled without its core"); return;
                }
                bomb.setItem(5, new ItemStack(NukeBomb2Registration.TSAR_CORE.get()));
                if (!bomb.isFilled()) {
                    helper.fail("Tsar Bomba did not report filled with its core"); return;
                }
            }
            int expectedLimit = kind == NukeBomb2Kind.TSAR ? 1 : 5;
            bomb.setItem(0, new ItemStack(Items.DIRT, 5));
            if (bomb.getItem(0).getCount() != expectedLimit) {
                helper.fail(kind.id() + " slot limit is not "
                        + (kind == NukeBomb2Kind.TSAR ? 1 : ">1")); return;
            }
            bomb.clearSlots();
            level.removeBlock(pos, false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guiMenusMatchTheOriginalLayouts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        Inventory inventory = player.getInventory();
        int index = 140;
        for (NukeBomb2Kind kind : NukeBomb2Kind.values()) {
            BlockPos pos = far(index++, 0);
            level.setBlockAndUpdate(pos, NukeBomb2Registration.block(kind).defaultBlockState());
            if (!(level.getBlockEntity(pos) instanceof NukeBomb2Entity bomb)) {
                helper.fail("Missing block entity for " + kind.id()); return;
            }
            arm(kind, bomb);
            NukeBomb2Menu menu = new NukeBomb2Menu(0, inventory, bomb, kind, bomb);
            if (menu.slots.size() != kind.slots() + 36) {
                helper.fail(kind.id() + " menu has " + menu.slots.size() + " slots"); return;
            }
            int[][] slots = kind.slotTable();
            for (int i = 0; i < kind.slots(); i++) {
                if (menu.getSlot(i).x != slots[i][0] || menu.getSlot(i).y != slots[i][1]) {
                    helper.fail(kind.id() + " slot " + i + " moved"); return;
                }
            }
            if (menu.getSlot(kind.slots()).x != kind.inventoryX()
                    || menu.getSlot(kind.slots()).y != kind.inventoryY()
                    || menu.getSlot(menu.slots.size() - 9).y != kind.hotbarY()) {
                helper.fail(kind.id() + " player inventory offsets moved"); return;
            }
            if (menu.slots.size() != kind.slots() + 36) {
                helper.fail(kind.id() + " menu lost slots"); return;
            }
            if (!(bomb.getDisplayName().getContents() instanceof TranslatableContents title)
                    || !title.getKey().equals(kind.titleKey())) {
                helper.fail(kind.id() + " display name lost its original translation key"); return;
            }
            player.moveTo(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
            if (!menu.stillValid(player)) {
                helper.fail(kind.id() + " menu rejected a player next to the bomb"); return;
            }
            bomb.clearSlots();
            level.removeBlock(pos, false);
            clearInventory(inventory);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shiftClickRulesMatchTheOriginalContainers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        Inventory inventory = player.getInventory();
        int index = 170;
        for (NukeBomb2Kind kind : NukeBomb2Kind.values()) {
            BlockPos pos = far(index++, 0);
            level.setBlockAndUpdate(pos, NukeBomb2Registration.block(kind).defaultBlockState());
            if (!(level.getBlockEntity(pos) instanceof NukeBomb2Entity bomb)) {
                helper.fail("Missing block entity for " + kind.id()); return;
            }
            arm(kind, bomb);
            NukeBomb2Menu menu = new NukeBomb2Menu(0, inventory, bomb, kind, bomb);
            if (kind == NukeBomb2Kind.CUSTOM) {
                bomb.setItem(0, new ItemStack(NukeBomb2Registration.CUSTOM_TNT.get()));
            }
            Item component = bomb.getItem(0).getItem();
            ItemStack moved = menu.quickMoveStack(player, 0);
            if (!moved.is(component) || !bomb.getItem(0).isEmpty()
                    || countItem(inventory, component) == 0) {
                helper.fail(kind.id() + " shift-click out of a bomb slot failed"); return;
            }
            clearInventory(inventory);
            inventory.setItem(9, new ItemStack(Items.DIRT, 3));
            ItemStack into = menu.quickMoveStack(player, kind.slots());
            if (kind == NukeBomb2Kind.CUSTOM) {
                if (into.isEmpty() || !bomb.getItem(0).is(Items.DIRT)
                        || bomb.getItem(0).getCount() != 3 || countItem(inventory, Items.DIRT) != 0) {
                    helper.fail("The custom nuke lost its two-way shift-click"); return;
                }
            } else if (!into.isEmpty() || countItem(inventory, Items.DIRT) != 3
                    || !bomb.getItem(0).isEmpty()) {
                helper.fail(kind.id() + " shift-clicked into a one-way container"); return;
            }
            bomb.clearSlots();
            level.removeBlock(pos, false);
            clearInventory(inventory);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void customComponentTableComputesTheOriginalLevels(GameTestHelper helper) {
        Map<Item, NukeCustomNuke.Entry> entries = NukeCustomNuke.entries();
        if (!entries.containsKey(Items.GUNPOWDER) || !entries.containsKey(Items.TNT)
                || entries.get(Items.GUNPOWDER).value() != 0.8F
                || entries.get(Items.TNT).value() != 4F) {
            helper.fail("Vanilla explosive entries are wrong"); return;
        }
        if (!entries.containsKey(NukeBomb2Registration.CUSTOM_TNT.get())
                || !entries.containsKey(NukeBomb2Registration.EGG_BALEFIRE.get())
                || entries.get(NukeBomb2Registration.EGG_BALEFIRE.get()).value() != 150F) {
            helper.fail("Custom/schrabidium/balefire entries are missing"); return;
        }
        // The barrels came with the misc5 slice: red and pink are TNT-class entries, yellow is the dirty one.
        if (!entries.containsKey(item("yellow_barrel")) || !entries.containsKey(item("red_barrel"))
                || !entries.containsKey(item("pink_barrel"))) {
            helper.fail("The barrels are in the custom nuke table"); return;
        }
        // The deton1 slice ports det_cord / det_charge / ingot_semtex with the original values.
        if (entries.get(item("det_cord")) == null || entries.get(item("det_cord")).value() != 1.5F
                || entries.get(item("det_charge")) == null || entries.get(item("det_charge")).value() != 15F
                || entries.get(item("ingot_semtex")) == null || entries.get(item("ingot_semtex")).value() != 8F) {
            helper.fail("The deton1 custom-nuke entries are missing or carry wrong values"); return;
        }
        Container grid = new net.minecraft.world.SimpleContainer(27);
        grid.setItem(0, new ItemStack(NukeBomb2Registration.CUSTOM_TNT.get(), 2));
        NukeCustomNuke.Levels tntOnly = NukeCustomNuke.compute(grid);
        if (Math.abs(tntOnly.tnt() - 20F) > EPSILON || tntOnly.nuke() != 0F) {
            helper.fail("Two charges must give TNT 20 and no nuclear level"); return;
        }
        grid.setItem(1, new ItemStack(item("ingot_u233")));
        NukeCustomNuke.Levels nuke15 = NukeCustomNuke.compute(grid);
        if (Math.abs(nuke15.nuke() - 15F) > EPSILON) {
            helper.fail("Uranium-233 must add 15 nuclear"); return;
        }
        grid.setItem(2, new ItemStack(NukeBomb2Registration.CUSTOM_NUKE.get(), 3));
        NukeCustomNuke.Levels nuke105 = NukeCustomNuke.compute(grid);
        if (Math.abs(nuke105.nuke() - 105F) > EPSILON) {
            helper.fail("Three nuclear rods must reach 105"); return;
        }
        grid.setItem(3, new ItemStack(item("cell_deuterium"), 2));
        NukeCustomNuke.Levels hydro = NukeCustomNuke.compute(grid);
        if (Math.abs(hydro.hydro() - 40F) > EPSILON) {
            helper.fail("Two deuterium cells must add 40 hydrogen"); return;
        }
        grid.setItem(4, new ItemStack(NukeBomb2Registration.CUSTOM_SCHRAB.get()));
        NukeCustomNuke.Levels schrab = NukeCustomNuke.compute(grid);
        if (Math.abs(schrab.schrab() - 15F) > EPSILON || schrab.euph() != 0F) {
            helper.fail("Schrabidium level or the euphemium gate is wrong"); return;
        }
        grid.setItem(6, new ItemStack(Items.REDSTONE));
        NukeCustomNuke.Levels multiplied = NukeCustomNuke.compute(grid);
        if (Math.abs(multiplied.tnt() - 21F) > EPSILON) {
            helper.fail("A redstone must multiply TNT by 1.05, got " + multiplied.tnt()); return;
        }
        grid.setItem(7, new ItemStack(item("cell_antimatter")));
        if (NukeCustomNuke.compute(grid).amat() != 0F) {
            helper.fail("The unported anti-matter cell must not add antimatter"); return;
        }
        if (!entries.containsKey(item("ingot_euphemium"))
                || !entries.containsKey(item("nugget_euphemium"))) {
            helper.fail("The euphemium items are registered (oreproc2) but missing from the table"); return;
        }
        NukeCustomNuke.Levels manual = new NukeCustomNuke.Levels(20F, 105F, 40F, 30F, 200F, 15F, 1F);
        if (manual.nukeAdj() != 115 || manual.hydroAdj() != 97 || manual.amatAdj() != 78
                || manual.schrabAdj() != 54 || manual.dirtyCap() != 100) {
            helper.fail("The get*Adj divisors or caps are wrong: " + manual.nukeAdj() + "/"
                    + manual.hydroAdj() + "/" + manual.amatAdj() + "/" + manual.schrabAdj());
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void customNukeUsesTheOriginalStageCascade(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = far(200, 0);
        double x = origin.getX() + 0.5D;
        double y = origin.getY() + 0.5D;
        double z = origin.getZ() + 0.5D;

        LevelEffect small = new LevelEffect(level, origin, new NukeCustomNuke.Levels(
                20F, 0F, 0F, 0F, 0F, 0F, 0F));
        level.setBlockAndUpdate(origin, Blocks.STONE.defaultBlockState());
        small.spawn();
        if (!level.getBlockState(origin).isAir() || !small.entities.isEmpty()) {
            helper.fail("A 20 TNT custom level must be a plain vanilla explosion"); return;
        }

        LevelEffect nuke = new LevelEffect(level, origin.below(2), new NukeCustomNuke.Levels(
                0F, 100F, 0F, 0F, 40F, 0F, 0F));
        nuke.spawn();
        NukeExplosion mk5 = nuke.one(NukeExplosion.class);
        if (mk5 == null || mk5.strength != 200 || mk5.length != 100 || !mk5.fallout
                || mk5.falloutAdd != 40) {
            helper.fail("Custom nuclear stage is not MK5(200) with fallout 40"); nuke.discard(); return;
        }
        if (Math.abs(mk5.getY() - (origin.getY() + 3.5D)) > EPSILON) {
            helper.fail("Custom nuclear stage must use the original y + 5"); nuke.discard(); return;
        }
        if (nuke.torex() == null || nuke.torex().getTorexType() != NukeTorex.TYPE_STANDARD) {
            helper.fail("Custom nuclear stage lost its standard cloud"); nuke.discard(); return;
        }
        nuke.discard();

        LevelEffect hydro = new LevelEffect(level, origin.below(4), new NukeCustomNuke.Levels(
                0F, 0F, 120F, 0F, 100F, 0F, 0F));
        hydro.spawn();
        NukeExplosion hydroMk5 = hydro.one(NukeExplosion.class);
        if (hydroMk5 == null || hydroMk5.strength != 240 || hydroMk5.falloutAdd != 25) {
            helper.fail("Custom hydrogen stage must be MK5(240) with quarter fallout");
            hydro.discard(); return;
        }
        hydro.discard();

        LevelEffect amat = new LevelEffect(level, origin.below(6), new NukeCustomNuke.Levels(
                0F, 0F, 0F, 150F, 0F, 0F, 0F));
        amat.spawn();
        NukeBalefireExplosion bale = amat.one(NukeBalefireExplosion.class);
        if (bale == null || bale.destructionRange != 150) {
            helper.fail("Custom antimatter stage is not a 150 block balefire");
            amat.discard(); return;
        }
        if (amat.torex() == null || amat.torex().getTorexType() != NukeTorex.TYPE_BALE) {
            helper.fail("Custom antimatter stage lost its balefire cloud"); amat.discard(); return;
        }
        if (Math.abs(amat.torex().getY() - (origin.getY() - 6 + 5.5D)) > EPSILON) {
            helper.fail("Custom antimatter cloud must sit at the original y + 5");
            amat.discard(); return;
        }
        amat.discard();

        LevelEffect schrab = new LevelEffect(level, origin.below(8), new NukeCustomNuke.Levels(
                0F, 0F, 0F, 0F, 0F, 120F, 0F));
        schrab.spawn();
        NukeMK3Explosion mk3 = schrab.one(NukeMK3Explosion.class);
        NukeCloud cloud = schrab.one(NukeCloud.class);
        if (mk3 == null || mk3.destructionRange != 120 || mk3.extType != NukeMK3Explosion.TYPE_FLEIJA
                || cloud == null || cloud.getCloudType() != NukeCloud.CloudType.FLEIJA
                || cloud.getMaxAge() != 120) {
            helper.fail("Custom schrabidium stage is not the original 120 MK3/cloud");
            schrab.discard(); return;
        }
        schrab.discard();

        LevelEffect euph = new LevelEffect(level, origin.below(10), new NukeCustomNuke.Levels(
                0F, 0F, 0F, 0F, 0F, 15F, 1F));
        euph.spawn();
        NukeMK3Explosion euphMk3 = euph.one(NukeMK3Explosion.class);
        NukeCloud rainbow = euph.one(NukeCloud.class);
        if (euphMk3 == null || euphMk3.destructionRange != 150
                || rainbow == null || rainbow.getCloudType() != NukeCloud.CloudType.RAINBOW
                || rainbow.getMaxAge() != 50) {
            helper.fail("Custom euphemium stage is not the original 150/rainbow");
            euph.discard(); return;
        }
        euph.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eachBombSpawnsTheExactOriginalExplosion(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        LevelEffect fleija = new LevelEffect(level, far(300, 0), null);
        fleija.entities.addAll(NukeBomb2Effects.fleija(level, fleija.pos));
        NukeMK3Explosion fleijaMk3 = fleija.one(NukeMK3Explosion.class);
        NukeCloud fleijaCloud = fleija.one(NukeCloud.class);
        if (fleijaMk3 == null || fleijaMk3.destructionRange != 50
                || fleijaMk3.extType != NukeMK3Explosion.TYPE_FLEIJA
                || Math.abs(fleijaMk3.getX() - (fleija.pos.getX() + 0.5D)) > EPSILON
                || fleijaCloud == null || fleijaCloud.getMaxAge() != 50) {
            helper.fail("F.L.E.I.J.A. is not the original 50 block MK3/cloud");
            fleija.discard(); return;
        }
        fleija.discard();

        LevelEffect prototype = new LevelEffect(level, far(301, 0), null);
        prototype.entities.addAll(NukeBomb2Effects.prototype(level, prototype.pos));
        NukeMK3Explosion protoMk3 = prototype.one(NukeMK3Explosion.class);
        if (protoMk3 == null || protoMk3.destructionRange != 150
                || prototype.one(NukeCloud.class) == null) {
            helper.fail("The Prototype is not the original 150 block MK3/cloud");
            prototype.discard(); return;
        }
        prototype.discard();

        LevelEffect solinium = new LevelEffect(level, far(302, 0), null);
        solinium.entities.addAll(NukeBomb2Effects.solinium(level, solinium.pos));
        NukeMK3Explosion solMk3 = solinium.one(NukeMK3Explosion.class);
        NukeCloud solCloud = solinium.one(NukeCloud.class);
        if (solMk3 == null || solMk3.destructionRange != 150
                || solMk3.extType != NukeMK3Explosion.TYPE_SOLINIUM
                || solCloud == null || solCloud.getCloudType() != NukeCloud.CloudType.SOLINIUM
                || solCloud.getMaxAge() != 150) {
            helper.fail("The Blue Rinse is not the original 150 solinium MK3/cloud");
            solinium.discard(); return;
        }
        solinium.discard();

        LevelEffect n2 = new LevelEffect(level, far(303, 0), null);
        n2.entities.addAll(NukeBomb2Effects.n2(level, n2.pos));
        NukeExplosion n2Mk5 = n2.one(NukeExplosion.class);
        if (n2Mk5 == null || n2Mk5.strength != 400 || n2Mk5.length != 200 || n2Mk5.fallout
                || n2.one(NukeTorex.class) == null) {
            helper.fail("N² Mine is not the original 200 block fallout-free MK5");
            n2.discard(); return;
        }
        n2.discard();

        LevelEffect man = new LevelEffect(level, far(304, 0), null);
        man.entities.addAll(NukeBomb2Effects.tsar(level, man.pos, NukeBomb2Kind.TSAR.radius()));
        NukeExplosion manMk5 = man.one(NukeExplosion.class);
        if (manMk5 == null || manMk5.strength != 350 || manMk5.length != 175 || !manMk5.fallout) {
            helper.fail("A stage-1 Tsar must use the original man radius 175");
            man.discard(); return;
        }
        man.discard();

        LevelEffect tsar = new LevelEffect(level, far(305, 0), null);
        tsar.entities.addAll(NukeBomb2Effects.tsar(level, tsar.pos, 500));
        NukeExplosion tsarMk5 = tsar.one(NukeExplosion.class);
        if (tsarMk5 == null || tsarMk5.strength != 1000 || tsarMk5.length != 500
                || tsarMk5.speed != 100) {
            helper.fail("The Tsar Bomba is not the original 500 block MK5");
            tsar.discard(); return;
        }
        tsar.discard();

        LevelEffect balefire = new LevelEffect(level, far(306, 0), null);
        balefire.entities.addAll(NukeBomb2Effects.balefire(level,
                balefire.pos.getX() + 0.5D, balefire.pos.getY() + 0.5D,
                balefire.pos.getZ() + 0.5D, NukeCustomNuke.BALEFIRE_RADIUS));
        NukeBalefireExplosion bale = balefire.one(NukeBalefireExplosion.class);
        if (bale == null || bale.destructionRange != 250
                || balefire.torex() == null || balefire.torex().getTorexType() != NukeTorex.TYPE_BALE
                || balefire.one(LingeringFireEntity.class) == null) {
            helper.fail("Balefire Bomb is not the original 250 block balefire blast");
            balefire.discard(); return;
        }
        balefire.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void balefireBombRequiresPowerAndCountsDown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = far(320, 0);
        level.setBlockAndUpdate(pos, NukeBomb2Registration.block(NukeBomb2Kind.BALEFIRE).defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof NukeBomb2Entity bomb)) {
            helper.fail("Missing balefire block entity"); return;
        }
        if (bomb.timer != 18000) {
            helper.fail("Balefire bomb timer is not the original 18000"); return;
        }
        Player player = helper.makeMockPlayer();
        NukeBomb2Menu menu = new NukeBomb2Menu(0, player.getInventory(), bomb,
                NukeBomb2Kind.BALEFIRE, bomb);
        if (menu.clickMenuButton(player, 0) || bomb.started) {
            helper.fail("The balefire bomb started without an egg and battery"); return;
        }
        bomb.setItem(0, new ItemStack(NukeBomb2Registration.EGG_BALEFIRE.get()));
        bomb.setItem(1, new ItemStack(NukeBomb2Registration.BATTERY_SPARK.get()));
        if (!menu.clickMenuButton(player, 0) || !bomb.started) {
            helper.fail("The start button did not start a loaded balefire bomb"); return;
        }
        if (!menu.clickMenuButton(player, 1005) || bomb.timer != 100) {
            helper.fail("The timer field did not set 5 seconds, got " + bomb.timer); return;
        }
        bomb.timer = 10;
        bomb.tick();
        if (bomb.timer != 9 || level.getBlockState(pos).isAir()) {
            helper.fail("The balefire countdown did not tick down by one"); return;
        }
        bomb.timer = 0;
        List<Entity> spawned = bomb.explodeWithEffects();
        if (!level.getBlockState(pos).isAir() || !bomb.isEmpty()) {
            helper.fail("The balefire bomb did not clear itself at zero"); return;
        }
        NukeBalefireExplosion blast = null;
        NukeTorex cloud = null;
        for (Entity entity : spawned) {
            if (entity instanceof NukeBalefireExplosion b) blast = b;
            if (entity instanceof NukeTorex t) cloud = t;
        }
        if (blast == null || blast.destructionRange != 250 || cloud == null
                || cloud.getTorexType() != NukeTorex.TYPE_BALE) {
            spawned.forEach(Entity::discard);
            helper.fail("The balefire bomb did not spawn the original 250 block blast"); return;
        }
        spawned.forEach(Entity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void prototypeDetonatesWithTheIgniterInHand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        BlockPos pos = far(330, 0);
        Block block = NukeBomb2Registration.block(NukeBomb2Kind.PROTOTYPE);
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof NukeBomb2Entity bomb)) {
            helper.fail("Missing prototype block entity"); return;
        }
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(NukeBomb2Registration.IGNITER.get()));
        if (!block.use(block.defaultBlockState(), level, pos, player, InteractionHand.MAIN_HAND, hit)
                .consumesAction() || !level.getBlockState(pos).is(block)) {
            helper.fail("The igniter detonated an unarmed prototype"); return;
        }
        arm(NukeBomb2Kind.PROTOTYPE, bomb);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(NukeBomb2Registration.IGNITER.get()));
        block.use(level.getBlockState(pos), level, pos, player, InteractionHand.MAIN_HAND, hit);
        if (!level.getBlockState(pos).isAir()) {
            helper.fail("The igniter did not detonate the armed prototype"); return;
        }
        discardAround(level, pos, NukeMK3Explosion.class, NukeCloud.class);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void redstoneAndDetonatorTriggerTheStageTwoBombs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();

        BlockPos fleija = far(340, 0);
        level.setBlockAndUpdate(fleija, NukeBomb2Registration.block(NukeBomb2Kind.FLEIJA).defaultBlockState());
        level.setBlockAndUpdate(fleija.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(fleija.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        if (!level.getBlockState(fleija).is(NukeBomb2Registration.block(NukeBomb2Kind.FLEIJA))) {
            helper.fail("F.L.E.I.J.A. detonated without components"); return;
        }
        if (!(level.getBlockEntity(fleija) instanceof NukeBomb2Entity fleijaBomb)) {
            helper.fail("Missing F.L.E.I.J.A. block entity"); return;
        }
        arm(NukeBomb2Kind.FLEIJA, fleijaBomb);
        level.setBlockAndUpdate(fleija.above(), Blocks.AIR.defaultBlockState());
        if (!level.getBlockState(fleija).isAir()) {
            helper.fail("F.L.E.I.J.A. did not detonate from redstone"); return;
        }
        level.removeBlock(fleija.east(), false);
        discardAround(level, fleija, NukeMK3Explosion.class, NukeCloud.class);

        BlockPos n2 = far(342, 0);
        level.setBlockAndUpdate(n2, NukeBomb2Registration.block(NukeBomb2Kind.N2).defaultBlockState());
        if (!(level.getBlockEntity(n2) instanceof NukeBomb2Entity n2Bomb)) {
            helper.fail("Missing N² block entity"); return;
        }
        ItemStack detonator = new ItemStack(ExplosivesRegistration.DETONATOR.get());
        CompoundTag link = detonator.getOrCreateTag();
        link.putInt("x", n2.getX());
        link.putInt("y", n2.getY());
        link.putInt("z", n2.getZ());
        player.setItemInHand(InteractionHand.MAIN_HAND, detonator);
        ExplosivesRegistration.DETONATOR.get().use(level, player, InteractionHand.MAIN_HAND);
        if (!level.getBlockState(n2).is(NukeBomb2Registration.block(NukeBomb2Kind.N2))) {
            helper.fail("The detonator fired an unarmed N² mine"); return;
        }
        arm(NukeBomb2Kind.N2, n2Bomb);
        ExplosivesRegistration.DETONATOR.get().use(level, player, InteractionHand.MAIN_HAND);
        if (!level.getBlockState(n2).isAir()) {
            helper.fail("The linked detonator did not fire the armed N² mine"); return;
        }
        discardAround(level, n2, NukeExplosion.class, NukeTorex.class);

        BlockPos custom = far(344, 0);
        level.setBlockAndUpdate(custom, NukeBomb2Registration.block(NukeBomb2Kind.CUSTOM).defaultBlockState());
        level.setBlockAndUpdate(custom.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        if (!level.getBlockState(custom).isAir()) {
            helper.fail("The custom nuke must detonate unconditionally from redstone"); return;
        }
        level.removeBlock(custom.east(), false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nbtAndDropsSurvive(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        Block block = NukeBomb2Registration.block(NukeBomb2Kind.CUSTOM);
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof NukeBomb2Entity bomb)) {
            helper.fail("Missing custom nuke block entity"); return;
        }
        bomb.setItem(0, new ItemStack(NukeBomb2Registration.CUSTOM_TNT.get(), 2));
        bomb.setItem(1, new ItemStack(NukeBomb2Registration.CUSTOM_NUKE.get(), 4));
        bomb.recompute();
        bomb.setCustomName("Do It Yourself");
        CompoundTag tag = bomb.saveWithFullMetadata();
        if (!tag.contains("Items") || !tag.getString("name").equals("Do It Yourself")
                || Math.abs(tag.getFloat("tnt") - 20F) > EPSILON
                || Math.abs(tag.getFloat("nuke") - 120F) > EPSILON) {
            helper.fail("The custom nuke NBT lost its items, name or levels"); return;
        }
        NukeBomb2Entity restored = new NukeBomb2Entity(pos, block.defaultBlockState());
        restored.load(tag);
        if (!"Do It Yourself".equals(restored.customName())
                || Math.abs(restored.levels().nuke() - 120F) > EPSILON
                || !restored.getItem(0).is(NukeBomb2Registration.CUSTOM_TNT.get())) {
            helper.fail("The custom nuke NBT did not round-trip"); return;
        }

        BlockPos balePos = far(360, 0);
        level.setBlockAndUpdate(balePos, NukeBomb2Registration.block(NukeBomb2Kind.BALEFIRE).defaultBlockState());
        if (!(level.getBlockEntity(balePos) instanceof NukeBomb2Entity bale)) {
            helper.fail("Missing balefire block entity"); return;
        }
        bale.timer = 40;
        bale.started = true;
        bale.loaded = true;
        CompoundTag baleTag = bale.saveWithFullMetadata();
        NukeBomb2Entity baleRestored = new NukeBomb2Entity(balePos,
                NukeBomb2Registration.block(NukeBomb2Kind.BALEFIRE).defaultBlockState());
        baleRestored.load(baleTag);
        if (baleRestored.timer != 40 || !baleRestored.started || !baleRestored.loaded) {
            helper.fail("The balefire timer NBT did not round-trip"); return;
        }

        level.destroyBlock(pos, true);
        helper.runAfterDelay(2, () -> {
            List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4D));
            Item[] expected = {NukeBomb2Registration.NUKE_CUSTOM_ITEM.get(),
                    NukeBomb2Registration.CUSTOM_TNT.get(),
                    NukeBomb2Registration.CUSTOM_NUKE.get()};
            for (Item item : expected) {
                if (countItem(drops, item) < 1) {
                    drops.forEach(ItemEntity::discard);
                    helper.fail("Breaking the custom nuke did not drop "
                            + BuiltInRegistries.ITEM.getKey(item)); return;
                }
            }
            drops.forEach(ItemEntity::discard);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void fallingCustomNukeKeepsItsLevelsAndExplodes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = far(380, 0);
        level.setBlockAndUpdate(pos, NukeBomb2Registration.block(NukeBomb2Kind.CUSTOM).defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof NukeBomb2Entity bomb)) {
            helper.fail("Missing custom nuke block entity"); return;
        }
        bomb.setItem(0, new ItemStack(NukeBomb2Registration.CUSTOM_TNT.get(), 2));
        bomb.setItem(1, new ItemStack(NukeBomb2Registration.CUSTOM_FALL.get()));
        BombBlock.BombReturnCode code = ((BombBlock) NukeBomb2Registration.block(NukeBomb2Kind.CUSTOM))
                .explode(level, pos);
        if (code != BombBlock.BombReturnCode.TRIGGERED || !level.getBlockState(pos).isAir()) {
            helper.fail("A falling custom nuke must return TRIGGERED, got " + code); return;
        }
        AABB box = new AABB(pos).inflate(3D);
        List<NukeFallingBomb> falling = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity != null && box.contains(entity.position())
                    && entity instanceof NukeFallingBomb f) falling.add(f);
        }
        if (falling.size() != 1) {
            helper.fail("The falling custom nuke was not spawned"); return;
        }
        NukeFallingBomb entity = falling.get(0);
        if (Math.abs(entity.levels().tnt() - 20F) > EPSILON) {
            helper.fail("The falling nuke lost its TNT level"); entity.discard(); return;
        }
        CompoundTag tag = new CompoundTag();
        entity.saveWithoutId(tag);
        NukeFallingBomb restored = new NukeFallingBomb(NukeBomb2Registration.FALLING_BOMB.get(), level);
        restored.load(tag);
        entity.discard();
        restored.discard();

        BlockPos ground = far(382, 0);
        level.setBlockAndUpdate(ground, Blocks.STONE.defaultBlockState());
        NukeFallingBomb direct = new NukeFallingBomb(level, new NukeCustomNuke.Levels(
                20F, 0F, 0F, 0F, 0F, 0F, 0F));
        direct.setPos(ground.getX() + 0.5D, ground.getY() + 0.5D, ground.getZ() + 0.5D);
        direct.tick();
        if (!direct.isRemoved()) {
            helper.fail("The falling nuke did not explode on contact"); direct.discard(); return;
        }
        if (!level.getBlockState(ground).isAir()) {
            helper.fail("The falling nuke's 20 TNT level did not remove the ground"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mk3CarvesTheSphereAndSoliniumConvertsBlocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = far(400, 0);
        for (int dx = -7; dx <= 7; dx++) {
            for (int dy = -7; dy <= 7; dy++) {
                for (int dz = -7; dz <= 7; dz++) {
                    level.setBlockAndUpdate(center.offset(dx, dy, dz), Blocks.STONE.defaultBlockState());
                }
            }
        }
        NukeMK3Explosion carve = NukeMK3Explosion.fleija(level, center.getX() + 0.5D,
                center.getY() + 0.5D, center.getZ() + 0.5D, 6);
        carve.tick();
        if (!level.getBlockState(center).isAir()) {
            helper.fail("MK3 did not carve its centre"); return;
        }
        if (!level.getBlockState(center.offset(6, 0, 0)).is(Blocks.STONE)) {
            helper.fail("MK3 carved beyond its radius"); return;
        }
        if (!level.getBlockState(center.offset(7, 7, 7)).is(Blocks.STONE)) {
            helper.fail("MK3 carved its containment cube"); return;
        }
        carve.discard();

        BlockPos sol = far(420, 0);
        level.setBlockAndUpdate(sol, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(sol.above(), Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(sol.above(2), Blocks.OAK_LEAVES.defaultBlockState());
        level.setBlockAndUpdate(sol.offset(1, 2, 0), Blocks.CACTUS.defaultBlockState());
        level.setBlockAndUpdate(sol.offset(-1, 2, 0), Blocks.OAK_PLANKS.defaultBlockState());
        NukeMK3Explosion solinium = NukeMK3Explosion.solinium(level, sol.getX() + 0.5D,
                sol.getY() + 0.5D, sol.getZ() + 0.5D, 4);
        solinium.tick();
        if (!level.getBlockState(sol.above()).is(Blocks.DIRT)) {
            helper.fail("Solinium did not convert grass to dirt"); return;
        }
        if (!level.getBlockState(sol.above(2)).isAir()
                || !level.getBlockState(sol.offset(1, 2, 0)).isAir()
                || !level.getBlockState(sol.offset(-1, 2, 0)).isAir()) {
            helper.fail("Solinium did not remove the plant-like blocks"); return;
        }
        if (!level.getBlockState(sol).is(Blocks.STONE)) {
            helper.fail("Solinium removed stone, which the original leaves intact"); return;
        }
        solinium.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cloudsLiveForTheirOriginalAge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = far(440, 0);
        NukeCloud cloud = NukeBomb2Effects.cloud(level, NukeCloud.CloudType.FLEIJA,
                pos.getX(), pos.getY(), pos.getZ(), 5);
        if (cloud.getMaxAge() != 5 || cloud.getCloudType() != NukeCloud.CloudType.FLEIJA) {
            helper.fail("Cloud type or max age is wrong"); cloud.discard(); return;
        }
        for (int i = 0; i < 4; i++) cloud.tick();
        if (cloud.isRemoved() || cloud.getScale() != 4) {
            helper.fail("Cloud died before its original max age or lost its scale");
            cloud.discard(); return;
        }
        cloud.tick();
        if (!cloud.isRemoved()) {
            helper.fail("Cloud did not die at its original max age"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ helpers */

    private record LevelEffect(ServerLevel level, BlockPos pos, NukeCustomNuke.Levels levels,
            List<Entity> entities) {
        LevelEffect(ServerLevel level, BlockPos pos, NukeCustomNuke.Levels levels) {
            this(level, pos, levels, new ArrayList<>());
        }

        void spawn() {
            double x = this.pos.getX() + 0.5D;
            double y = this.pos.getY() + 0.5D;
            double z = this.pos.getZ() + 0.5D;
            this.entities.addAll(NukeBomb2Effects.custom(this.level, x, y, z, this.levels));
        }

        @SuppressWarnings("unchecked")
        <T extends Entity> T one(Class<T> type) {
            for (Entity entity : this.entities) {
                if (type.isInstance(entity)) return (T) entity;
            }
            return null;
        }

        NukeTorex torex() { return this.one(NukeTorex.class); }

        void discard() {
            this.entities.forEach(Entity::discard);
            this.entities.clear();
        }
    }

    private static void arm(NukeBomb2Kind kind, Container container) {
        switch (kind) {
            case CUSTOM -> { }
            case FLEIJA -> {
                container.setItem(0, stack(NukeBomb2Registration.FLEIJA_IGNITER.get()));
                container.setItem(1, stack(NukeBomb2Registration.FLEIJA_IGNITER.get()));
                container.setItem(2, stack(NukeBomb2Registration.FLEIJA_PROPELLANT.get()));
                container.setItem(3, stack(NukeBomb2Registration.FLEIJA_PROPELLANT.get()));
                container.setItem(4, stack(NukeBomb2Registration.FLEIJA_PROPELLANT.get()));
                for (int i = 5; i <= 10; i++) container.setItem(i,
                        stack(NukeBomb2Registration.FLEIJA_CORE.get()));
            }
            case TSAR -> {
                for (int i = 0; i <= 3; i++) container.setItem(i,
                        stack(NukeBombRegistration.EXPLOSIVE_LENSES.get()));
                container.setItem(4, stack(NukeBombRegistration.MAN_CORE.get()));
            }
            case PROTOTYPE -> {
                container.setItem(0, stack(NukeBomb2Registration.cellSas3()));
                container.setItem(1, stack(NukeBomb2Registration.cellSas3()));
                for (int i : new int[]{2, 3, 10, 11}) container.setItem(i,
                        stack(NukeBomb2Registration.ROD_QUAD_URANIUM.get()));
                for (int i : new int[]{4, 5, 8, 9}) container.setItem(i,
                        stack(NukeBomb2Registration.ROD_QUAD_LEAD.get()));
                for (int i : new int[]{6, 7}) container.setItem(i,
                        stack(NukeBomb2Registration.ROD_QUAD_NP237.get()));
                container.setItem(12, stack(NukeBomb2Registration.cellSas3()));
                container.setItem(13, stack(NukeBomb2Registration.cellSas3()));
            }
            case SOLINIUM -> {
                container.setItem(0, stack(NukeBomb2Registration.SOLINIUM_IGNITER.get()));
                container.setItem(1, stack(NukeBomb2Registration.SOLINIUM_PROPELLANT.get()));
                container.setItem(2, stack(NukeBomb2Registration.SOLINIUM_PROPELLANT.get()));
                container.setItem(3, stack(NukeBomb2Registration.SOLINIUM_IGNITER.get()));
                container.setItem(4, stack(NukeBomb2Registration.SOLINIUM_CORE.get()));
                container.setItem(5, stack(NukeBomb2Registration.SOLINIUM_IGNITER.get()));
                container.setItem(6, stack(NukeBomb2Registration.SOLINIUM_PROPELLANT.get()));
                container.setItem(7, stack(NukeBomb2Registration.SOLINIUM_PROPELLANT.get()));
                container.setItem(8, stack(NukeBomb2Registration.SOLINIUM_IGNITER.get()));
            }
            case N2 -> {
                for (int i = 0; i < 12; i++) container.setItem(i,
                        stack(NukeBomb2Registration.N2_CHARGE.get()));
            }
            case BALEFIRE -> {
                container.setItem(0, stack(NukeBomb2Registration.EGG_BALEFIRE.get()));
                container.setItem(1, stack(NukeBomb2Registration.BATTERY_SPARK.get()));
            }
        }
    }

    private static ItemStack stack(Item item) { return new ItemStack(item); }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", id));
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

    private static void discardAround(ServerLevel level, BlockPos pos, Class<?>... types) {
        AABB box = new AABB(pos).inflate(6D);
        for (Entity entity : level.getAllEntities()) {
            if (entity == null || !box.contains(entity.position())) continue;
            for (Class<?> type : types) {
                if (type.isInstance(entity)) {
                    entity.discard();
                    break;
                }
            }
        }
    }

    private static BlockPos far(int index, int x) {
        return new BlockPos(FAR_BASE + index * 64 + x, 200, FAR_BASE);
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
