package com.hbm.port.block.bomb;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for conventional explosives stage 1: registration and original block values, fuse
 * and trigger paths, exact blast radii and drop modes, the detonator NBT link, the landmine trigger
 * and damage maths, and the NBT round trips.
 *
 * <p>Blast tests use an empty area at world coordinates far from the game-test grid so a radius-25
 * naval mine cannot damage another test's structure.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ExplosivesGameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final int FAR_BASE = 4000;

    @GameTest(template = "empty")
    public static void explosivesAreRegistered(GameTestHelper helper) {
        String[] tntFamily = {"tnt_ntm", "dynamite", "c4", "semtex"};
        for (String id : tntFamily) {
            Block block = block(id);
            if (block == Blocks.AIR) { helper.fail("Missing block " + id); return; }
            if (!(block instanceof ExplosiveTntBlock)) { helper.fail(id + " is not an ExplosiveTntBlock"); return; }
            if (block.getExplosionResistance() != 0F || block.defaultBlockState().getDestroySpeed(helper.getLevel(), BlockPos.ZERO) != 0F) {
                helper.fail(id + " lost its original hardness 0 / resistance 0"); return;
            }
            if (item(id) == null) { helper.fail("Missing block item " + id); return; }
            if (block.getLootTable().equals(BuiltInLootTables.EMPTY)) {
                helper.fail(id + " lost its self loot table"); return;
            }
        }
        for (String id : new String[]{"block_c4", "block_semtex"}) {
            Block block = block(id);
            if (!(block instanceof PlasticExplosiveBlock)) { helper.fail(id + " is not a plastic explosive"); return; }
            if (block.getExplosionResistance() != 2F || block.defaultBlockState().getDestroySpeed(helper.getLevel(), BlockPos.ZERO) != 2F) {
                helper.fail(id + " lost its original hardness 2 / resistance 2"); return;
            }
            if (item(id) == null) { helper.fail("Missing block item " + id); return; }
        }
        for (String id : new String[]{"charge_dynamite", "charge_miner", "charge_c4", "charge_semtex"}) {
            Block block = block(id);
            if (!(block instanceof ChargeBlock charge)) { helper.fail(id + " is not a ChargeBlock"); return; }
            if (charge.kind().id().equals(id) == false) { helper.fail(id + " carries the wrong ChargeKind"); return; }
            if (block.getExplosionResistance() != 1F || block.defaultBlockState().getDestroySpeed(helper.getLevel(), BlockPos.ZERO) != 0F) {
                helper.fail(id + " lost its original hardness 0 / resistance 1"); return;
            }
            if (!block.getLootTable().equals(BuiltInLootTables.EMPTY)) {
                helper.fail(id + " must have no loot table"); return;
            }
            if (item(id) == null) { helper.fail("Missing charge block item " + id); return; }
        }
        for (String id : new String[]{"mine_ap", "mine_he", "mine_shrap", "mine_fat", "mine_naval"}) {
            Block block = block(id);
            if (!(block instanceof LandmineBlock mine)) { helper.fail(id + " is not a LandmineBlock"); return; }
            if (mine.kind().id().equals(id) == false) { helper.fail(id + " carries the wrong LandmineKind"); return; }
            if (block.getExplosionResistance() != 5F || block.defaultBlockState().getDestroySpeed(helper.getLevel(), BlockPos.ZERO) != 1F) {
                helper.fail(id + " lost its original hardness 1 / resistance 5"); return;
            }
            if (!block.getLootTable().equals(BuiltInLootTables.EMPTY)) {
                helper.fail(id + " must have no loot table"); return;
            }
            if (item(id) == null) { helper.fail("Missing mine block item " + id); return; }
        }
        if (BuiltInRegistries.ENTITY_TYPE.get(id("entity_ntm_tnt_primed"))
                != ExplosivesRegistration.PRIMED_TNT.get()) {
            helper.fail("The primed-TNT entity is not registered"); return;
        }
        if (BuiltInRegistries.BLOCK_ENTITY_TYPE.get(id("tileentity_explosive_charge"))
                != ExplosivesRegistration.CHARGE_ENTITY.get()) {
            helper.fail("The charge block entity is not registered"); return;
        }
        if (BuiltInRegistries.BLOCK_ENTITY_TYPE.get(id("tileentity_landmine"))
                != ExplosivesRegistration.LANDMINE_ENTITY.get()) {
            helper.fail("The landmine block entity is not registered"); return;
        }
        if (ExplosivesRegistration.DETONATOR.get().getMaxStackSize() != 1
                || ExplosivesRegistration.DETONATOR_MULTI.get().getMaxStackSize() != 1) {
            helper.fail("A detonator must stack to 1"); return;
        }
        if (ExplosivesRegistration.creativeItems().size() != 17) {
            helper.fail("Expected 15 blocks + 2 detonators in the creative list, got "
                    + ExplosivesRegistration.creativeItems().size()); return;
        }
        for (String id : new String[]{"tnt_ntm", "dynamite", "c4", "semtex"}) {
            if (((BombBlock) block(id)).detonatorTriggerable()) {
                helper.fail(id + " must not be detonator-triggerable (it was not IBomb in 1.7.10)");
                return;
            }
        }
        for (String id : new String[]{"block_c4", "block_semtex", "charge_dynamite", "charge_miner",
                "charge_c4", "charge_semtex", "mine_ap", "mine_he", "mine_shrap", "mine_fat", "mine_naval"}) {
            if (!((BombBlock) block(id)).detonatorTriggerable()) {
                helper.fail(id + " must stay detonator-triggerable"); return;
            }
        }
        if (!new ItemStack(ExplosivesRegistration.DETONATOR.get()).getDescriptionId()
                .equals("item.hbm.detonator")) {
            helper.fail("The detonator lost its original translation key"); return;
        }
        for (String id : new String[]{"block_c4", "block_semtex", "charge_dynamite", "charge_miner",
                "charge_c4", "charge_semtex", "mine_ap", "mine_he", "mine_shrap", "mine_fat", "mine_naval"}) {
            if (!block(id).defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(id + " is missing from the slice-local pickaxe tag"); return;
            }
        }
        for (String id : new String[]{"tnt_ntm", "dynamite", "c4", "semtex"}) {
            if (block(id).defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(id + " must stay outside the pickaxe tag (Material.tnt)"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fuseValuesAndTriggersMatchOriginal(GameTestHelper helper) {
        if (PrimedExplosiveEntity.DEFAULT_FUSE != 80 || ExplosiveTntBlock.POP_FUSE != 20
                || ExplosiveTntBlock.FIRE_ENCOURAGEMENT != 15 || ExplosiveTntBlock.FLAMMABILITY != 100) {
            helper.fail("The original fuse/flammability constants changed"); return;
        }
        if (ChargeKind.DYNAMITE.radius() != 4F || ChargeKind.MINER.radius() != 4F
                || ChargeKind.C4.radius() != 15F || ChargeKind.SEMTEX.radius() != 10F) {
            helper.fail("A charge radius changed"); return;
        }
        if (ChargeBlock.nextTimer(0) != 100 || ChargeBlock.nextTimer(100) != 200
                || ChargeBlock.nextTimer(200) != 300 || ChargeBlock.nextTimer(300) != 600
                || ChargeBlock.nextTimer(600) != 1200 || ChargeBlock.nextTimer(1200) != 3600
                || ChargeBlock.nextTimer(3600) != 6000 || ChargeBlock.nextTimer(6000) != 0) {
            helper.fail("The charge timer cycle changed"); return;
        }

        ServerLevel level = helper.getLevel();
        BlockPos pos = far(1, 0, 0, 0);
        level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        primedNear(level, pos).forEach(PrimedExplosiveEntity::discard);
        PrimedExplosiveEntity primed = new PrimedExplosiveEntity(level, pos.getX() + 0.5D,
                pos.getY() + 0.5D, pos.getZ() + 0.5D, null, ExplosivesRegistration.TNT.get());
        level.addFreshEntity(primed);
        for (int i = 0; i < 80; i++) primed.tick();
        if (primed.isRemoved()) { helper.fail("The 80 fuse TNT fired before the 81st update"); return; }
        primed.tick();
        if (!primed.isRemoved()) { helper.fail("The 80 tick fuse did not fire"); return; }

        BlockState tntState = ExplosivesRegistration.TNT.get().defaultBlockState();
        // Same-tick queries require an entity-tracked chunk. The remote chunk may only be loaded.
        BlockPos tracked = helper.absolutePos(new BlockPos(1, 1, 1));
        ((ExplosiveTntBlock) ExplosivesRegistration.TNT.get()).onBlownUp(level, tracked, tntState);
        List<PrimedExplosiveEntity> chained = primedNear(level, tracked);
        if (chained.size() != 1 || chained.get(0).fuse < 10 || chained.get(0).fuse > 29) {
            helper.fail("The pop fuse must be rand(20) + 10"); return;
        }
        chained.forEach(PrimedExplosiveEntity::discard);

        BlockPos redstonePos = far(2, 0, 0, 0);
        BlockPos tntPos = redstonePos.east();
        level.setBlockAndUpdate(redstonePos, Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(tntPos, tntState);
        if (!level.getBlockState(tntPos).isAir()) {
            helper.fail("Redstone did not prime the TNT block"); return;
        }
        primedNear(level, tntPos).forEach(PrimedExplosiveEntity::discard);

        BlockPos netherrack = far(3, 0, 0, 0);
        level.setBlockAndUpdate(netherrack, Blocks.NETHERRACK.defaultBlockState());
        level.setBlockAndUpdate(netherrack.above(), Blocks.FIRE.defaultBlockState());
        BlockPos fireTnt = netherrack.above().east();
        level.setBlockAndUpdate(fireTnt, tntState);
        if (!level.getBlockState(fireTnt).isAir()) {
            helper.fail("A neighbouring fire did not ignite the TNT block"); return;
        }
        primedNear(level, fireTnt).forEach(PrimedExplosiveEntity::discard);
        level.setBlockAndUpdate(netherrack.above(), Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    /** Every primed explosive around {@code pos}, including entities in not-yet-ticking sections. */
    private static List<PrimedExplosiveEntity> primedNear(ServerLevel level, BlockPos pos) {
        AABB box = new AABB(pos).inflate(2D);
        List<PrimedExplosiveEntity> found = new java.util.ArrayList<>();
        for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
            if (entity instanceof PrimedExplosiveEntity primed && box.contains(primed.position())) {
                found.add(primed);
            }
        }
        return found;
    }

    @GameTest(template = "empty")
    public static void blastRadiiAndBlockDestruction(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Block[] blocks = {ExplosivesRegistration.TNT.get(), ExplosivesRegistration.DYNAMITE.get(),
                ExplosivesRegistration.C4.get(), ExplosivesRegistration.SEMTEX.get()};
        float[] radii = {10F, 8F, 15F, 12F};
        for (int i = 0; i < blocks.length; i++) {
            BlockPos center = far(10 + i, 0, 0, 0);
            BlockPos near = center.offset(2, 0, 0);
            BlockPos far = center.offset(40, 0, 0);
            level.setBlockAndUpdate(near, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(far, Blocks.STONE.defaultBlockState());
            ((ExplosiveTntBlock) blocks[i]).explodeEntity(level, center.getX() + 0.5D,
                    center.getY() + 0.5D, center.getZ() + 0.5D, null);
            if (!level.getBlockState(near).isAir()) {
                helper.fail(blocks[i].getDescriptionId() + " did not destroy a stone block two blocks away");
                return;
            }
            if (level.getBlockState(far).isAir()) {
                helper.fail(blocks[i].getDescriptionId() + " reached a block 40 blocks away");
                return;
            }
        }
        if (ExplosivesRegistration.TNT.get() instanceof ExplosiveTntBlock tnt
                && (tnt.blastRadius() != 10F || !tnt.causesFire())) {
            helper.fail("TNT must keep radius 10 and fire"); return;
        }
        if (ExplosivesRegistration.DYNAMITE.get() instanceof ExplosiveTntBlock dynamite
                && (dynamite.blastRadius() != 8F || !dynamite.causesFire())) {
            helper.fail("Dynamite must keep radius 8 and fire"); return;
        }
        if (ExplosivesRegistration.C4.get() instanceof ExplosiveTntBlock c4
                && (c4.blastRadius() != 15F || !c4.causesFire())) {
            helper.fail("C4 must keep radius 15 and fire"); return;
        }
        if (ExplosivesRegistration.SEMTEX.get() instanceof ExplosiveTntBlock semtex
                && (semtex.blastRadius() != 12F || !semtex.causesFire())) {
            helper.fail("Semtex must keep radius 12 and fire"); return;
        }
        if (PlasticExplosiveBlock.BLAST_RADIUS != 20F) {
            helper.fail("The plastic explosive radius must stay 20"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dropModesMatchOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int all = plankBlast(level, far(30, 0, 0, 0), ChargeKind.SEMTEX);
        if (all != 6) {
            helper.fail("Semtex must drop all six planks, dropped " + all); return;
        }
        int none = plankBlast(level, far(31, 0, 0, 0), ChargeKind.C4);
        if (none != 0) {
            helper.fail("C4 must not drop any planks, dropped " + none); return;
        }
        int plastic = plankBlast(level, far(32, 0, 0, 0), null);
        if (plastic != 0) {
            helper.fail("The plastic explosive must not drop blocks, dropped " + plastic); return;
        }
        if (ChargeKind.DYNAMITE.drops() != BombExplosion.DropMode.NORMAL
                || ChargeKind.MINER.drops() != BombExplosion.DropMode.ALL
                || ChargeKind.SEMTEX.fortune() != 3) {
            helper.fail("A charge drop mode changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chargeTimerAndSupportExplode(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = far(40, 0, 0, 0);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, ExplosivesRegistration.CHARGE_DYNAMITE.get().defaultBlockState());
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof ChargeBlockEntity charge)) {
            helper.fail("The charge block entity was not created"); return;
        }
        if (charge.started || charge.timer != 0) {
            helper.fail("A fresh charge must be unarmed with timer 0"); return;
        }
        charge.timer = 2;
        charge.started = true;
        BlockState state = level.getBlockState(pos);
        ChargeBlockEntity.serverTick(level, pos, state, charge);
        if (level.getBlockState(pos).isAir()) { helper.fail("The charge fired one tick early"); return; }
        ChargeBlockEntity.serverTick(level, pos, state, charge);
        if (!level.getBlockState(pos).isAir()) { helper.fail("The charge did not fire at timer 0"); return; }

        BlockPos unsupported = far(41, 0, 0, 0);
        level.setBlockAndUpdate(unsupported.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(unsupported, ExplosivesRegistration.CHARGE_MINER.get().defaultBlockState());
        level.removeBlock(unsupported.below(), false);
        level.neighborChanged(unsupported, Blocks.STONE, unsupported.below());
        if (!level.getBlockState(unsupported).isAir()) {
            helper.fail("A charge without its support must be removed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void detonatorLinksAndTriggers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack detonator = new ItemStack(ExplosivesRegistration.DETONATOR.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, detonator);

        BlockPos chargePos = far(50, 0, 0, 0);
        level.setBlockAndUpdate(chargePos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(chargePos, ExplosivesRegistration.CHARGE_DYNAMITE.get().defaultBlockState());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(chargePos), Direction.UP, chargePos, false);
        player.setShiftKeyDown(true);
        InteractionResult linked = detonator.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        if (!linked.consumesAction()) { helper.fail("Shift-right-click did not link the detonator"); return; }
        CompoundTag tag = detonator.getTag();
        if (tag == null || tag.getInt(DetonatorItem.KEY_X) != chargePos.getX()
                || tag.getInt(DetonatorItem.KEY_Y) != chargePos.getY()
                || tag.getInt(DetonatorItem.KEY_Z) != chargePos.getZ()) {
            helper.fail("The detonator did not store the original x/y/z NBT"); return;
        }
        player.setShiftKeyDown(false);
        detonator.use(level, player, InteractionHand.MAIN_HAND);
        if (!level.getBlockState(chargePos).isAir()) {
            helper.fail("The linked detonator did not trigger the charge"); return;
        }
        ItemStack roundTrip = ItemStack.of(detonator.save(new CompoundTag()));
        CompoundTag copy = roundTrip.getTag();
        if (copy == null || copy.getInt(DetonatorItem.KEY_X) != chargePos.getX()) {
            helper.fail("The detonator NBT did not survive an item round-trip"); return;
        }

        ItemStack multi = new ItemStack(ExplosivesRegistration.DETONATOR_MULTI.get());
        BlockPos first = far(51, 0, 0, 0);
        BlockPos second = far(51, 2, 0, 0);
        MultiDetonatorItem.addLocation(multi, first);
        MultiDetonatorItem.addLocation(multi, second);
        if (MultiDetonatorItem.getLocations(multi).size() != 2) {
            helper.fail("The multi detonator did not keep both positions"); return;
        }
        CompoundTag multiTag = multi.getOrCreateTag();
        multiTag.putIntArray(MultiDetonatorItem.KEY_X, new int[0]);
        multiTag.putIntArray(MultiDetonatorItem.KEY_Y, new int[0]);
        multiTag.putIntArray(MultiDetonatorItem.KEY_Z, new int[0]);
        if (!MultiDetonatorItem.getLocations(multi).isEmpty()) {
            helper.fail("Clearing the multi detonator arrays did not clear the links"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void landmineTriggersOnlyWhenPrimed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = far(60, 0, 0, 0);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        BlockState state = ExplosivesRegistration.MINE_AP.get().defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        if (!(level.getBlockEntity(pos) instanceof LandmineBlockEntity mine)) {
            helper.fail("The landmine block entity was not created"); return;
        }
        Zombie zombie = new Zombie(EntityType.ZOMBIE, level);
        zombie.moveTo(pos.getX() + 1.5D, pos.getY(), pos.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(zombie);
        LandmineBlockEntity.serverTick(level, pos, state, mine);
        if (mine.isPrimed) {
            helper.fail("A mine next to a mob must not arm (the original returns early)"); return;
        }
        zombie.moveTo(pos.getX() + 64D, pos.getY(), pos.getZ());
        zombie.discard();
        // The plot is a fixed world position; mobs left there by other tests would keep the mine unarmed.
        level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                new net.minecraft.world.phys.AABB(pos).inflate(16)).forEach(net.minecraft.world.entity.Entity::discard);
        LandmineBlockEntity.serverTick(level, pos, state, mine);
        if (!mine.isPrimed) { helper.fail("The mine did not arm after the mob left"); return; }
        Zombie victim = new Zombie(EntityType.ZOMBIE, level);
        victim.moveTo(pos.getX() + 1.5D, pos.getY(), pos.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(victim);
        LandmineBlockEntity.serverTick(level, pos, state, mine);
        if (!level.getBlockState(pos).isAir()) { helper.fail("The armed mine did not explode"); return; }
        victim.discard();

        BlockPos waitingPos = far(61, 0, 0, 0);
        level.setBlockAndUpdate(waitingPos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(waitingPos, state);
        LandmineBlockEntity waiting = (LandmineBlockEntity) level.getBlockEntity(waitingPos);
        waiting.waitingForPlayer = true;
        LandmineBlockEntity.serverTick(level, waitingPos, state, waiting);
        if (!waiting.waitingForPlayer || waiting.isPrimed) {
            helper.fail("A waiting worldgen mine must stay unarmed without a player");
            return;
        }
        waiting.waitingForPlayer = false;
        // Same as above: a mob that another test left near this fixed plot would keep the mine unarmed.
        level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                new net.minecraft.world.phys.AABB(waitingPos).inflate(16)).forEach(net.minecraft.world.entity.Entity::discard);
        LandmineBlockEntity.serverTick(level, waitingPos, state, waiting);
        if (!waiting.isPrimed) {
            helper.fail("The mine did not arm after the waiting flag cleared");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void landmineTableAndDamageMatchOriginal(GameTestHelper helper) {
        if (LandmineKind.AP.range() != 1.5D || LandmineKind.AP.height() != 1D
                || LandmineKind.AP.radius() != 3F || LandmineKind.AP.damage() != 10F
                || LandmineKind.AP.resolution() != 0) {
            helper.fail("mine_ap values changed"); return;
        }
        if (LandmineKind.HE.range() != 2D || LandmineKind.HE.height() != 5D
                || LandmineKind.HE.radius() != 4F || LandmineKind.HE.damage() != 35F
                || LandmineKind.HE.resolution() != 16 || LandmineKind.HE.nodeDist() != 1D) {
            helper.fail("mine_he values changed"); return;
        }
        if (LandmineKind.SHRAP.range() != 1.5D || LandmineKind.SHRAP.radius() != 3F
                || LandmineKind.SHRAP.damage() != 7.5F) {
            helper.fail("mine_shrap values changed"); return;
        }
        if (LandmineKind.NAVAL.range() != 2.5D || LandmineKind.NAVAL.radius() != 25F
                || LandmineKind.NAVAL.damage() != 60F || LandmineKind.NAVAL.resolution() != 32
                || LandmineKind.NAVAL.allocator() != BombExplosion.Allocator.WATER
                || LandmineKind.NAVAL.offset() != 5D) {
            helper.fail("mine_naval values changed"); return;
        }
        if (LandmineKind.FAT.radius() != 10F || LandmineKind.FAT.damage() != 100F
                || LandmineKind.FAT.rangeMod() != 1.5F || LandmineKind.FAT.nodeDist() != 2D
                || LandmineKind.FAT.resolution() != 64) {
            helper.fail("mine_fat values changed"); return;
        }
        if (LandmineKind.AP.minX() != 5 || LandmineKind.AP.maxY() != 1
                || LandmineKind.HE.minX() != 4 || LandmineKind.HE.maxY() != 2
                || LandmineKind.FAT.minZ() != 4 || LandmineKind.FAT.maxY() != 6
                || LandmineKind.NAVAL.maxY() != 16) {
            helper.fail("A landmine outline box changed"); return;
        }

        ServerLevel level = helper.getLevel();
        // The golem must be queryable immediately, before the next chunk tracking update.
        BlockPos center = helper.absolutePos(new BlockPos(1, 1, 1)).atY(220);
        level.setBlockAndUpdate(center.below(), Blocks.STONE.defaultBlockState());
        IronGolem golem = new IronGolem(EntityType.IRON_GOLEM, level);
        golem.moveTo(center.getX() + 1.5D, center.getY(), center.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(golem);
        AABB box = golem.getBoundingBox();
        double explosionX = center.getX() + 0.5D;
        double explosionY = center.getY() + 0.5D;
        double explosionZ = center.getZ() + 0.5D;
        double xDist = box.minX <= explosionX && box.maxX >= explosionX ? 0D
                : Math.min(Math.abs(box.minX - explosionX), Math.abs(box.maxX - explosionX));
        double yDist = box.minY <= explosionY && box.maxY >= explosionY ? 0D
                : Math.min(Math.abs(box.minY - explosionY), Math.abs(box.maxY - explosionY));
        double zDist = box.minZ <= explosionZ && box.maxZ >= explosionZ ? 0D
                : Math.min(Math.abs(box.minZ - explosionZ), Math.abs(box.maxZ - explosionZ));
        double scaled = Math.sqrt(xDist * xDist + yDist * yDist + zDist * zDist) / (4D * 2D);
        float expected = (float) (35D * (1D - scaled));
        LandmineKind.HE.explode(level, center);
        float actual = golem.getMaxHealth() - golem.getHealth();
        if (Math.abs(actual - expected) > 0.01F) {
            helper.fail("mine_he dealt " + actual + " instead of the smooth " + expected); return;
        }
        golem.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nbtRoundTrips(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = far(80, 0, 0, 0);
        PrimedExplosiveEntity entity = new PrimedExplosiveEntity(level, pos.getX() + 0.5D,
                pos.getY() + 0.5D, pos.getZ() + 0.5D, null, ExplosivesRegistration.C4.get());
        entity.fuse = 37;
        CompoundTag entityTag = entity.saveWithoutId(new CompoundTag());
        if (entityTag.getInt("Fuse") != 37
                || !entityTag.getString("Tile").equals("hbm:c4")) {
            helper.fail("The primed entity did not write the original Fuse/Tile keys"); return;
        }
        PrimedExplosiveEntity loaded = new PrimedExplosiveEntity(
                ExplosivesRegistration.PRIMED_TNT.get(), level);
        loaded.load(entityTag);
        if (loaded.fuse != 37 || loaded.getBomb() != ExplosivesRegistration.C4.get()) {
            helper.fail("The primed entity NBT did not round-trip"); return;
        }

        BlockState chargeState = ExplosivesRegistration.CHARGE_C4.get().defaultBlockState();
        ChargeBlockEntity charge = new ChargeBlockEntity(pos, chargeState);
        charge.timer = 600;
        charge.started = true;
        CompoundTag chargeTag = charge.saveWithoutMetadata();
        ChargeBlockEntity chargeLoaded = new ChargeBlockEntity(pos, chargeState);
        chargeLoaded.load(chargeTag);
        if (chargeLoaded.timer != 600 || !chargeLoaded.started) {
            helper.fail("The charge block entity NBT did not round-trip"); return;
        }

        BlockState mineState = ExplosivesRegistration.MINE_FAT.get().defaultBlockState();
        LandmineBlockEntity mine = new LandmineBlockEntity(pos, mineState);
        mine.isPrimed = true;
        mine.waitingForPlayer = false;
        CompoundTag mineTag = mine.saveWithoutMetadata();
        LandmineBlockEntity mineLoaded = new LandmineBlockEntity(pos, mineState);
        mineLoaded.load(mineTag);
        if (!mineLoaded.isPrimed || mineLoaded.waitingForPlayer) {
            helper.fail("The landmine NBT did not round-trip"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ helpers */

    private static int plankBlast(ServerLevel level, BlockPos center, ChargeKind kind) {
        BlockPos[] positions = {center.east(), center.west(), center.above(), center.below(),
                center.north(), center.south()};
        for (BlockPos pos : positions) {
            level.setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState());
        }
        if (kind != null) {
            kind.explode(level, center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D);
        } else {
            ((PlasticExplosiveBlock) ExplosivesRegistration.BLOCK_C4.get())
                    .explode(level, center);
        }
        AABB box = new AABB(Vec3.atCenterOf(center), Vec3.atCenterOf(center)).inflate(24D);
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, box,
                item -> item.getItem().is(Blocks.OAK_PLANKS.asItem()));
        int count = items.size();
        items.forEach(ItemEntity::discard);
        for (BlockPos pos : positions) {
            if (!level.getBlockState(pos).isAir()) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        return count;
    }

    /**
     * The mine textures are cut-outs and the models had neither a render type nor a parent. A
     * solid-layer model showed the transparent texels and the item had no block display
     * transforms, so it rendered crooked in the inventory and in hand.
     */
    @GameTest(template = "empty")
    public static void landmineModelsMatchTheirShapesAndItemTransforms(GameTestHelper helper) {
        for (LandmineKind kind : LandmineKind.values()) {
            JsonObject model = json(helper, "/assets/hbm/models/block/" + kind.id() + ".json");
            if (model == null) return;
            if (!"minecraft:block/block".equals(model.get("parent").getAsString())
                    || !"minecraft:cutout".equals(model.get("render_type").getAsString())) {
                helper.fail(kind.id() + " must inherit block display transforms and use cutout"); return;
            }
            JsonObject element = model.getAsJsonArray("elements").get(0).getAsJsonObject();
            JsonArray from = element.getAsJsonArray("from");
            JsonArray to = element.getAsJsonArray("to");
            int[][] expected = {{kind.minX(), kind.minY(), kind.minZ()},
                    {kind.maxX(), kind.maxY(), kind.maxZ()}};
            for (int axis = 0; axis < 3; axis++) {
                if (from.get(axis).getAsInt() != expected[0][axis]
                        || to.get(axis).getAsInt() != expected[1][axis]) {
                    helper.fail(kind.id() + " model does not match its collision box"); return;
                }
            }
        }
        helper.succeed();
    }

    private static JsonObject json(GameTestHelper helper, String path) {
        try (java.io.InputStream stream = ExplosivesGameTests.class.getResourceAsStream(path)) {
            if (stream == null) {
                helper.fail("Missing resource " + path);
                return null;
            }
            return com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(stream,
                    java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            helper.fail("Could not read " + path + ": " + e.getMessage());
            return null;
        }
    }

    private static BlockPos far(int index, int x, int y, int z) {
        return new BlockPos(FAR_BASE + index * 64 + x, 120 + y, FAR_BASE + z);
    }

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.get(id(path));
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.get(id(path));
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
