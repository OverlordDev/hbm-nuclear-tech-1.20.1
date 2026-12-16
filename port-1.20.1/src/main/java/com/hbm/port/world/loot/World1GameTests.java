package com.hbm.port.world.loot;

import com.hbm.port.HbmPort;
import com.hbm.port.block.door.BlastDoorEntity;
import com.hbm.port.block.door.DoorRegistration;
import com.hbm.port.block.glyphid.GlyphidHive;
import com.hbm.port.block.ladders.LaddersRegistration;
import com.hbm.port.block.ladders.LootPile;
import com.hbm.port.block.wands.WandLootBlock;
import com.hbm.port.block.wands.WandLootEntity;
import com.hbm.port.entity.glyphid.Glyphid2Registration;
import com.hbm.port.item.lock.ILockable;
import com.hbm.port.item.lock.IMuffled;
import com.hbm.port.item.lock.ItemCounterfeitKeys;
import com.hbm.port.item.lock.ItemLock;
import com.hbm.port.item.lock.ItemMuffler;
import com.hbm.port.item.lock.LockItemsRegistration;
import com.hbm.port.item.lock.LockLogic;
import com.hbm.port.machine.keyforgemisc.ItemKeyPin;
import com.hbm.port.machine.keyforgemisc.KeyForgeMiscRegistration;
import com.hbm.port.material.tool.special.SpecialToolRegistration;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the world1 slice: the pile loot pools and {@code LootGenerator}
 * layouts, the {@code deco_loot} pile block and its NBT, padlock installation, key and
 * pin-pick access, the counterfeit key kit, the muffler plug, door/crate/cabinet lock
 * modes, wand-loot filling and locking, the hive nest-loot rolls, and the lock recipes
 * and assets. The loot2 slice added resolution and exact weighted-pick assertions for the
 * entries that were previously unresolved.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class World1GameTests {
    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static Block block(GameTestHelper helper, String path) {
        Block block = BuiltInRegistries.BLOCK.get(id(path));
        if (block == Blocks.AIR) helper.fail("hbm:" + path + " is not registered"); 
        return block;
    }

    private static Item item(String path) {
        return ForgeRegistries.ITEMS.getValue(id(path));
    }

    private static InteractionResult useOn(GameTestHelper helper, Player player, ItemStack stack, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        UseOnContext context = new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        return stack.getItem().useOn(context);
    }

    private static int countItem(Player player, Item item) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) if (stack.is(item)) total += stack.getCount();
        for (ItemStack stack : player.getInventory().offhand) if (stack.is(item)) total += stack.getCount();
        return total;
    }

    /** A {@link RandomSource} returning queued {@code nextInt} values (modulo the bound). */
    private static class QueueRandom implements RandomSource {
        private final int[] values;
        private int index;

        QueueRandom(int... values) {
            this.values = values.length == 0 ? new int[] {0} : values;
        }

        @Override public RandomSource fork() { return this; }
        @Override public PositionalRandomFactory forkPositional() { throw new UnsupportedOperationException(); }
        @Override public void setSeed(long seed) { }
        @Override public int nextInt() { return 0; }
        @Override public long nextLong() { return 0L; }
        @Override public boolean nextBoolean() { return false; }
        @Override public float nextFloat() { return 0F; }
        @Override public double nextDouble() { return 0D; }
        @Override public double nextGaussian() { return 0D; }

        @Override
        public int nextInt(int bound) {
            int value = values[index++ % values.length];
            return bound <= 0 ? 0 : Math.floorMod(value, bound);
        }
    }

    @GameTest(template = "empty", batch = "world1")
    public static void lootPoolDefinitionsMatchOriginal(GameTestHelper helper) {
        List<LootPool.Entry> bones = LootPool.definition(LootPoolsPile.POOL_PILE_BONES);
        if (bones.size() != 3
                || !"minecraft:bone".equals(bones.get(0).itemId()) || bones.get(0).min() != 1 || bones.get(0).max() != 1 || bones.get(0).weight() != 10
                || !"minecraft:rotten_flesh".equals(bones.get(1).itemId()) || bones.get(1).weight() != 5
                || !"hbm:biomass".equals(bones.get(2).itemId()) || bones.get(2).weight() != 2) {
            helper.fail("POOL_PILE_BONES definition changed"); return;
        }
        List<LootPool.Entry> hive = LootPool.definition(LootPoolsPile.POOL_PILE_HIVE);
        int hiveWeight = hive.stream().mapToInt(LootPool.Entry::weight).sum();
        if (hive.size() != 23 || hiveWeight != 197
                || !"hbm:egg_glyphid".equals(hive.get(19).itemId()) || hive.get(19).weight() != 30
                || !"hbm:ammo_g40_he".equals(hive.get(15).itemId()) || hive.get(15).weight() != 2
                || hive.get(11).custom() == null || hive.get(12).custom() == null) {
            helper.fail("POOL_PILE_HIVE definition changed: " + hive.size() + " entries, weight " + hiveWeight); return;
        }
        List<LootPool.Entry> garbage = LootPool.definition(LootPoolsPile.POOL_PILE_OF_GARBAGE);
        LootPool.Entry pin = garbage.stream().filter(e -> "hbm:pin".equals(e.itemId())).findFirst().orElse(null);
        LootPool.Entry pipes = garbage.get(0);
        LootPool.Entry ash = garbage.get(7);
        if (garbage.size() != 23 || pin == null || pin.min() != 0 || pin.max() != 2 || pin.weight() != 15
                || !"hbm:pipes_iron".equals(pipes.itemId()) || !"hbm:canned_mystery".equals(garbage.get(22).itemId())
                || !"hbm:ash_wood".equals(ash.itemId()) || ash.min() != 0 || ash.max() != 1 || ash.weight() != 15) {
            helper.fail("POOL_PILE_OF_GARBAGE definition changed"); return;
        }
        if (LootPool.definition(LootPoolsPile.POOL_PILE_CAPS).size() != 3
                || LootPool.definition(LootPoolsPile.POOL_PILE_NUKE_STORAGE).stream().mapToInt(LootPool.Entry::weight).sum() != 70
                || LootPool.definition(LootPoolsPile.POOL_PILE_SUPPLIES).size() != 7
                || LootPool.definition("POOL_DOES_NOT_EXIST").size() != 0) {
            helper.fail("A pile pool definition changed"); return;
        }
        // Every pile pool entry now resolves to a registered item (loot2 slice).
        for (String pool : LootPool.poolNames()) {
            for (LootPool.Entry entry : LootPool.definition(pool)) {
                if (LootPool.template(entry) == null) {
                    helper.fail("Pile pool " + pool + " has an unresolved entry " + entry.itemId()); return;
                }
            }
        }
        // Exact weighted picks for the entries the loot2 slice restored.
        if (!LootPool.getStack(LootPoolsPile.POOL_PILE_HIVE, new QueueRandom(104, 0)).is(item("ammo_g40_he"))
                || !LootPool.getStack(LootPoolsPile.POOL_PILE_HIVE, new QueueRandom(106, 1)).is(item("bottle_nuka"))
                || LootPool.getStack(LootPoolsPile.POOL_PILE_HIVE, new QueueRandom(106, 1)).getCount() != 2
                || !LootPool.getStack(LootPoolsPile.POOL_PILE_HIVE, new QueueRandom(126, 0)).is(item("bottle_quantum"))
                || !LootPool.getStack(LootPoolsPile.POOL_PILE_MED_PILLS, new QueueRandom(35, 0)).is(item("siox"))
                || !LootPool.getStack(LootPoolsPile.POOL_PILE_MAKESHIFT_WRENCH, new QueueRandom(0, 0)).is(item("wrench"))
                || !LootPool.getStack(LootPoolsPile.POOL_PILE_MECHANICAL, new QueueRandom(0, 0)).is(item("defuser"))
                || !LootPool.getStack(LootPoolsPile.POOL_PILE_OF_GARBAGE, new QueueRandom(200, 1)).is(item("ash_wood"))
                || LootPool.getStack(LootPoolsPile.POOL_PILE_OF_GARBAGE, new QueueRandom(200, 1)).getCount() != 1) {
            helper.fail("A previously skipped loot pool pick did not resolve to its restored item"); return;
        }
        Object[][] gearPicks = {
                {70, "canteen_vodka"}, {110, "casing_small_steel"}, {140, "casing_small"},
                {180, "casing_buckshot"}, {260, "taurun_helmet"}, {280, "taurun_plate"},
                {300, "taurun_legs"}, {320, "taurun_boots"}};
        for (Object[] pick : gearPicks) {
            ItemStack rolled = LootPool.getStack(LootPoolsPile.POOL_PILE_GEAR, new QueueRandom((int) pick[0], 0));
            if (!rolled.is(item((String) pick[1]))) {
                helper.fail("Gear pool roll " + pick[0] + " picked " + rolled + " instead of " + pick[1]); return;
            }
        }
        if (!LootPool.getStack(LootPoolsPile.POOL_PILE_SUPPLIES, new QueueRandom(120, 0)).is(item("ammo_container"))
                || LootPool.getStack(LootPoolsPile.POOL_PILE_SUPPLIES, new QueueRandom(120, 0)).getCount() != 2
                || LootPool.getStack(LootPoolsPile.POOL_PILE_GEAR, new QueueRandom(140, 5)).getCount() != 8) {
            helper.fail("A restored supply or casing count range changed"); return;
        }
        if (LootGenerator.getLootNames().length != 14
                || !"LOOT_BOOKLET".equals(LootGenerator.getLootNames()[0])
                || !"LOOT_MECHANICAL".equals(LootGenerator.getLootNames()[10])
                || !"LOOT_SHIT".equals(LootGenerator.getLootNames()[11])) {
            helper.fail("LootGenerator names changed"); return;
        }
        // Exact weighted picks: roll 0/10/15/16 over the 17-weight bones pool.
        if (!LootPool.getStack(LootPoolsPile.POOL_PILE_BONES, new QueueRandom(0, 0)).is(Items.BONE)
                || !LootPool.getStack(LootPoolsPile.POOL_PILE_BONES, new QueueRandom(10, 0)).is(Items.ROTTEN_FLESH)
                || !LootPool.getStack(LootPoolsPile.POOL_PILE_BONES, new QueueRandom(15, 0)).is(item("biomass"))
                || !LootPool.getStack(LootPoolsPile.POOL_PILE_BONES, new QueueRandom(16, 0)).is(item("biomass"))) {
            helper.fail("Weighted bones picks changed"); return;
        }
        ItemStack backup = LootPool.getStack("POOL_DOES_NOT_EXIST", new QueueRandom(0, 0));
        if (!backup.is(Items.BREAD) || backup.getCount() != 1) {
            helper.fail("Backup pool roll changed: " + backup); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "world1")
    public static void decoLootBlockAndPileNbt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Block loot = block(helper, "deco_loot");
        if (loot.defaultBlockState().getDestroySpeed(level, helper.absolutePos(BlockPos.ZERO)) != 0.0F
                || loot.getShape(loot.defaultBlockState(), level, BlockPos.ZERO, net.minecraft.world.phys.shapes.CollisionContext.empty()).max(Direction.Axis.Y) != 0.0625D
                || BuiltInRegistries.BLOCK_ENTITY_TYPE.get(id("deco_loot")) == null
                || item("deco_loot") == null || item("deco_loot") == Items.AIR) {
            helper.fail("deco_loot registration or shape changed"); return;
        }
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(pos, loot.defaultBlockState());
        LootGenerator.lootBones(level, pos, new QueueRandom(0));
        if (!(level.getBlockEntity(pos) instanceof LootPile pile) || pile.items().size() != 3
                || pile.items().stream().anyMatch(i -> !i.stack().is(Items.BONE) || i.stack().getCount() != 1)) {
            helper.fail("lootBones did not pile three bones"); return;
        }
        CompoundTag tag = pile.saveWithoutMetadata();
        if (tag.getInt("count") != 3 || !tag.contains("item0") || !tag.contains("x0")) {
            helper.fail("Pile NBT keys changed"); return;
        }
        BlockPos pos2 = pos.above(4);
        level.setBlockAndUpdate(pos2, loot.defaultBlockState());
        LootPile restored = (LootPile) level.getBlockEntity(pos2);
        restored.load(tag);
        if (restored.items().size() != 3 || !restored.items().get(0).stack().is(Items.BONE)
                || restored.items().get(0).x() != pile.items().get(0).x()) {
            helper.fail("Pile NBT did not round-trip"); return;
        }
        level.destroyBlock(pos, true);
        int spilled = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.5)).stream()
                .mapToInt(e -> e.getItem().getCount()).sum();
        if (spilled != 3) {
            helper.fail("Breaking the pile spilled " + spilled + " items, not 3"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "world1")
    public static void lootGeneratorNamedLayouts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Block loot = block(helper, "deco_loot");
        List<BlockPos> spots = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            BlockPos pos = helper.absolutePos(new BlockPos(1, 2 + i * 6, 1));
            level.setBlockAndUpdate(pos, loot.defaultBlockState());
            spots.add(pos);
        }
        applyAndCheck(helper, level, spots.get(0), LootGenerator.LOOT_CAPNUKE, 13);
        applyAndCheck(helper, level, spots.get(1), LootGenerator.LOOT_MEDICINE, 5);
        applyAndCheck(helper, level, spots.get(2), LootGenerator.LOOT_BONES, -1);
        applyAndCheck(helper, level, spots.get(3), "LOOT_DOES_NOT_EXIST", -1);
        applyAndCheck(helper, level, spots.get(4), LootGenerator.LOOT_BOOKLET, 1);
        LootGenerator.applyLoot(level, spots.get(5), LootGenerator.LOOT_FLAREGUN, RandomSource.create(42));
        if (!(level.getBlockEntity(spots.get(5)) instanceof LootPile flare) || flare.items().size() < 4
                || flare.items().size() > 7 || flare.items().stream().anyMatch(i -> i.stack().isEmpty())
                || flare.items().stream().noneMatch(i -> i.stack().is(item("gun_flaregun")))) {
            helper.fail("Flare gun layout did not resolve the ported flare gun and G26 rounds"); return;
        }
        applyAndCheck(helper, level, spots.get(6), LootGenerator.LOOT_METEOR, 0);
        applyAndCheck(helper, level, spots.get(7), LootGenerator.LOOT_GLYPHID_HIVE, -1);

        if (!(level.getBlockEntity(spots.get(0)) instanceof LootPile capNuke)) { helper.fail("capnuke pile missing"); return; }
        long rounds = capNuke.items().stream().filter(i -> i.stack().is(item("ammo_nuke_standard")) || i.stack().is(item("ammo_rocket_heat"))).count();
        long caps = capNuke.items().stream().filter(i -> i.stack().is(item("cap_nuka")) && i.stack().getCount() == 2).count();
        long stimpaks = capNuke.items().stream().filter(i -> i.stack().is(item("syringe_metal_stimpak"))).count();
        if (rounds != 1 || caps != 10 || stimpaks != 2) {
            helper.fail("Cap-nuke layout changed: " + rounds + "/" + caps + "/" + stimpaks); return;
        }
        if (!(level.getBlockEntity(spots.get(7)) instanceof LootPile hive) || hive.items().isEmpty()
                || hive.items().stream().anyMatch(i -> i.stack().isEmpty())) {
            helper.fail("Hive loot layout produced an empty pile"); return;
        }
        LootGenerator.applyLoot(level, spots.get(2), LootGenerator.LOOT_BONES, RandomSource.create(7));
        if (!(level.getBlockEntity(spots.get(2)) instanceof LootPile bones) || bones.items().size() < 3 || bones.items().size() > 5) {
            helper.fail("A filled pile was refilled"); return;
        }
        helper.succeed();
    }

    private static void applyAndCheck(GameTestHelper helper, ServerLevel level, BlockPos pos, String name, int exactSize) {
        LootGenerator.applyLoot(level, pos, name, RandomSource.create(42));
        if (!(level.getBlockEntity(pos) instanceof LootPile pile)) {
            helper.fail(name + " did not leave a pile at " + pos); return;
        }
        if (exactSize >= 0 && pile.items().size() != exactSize) {
            helper.fail(name + " piled " + pile.items().size() + " stacks, not " + exactSize); return;
        }
        if (exactSize < 0 && (pile.items().size() < 3 || pile.items().size() > 5)) {
            helper.fail(name + " piled " + pile.items().size() + " stacks, outside 3..5"); return;
        }
    }

    @GameTest(template = "empty", batch = "world1")
    public static void padlockInstallsAndKeyUnlocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Block cabinet = block(helper, "filing_cabinet");
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(pos, cabinet.defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof ILockable lockable)) {
            helper.fail("Filing cabinet is not lockable"); return;
        }
        Player player = helper.makeMockPlayer();

        ItemStack bare = new ItemStack(LockItemsRegistration.PADLOCK.get());
        if (useOn(helper, player, bare, pos) != InteractionResult.PASS || lockable.isLocked()) {
            helper.fail("A pin-less padlock installed itself"); return;
        }
        ItemStack padlock = new ItemStack(LockItemsRegistration.PADLOCK.get());
        ItemKeyPin.setPins(padlock, 777);
        if (useOn(helper, player, padlock, pos) != InteractionResult.CONSUME
                || !padlock.isEmpty() || !lockable.isLocked() || lockable.getPins() != 777 || lockable.getMod() != 0.1D) {
            helper.fail("Padlock did not install on the cabinet"); return;
        }
        ItemStack second = new ItemStack(LockItemsRegistration.PADLOCK.get());
        ItemKeyPin.setPins(second, 778);
        if (useOn(helper, player, second, pos) != InteractionResult.PASS || lockable.getPins() != 777) {
            helper.fail("A second padlock replaced an installed lock"); return;
        }
        ItemStack wrong = new ItemStack(KeyForgeMiscRegistration.KEY.get());
        ItemKeyPin.setPins(wrong, 778);
        player.setItemInHand(InteractionHand.MAIN_HAND, wrong);
        if (lockable.canAccess(player)) { helper.fail("A wrong key opened the cabinet"); return; }

        ItemStack key = new ItemStack(KeyForgeMiscRegistration.KEY.get());
        ItemKeyPin.setPins(key, 777);
        player.setItemInHand(InteractionHand.MAIN_HAND, key);
        if (!lockable.canAccess(player)) { helper.fail("The matching key did not open the cabinet"); return; }

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("key_red")));
        if (!lockable.canAccess(player)) { helper.fail("key_red did not open the cabinet"); return; }

        lockable.unlock();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (!lockable.canAccess(player) || lockable.getPins() != 777) {
            helper.fail("Unlocking lost the pins or access"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "world1")
    public static void pinPickingConsumesPin(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Block cabinet = block(helper, "filing_cabinet_steel");
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(pos, cabinet.defaultBlockState());
        ILockable lockable = (ILockable) level.getBlockEntity(pos);
        lockable.setPins(555);
        lockable.setMod(1.0D);
        lockable.lock();

        Player player = helper.makeMockPlayer();
        ItemStack pins = new ItemStack(LockItemsRegistration.PIN.get(), 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, pins);
        if (LockLogic.canAccess(lockable, player) || pins.getCount() != 3) {
            helper.fail("Picking without a screwdriver succeeded or consumed a pin"); return;
        }
        player.getInventory().setItem(5, new ItemStack(SpecialToolRegistration.item("screwdriver")));
        if (!LockLogic.canAccess(lockable, player) || pins.getCount() != 2) {
            helper.fail("Held-pin picking against a rusty-grade lock failed"); return;
        }

        lockable.setMod(0.0D);
        if (LockLogic.canAccess(lockable, player) || pins.getCount() != 1) {
            helper.fail("An unbreakable lock was picked or the pin was kept"); return;
        }

        player.getInventory().setItem(6, new ItemStack(LockItemsRegistration.PIN.get(), 1));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SpecialToolRegistration.item("screwdriver_desh")));
        lockable.setMod(1.0D);
        if (!LockLogic.canAccess(lockable, player) || countItem(player, LockItemsRegistration.PIN.get()) != 0) {
            helper.fail("Screwdriver-held picking did not consume the inventory pin"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "world1")
    public static void counterfeitKeyKitMakesTwoFakeKeys(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(pos, block(helper, "crate_iron").defaultBlockState());
        ILockable lockable = (ILockable) level.getBlockEntity(pos);
        lockable.setPins(999);
        lockable.setMod(0.1D);
        lockable.lock();
        lockable.setCheesable(true);

        Player player = helper.makeMockPlayer();
        player.getInventory().selected = 0;
        ItemStack kit = new ItemStack(LockItemsRegistration.KEY_KIT.get());
        if (useOn(helper, player, kit, pos) != InteractionResult.CONSUME) {
            helper.fail("Key kit refused a cheesable lock"); return;
        }
        ItemStack fake = KeyForgeMiscRegistration.KEY_FAKE.get().getDefaultInstance();
        int fakes = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(fake.getItem()) && ItemKeyPin.getPins(stack) == 999) fakes += stack.getCount();
        }
        if (fakes != 2 || !player.getMainHandItem().is(fake.getItem()) || ItemKeyPin.getPins(player.getMainHandItem()) != 999) {
            helper.fail("Key kit made " + fakes + " counterfeit keys"); return;
        }

        BlockPos pos2 = helper.absolutePos(new BlockPos(1, 6, 1));
        level.setBlockAndUpdate(pos2, block(helper, "crate_iron").defaultBlockState());
        ILockable stubborn = (ILockable) level.getBlockEntity(pos2);
        stubborn.setPins(111);
        stubborn.lock();
        stubborn.setCheesable(false);
        Player player2 = helper.makeMockPlayer();
        player2.getInventory().selected = 0;
        ItemStack kit2 = new ItemStack(LockItemsRegistration.KEY_KIT.get());
        if (useOn(helper, player2, kit2, pos2) != InteractionResult.PASS
                || countItem(player2, KeyForgeMiscRegistration.KEY_FAKE.get()) != 0
                || !player2.getMainHandItem().is(LockItemsRegistration.KEY_KIT.get())) {
            helper.fail("Key kit cheesed an elaborate lock"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "world1")
    public static void mufflerPlugAndPinItems(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(pos, block(helper, "charger").defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof IMuffled muffled)) {
            helper.fail("Charger is not muffle-able"); return;
        }
        Player player = helper.makeMockPlayer();
        ItemStack muffler = new ItemStack(LockItemsRegistration.UPGRADE_MUFFLER.get(), 2);
        if (useOn(helper, player, muffler, pos) != InteractionResult.CONSUME
                || !muffled.isMuffled() || muffler.getCount() != 1) {
            helper.fail("Muffler did not plug into the charger"); return;
        }
        if (useOn(helper, player, muffler, pos) != InteractionResult.PASS || muffler.getCount() != 1) {
            helper.fail("A second muffler plugged in"); return;
        }
        BlockPos stone = helper.absolutePos(new BlockPos(3, 2, 1));
        level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        if (useOn(helper, player, muffler, stone) != InteractionResult.PASS) {
            helper.fail("Muffler plugged into stone"); return;
        }
        if (LockItemsRegistration.PIN.get().getMaxStackSize() != 8
                || LockItemsRegistration.PADLOCK_RUSTY.get().getMaxStackSize() != 1
                || ((ItemLock) LockItemsRegistration.PADLOCK_RUSTY.get()).lockMod != 1.0D
                || ((ItemLock) LockItemsRegistration.PADLOCK.get()).lockMod != 0.1D
                || ((ItemLock) LockItemsRegistration.PADLOCK_REINFORCED.get()).lockMod != 0.02D
                || ((ItemLock) LockItemsRegistration.PADLOCK_UNBREAKABLE.get()).lockMod != 0.0D
                || !(LockItemsRegistration.KEY_KIT.get() instanceof ItemCounterfeitKeys)
                || !(LockItemsRegistration.UPGRADE_MUFFLER.get() instanceof ItemMuffler)) {
            helper.fail("Lock item values changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "world1")
    public static void doorAndCrateLockModes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        player.setYRot(0);

        // Blast door: padlock on the segment above forwards to the core.
        BlockPos corePos = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(corePos, DoorRegistration.BLAST_DOOR.get().defaultBlockState());
        BlockPos partPos = corePos.above();
        level.setBlockAndUpdate(partPos, DoorRegistration.BLAST_DOOR_PART.get().defaultBlockState()
                .setValue(com.hbm.port.block.door.BlastDoorPartBlock.PART, 1));
        ItemStack padlock = new ItemStack(LockItemsRegistration.PADLOCK_REINFORCED.get());
        ItemKeyPin.setPins(padlock, 2468);
        if (useOn(helper, player, padlock, partPos) != InteractionResult.CONSUME) {
            helper.fail("Padlock on a blast-door segment refused"); return;
        }
        if (!(level.getBlockEntity(corePos) instanceof BlastDoorEntity door) || !door.isLocked()
                || door.getPins() != 2468 || door.getMod() != 0.02D) {
            helper.fail("Blast-door core did not take the segment padlock"); return;
        }
        ItemStack key = new ItemStack(KeyForgeMiscRegistration.KEY.get());
        ItemKeyPin.setPins(key, 2468);
        player.setItemInHand(InteractionHand.MAIN_HAND, key);
        if (!door.canAccess(player)) { helper.fail("Blast-door key refused"); return; }

        // Generic door: a locked door ignores the passcode -1 power path; an unlocked one obeys it.
        Block doorBlock = block(helper, "cargo_door");
        BlockPos start = helper.absolutePos(new BlockPos(2, 1, 2)).atY(220);
        for (int x = -1; x <= 3; x++) for (int y = 0; y < 3; y++) for (int z = -1; z <= 1; z++) {
            level.setBlock(start.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        var placeCtx = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(doorBlock.asItem()),
                new BlockHitResult(Vec3.atCenterOf(start), Direction.UP, start, false));
        if (!doorBlock.asItem().useOn(placeCtx).consumesAction()) {
            helper.fail("Generic door did not place"); return;
        }
        com.hbm.port.block.door2.GenericDoorEntity generic = null;
        for (int x = -2; x <= 3; x++) for (int y = 0; y < 3; y++) for (int z = -2; z <= 2; z++) {
            if (level.getBlockEntity(start.offset(x, y, z)) instanceof com.hbm.port.block.door2.GenericDoorEntity candidate) generic = candidate;
        }
        if (generic == null) { helper.fail("Generic door has no lockable core"); return; }
        generic.setPins(1357);
        generic.lock();
        if (generic.tryToggle(-1)) { helper.fail("Power opened a locked generic door"); return; }
        generic.unlock();
        if (!generic.tryToggle(-1)) { helper.fail("Power did not open an unlocked generic door"); return; }

        // Storage crate: padlock engages the automation lock flags.
        BlockPos cratePos = helper.absolutePos(new BlockPos(1, 8, 3));
        level.setBlockAndUpdate(cratePos, block(helper, "crate_iron").defaultBlockState());
        ILockable crate = (ILockable) level.getBlockEntity(cratePos);
        ItemStack cratePadlock = new ItemStack(LockItemsRegistration.PADLOCK.get());
        ItemKeyPin.setPins(cratePadlock, 8642);
        if (useOn(helper, player, cratePadlock, cratePos) != InteractionResult.CONSUME || !crate.isLocked()) {
            helper.fail("Padlock did not lock the storage crate"); return;
        }
        net.minecraft.world.WorldlyContainer container = (net.minecraft.world.WorldlyContainer) level.getBlockEntity(cratePos);
        if (container.canPlaceItemThroughFace(0, new ItemStack(Items.APPLE), Direction.DOWN)
                || container.canTakeItemThroughFace(0, new ItemStack(Items.APPLE), Direction.DOWN)) {
            helper.fail("A locked crate still automates"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "world1")
    public static void wandLootFillsAndLocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Block wandLoot = block(helper, "wand_loot");
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(pos, wandLoot.defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof WandLootEntity loot)) {
            helper.fail("Wand-loot entity missing"); return;
        }
        Player player = helper.makeMockPlayer();
        ItemStack padlock = new ItemStack(LockItemsRegistration.PADLOCK.get());
        ItemKeyPin.setPins(padlock, 31337);
        player.setItemInHand(InteractionHand.MAIN_HAND, padlock);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        ((WandLootBlock) wandLoot).use(wandLoot.defaultBlockState(), level, pos, player, InteractionHand.MAIN_HAND, hit);
        if (loot.lockCode != 31337 || loot.lockMod != 0.1F) {
            helper.fail("Padlock did not record on the wand: " + loot.lockCode + "/" + loot.lockMod); return;
        }
        loot.replaceBlock = block(helper, "crate_iron");
        loot.poolName = LootPoolsPile.POOL_PILE_BONES;
        loot.minItems = 3;
        loot.maxItems = 3;
        ((WandLootBlock) wandLoot).explode(level, pos);
        helper.runAfterDelay(4, () -> {
            if (!level.getBlockState(pos).is(block(helper, "crate_iron"))) {
                helper.fail("Wand loot did not replace with the crate"); return;
            }
            if (!(level.getBlockEntity(pos) instanceof Container container)) {
                helper.fail("Replacement crate has no inventory"); return;
            }
            int items = 0;
            for (int i = 0; i < container.getContainerSize(); i++) items += container.getItem(i).getCount();
            if (items != 3) { helper.fail("Wand loot filled " + items + " crate items, not 3"); return; }
            if (!(level.getBlockEntity(pos) instanceof ILockable crate) || !crate.isLocked()
                    || crate.getPins() != 31337 || Math.abs(crate.getMod() - 0.1D) > 0.001D || !crate.isCheesable()) {
                helper.fail("Wand loot did not lock the crate with the recorded padlock"); return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "world1")
    public static void hiveNestLootRolls(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(2, 10, 2));
        clear(level, origin);
        GlyphidHive.generateSmall(level, origin.getX(), origin.getY(), origin.getZ(), new QueueRandom(), false, true);
        // QueueRandom(0): rollers pick 0 everywhere (mod bound), so nest cells take the skull.
        int skulls = countBlocks(level, origin, Blocks.SKELETON_SKULL);
        int lootPiles = countBlocks(level, origin, LaddersRegistration.LOOT.get());
        if (skulls != 9 || lootPiles != 0) {
            helper.fail("Roll-0 nest cells are " + skulls + " skulls / " + lootPiles + " piles"); return;
        }

        BlockPos bonesOrigin = origin.offset(0, 24, 0);
        clear(level, bonesOrigin);
        GlyphidHive.generateSmall(level, bonesOrigin.getX(), bonesOrigin.getY(), bonesOrigin.getZ(),
                new FixedRollRandom(1), false, true);
        lootPiles = countBlocks(level, bonesOrigin, LaddersRegistration.LOOT.get());
        if (lootPiles != 9) { helper.fail("Roll-1 nest piles: " + lootPiles); return; }
        for (int j = 0; j < 5; j++) for (int i = 0; i < 11; i++) for (int k = 0; k < 11; k++) {
            if (GlyphidHive.SCHEMATIC_SMALL[4 - j][i][k] != 3) continue;
            BlockPos pos = bonesOrigin.offset(i - 5, j - 2, k - 5);
            if (!(level.getBlockEntity(pos) instanceof LootPile pile) || pile.items().size() != 4
                    || pile.items().stream().anyMatch(item -> !item.stack().is(Items.BONE))) {
                helper.fail("A roll-1 nest pile is not four bones at " + pos); return;
            }
        }

        BlockPos hiveOrigin = origin.offset(0, 48, 0);
        clear(level, hiveOrigin);
        GlyphidHive.generateSmall(level, hiveOrigin.getX(), hiveOrigin.getY(), hiveOrigin.getZ(),
                new FixedRollRandom(2), false, true);
        lootPiles = countBlocks(level, hiveOrigin, LaddersRegistration.LOOT.get());
        int skulls2 = countBlocks(level, hiveOrigin, Blocks.SKELETON_SKULL);
        int spawners = countBlocks(level, hiveOrigin, Glyphid2Registration.GLYPHID_SPAWNER.get());
        if (lootPiles != 9 || skulls2 != 0 || spawners != 0) {
            helper.fail("Roll-2 nest result: " + lootPiles + "/" + skulls2 + "/" + spawners); return;
        }
        for (int j = 0; j < 5; j++) for (int i = 0; i < 11; i++) for (int k = 0; k < 11; k++) {
            if (GlyphidHive.SCHEMATIC_SMALL[4 - j][i][k] != 3) continue;
            BlockPos pos = hiveOrigin.offset(i - 5, j - 2, k - 5);
            if (!(level.getBlockEntity(pos) instanceof LootPile pile) || pile.items().size() != 5
                    || pile.items().stream().anyMatch(item -> item.stack().isEmpty())) {
                helper.fail("A roll-2 nest pile is wrong at " + pos); return;
            }
        }

        BlockPos dryOrigin = origin.offset(0, 72, 0);
        clear(level, dryOrigin);
        GlyphidHive.generateSmall(level, dryOrigin.getX(), dryOrigin.getY(), dryOrigin.getZ(),
                new FixedRollRandom(2), false, false);
        if (countBlocks(level, dryOrigin, LaddersRegistration.LOOT.get()) != 0
                || countBlocks(level, dryOrigin, Glyphid2Registration.GLYPHID_BASE.get()) != 229) {
            helper.fail("Loot-disabled hive still made nest piles"); return;
        }
        helper.succeed();
    }

    private static void clear(ServerLevel level, BlockPos origin) {
        for (int x = -6; x <= 6; x++) for (int y = -3; y <= 3; y++) for (int z = -6; z <= 6; z++) {
            level.setBlock(origin.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    private static int countBlocks(ServerLevel level, BlockPos origin, Block block) {
        int total = 0;
        for (int x = -5; x <= 5; x++) for (int y = -2; y <= 2; y++) for (int z = -5; z <= 5; z++) {
            if (level.getBlockState(origin.offset(x, y, z)).is(block)) total++;
        }
        return total;
    }

    /** Every bounded roll returns the same value (clamped), like the hiveworld FixedRandom. */
    private static final class FixedRollRandom extends QueueRandom {
        private final int roll;

        FixedRollRandom(int roll) {
            super(0);
            this.roll = roll;
        }

        @Override
        public int nextInt(int bound) {
            return bound <= 0 ? 0 : Math.min(roll, bound - 1);
        }
    }

    @GameTest(template = "empty", batch = "world1")
    public static void lockRecipesAndAssets(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        for (String name : new String[] {"pin", "key_kit", "padlock", "padlock_rusty", "padlock_reinforced",
                "upgrade_muffler", "machine_keyforge", "padlock_unbreakable"}) {
            if (recipes.byKey(id(name)).isEmpty()) {
                helper.fail("Missing crafting recipe hbm:" + name); return;
            }
        }
        for (String tex : new String[] {"padlock", "padlock_rusty", "padlock_reinforced", "padlock_unbreakable",
                "key_pair", "pin", "upgrade_muffler"}) {
            try (InputStream stream = World1GameTests.class.getResourceAsStream("/assets/hbm/textures/item/" + tex + ".png")) {
                if (stream == null || stream.readAllBytes().length == 0) {
                    helper.fail("Missing item texture " + tex); return;
                }
            } catch (java.io.IOException e) {
                helper.fail("Unreadable item texture " + tex); return;
            }
        }
        for (String model : new String[] {"padlock", "padlock_rusty", "padlock_reinforced", "padlock_unbreakable",
                "key_kit", "pin", "upgrade_muffler", "deco_loot"}) {
            if (World1GameTests.class.getResourceAsStream("/assets/hbm/models/item/" + model + ".json") == null) {
                helper.fail("Missing item model " + model); return;
            }
        }
        if (!LockItemsRegistration.PADLOCK.get().getDescriptionId().equals("item.hbm.padlock")
                || !LockItemsRegistration.KEY_KIT.get().getDescriptionId().equals("item.hbm.key_kit")
                || !LaddersRegistration.LOOT.get().getDescriptionId().equals("block.hbm.deco_loot")) {
            helper.fail("Lock item description ids changed"); return;
        }
        Set<String> creative = Set.of(
                LockItemsRegistration.PIN.get().getDescriptionId(),
                LockItemsRegistration.PADLOCK_UNBREAKABLE.get().getDescriptionId());
        if (!creative.contains("item.hbm.pin") || item("padlock_unbreakable") == null) {
            helper.fail("Lock items are not registered"); return;
        }
        helper.succeed();
    }
}
