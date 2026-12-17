package com.hbm.port.item.tools5;

import com.hbm.port.HbmPort;
import com.hbm.port.block.bomb.ExplosivesRegistration;
import com.hbm.port.machine.rbmk.RbmkConsoleEntity;
import com.hbm.port.machine.rbmk.RbmkDisplayEntity;
import com.hbm.port.machine.rbmk.RbmkPanelRegistration;
import com.hbm.port.machine.rbmk.RbmkRegistration;
import com.hbm.port.machine.solar.SolarBoilerBlock;
import com.hbm.port.machine.solar.SolarMirrorEntity;
import com.hbm.port.machine.solar.SolarRegistration;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Game tests for the rangefinder, the laser detonator and the two linking tools. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Tools5GameTests {
    private static final int FAR = 6000;

    private static BlockHitResult click(BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    }

    private static void lookDown(Player player, double x, double y, double z) {
        player.setPos(x, y, z);
        player.setYRot(0F);
        player.setXRot(90F);
    }

    @GameTest(template = "empty")
    public static void itemsAreRegistered(GameTestHelper helper) {
        for (String id : List.of("rangefinder", "detonator_laser", "mirror_tool", "rbmk_tool")) {
            if (Tools5.item(id) == null) { helper.fail("Missing " + id); return; }
            if (new ItemStack(Tools5.item(id)).getMaxStackSize() != 1) { helper.fail(id + " must not stack"); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rangefinderMeasuresTheFirstBlock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos stone = new BlockPos(FAR, 120, FAR);
        level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(stone.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(stone.above(2), Blocks.TALL_GRASS.defaultBlockState());
        lookDown(player, stone.getX() + 0.5D, 124D, stone.getZ() + 0.5D);
        BlockHitResult hit = Tools5.rayTrace(player, Tools5.RANGEFINDER_REACH, ClipContext.Block.COLLIDER);
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK || !hit.getBlockPos().equals(stone)) {
            helper.fail("The ray must pass through the grass and hit the stone: " + hit); return;
        }
        double distance = player.getEyePosition().distanceTo(hit.getLocation());
        double expected = 124D + player.getEyeHeight() - 121D;
        if (Math.abs(distance - expected) > 0.01D) {
            helper.fail("Distance " + distance + " instead of " + expected); return;
        }
        if (!Tools5.formatDistance(4.62D).equals("4.6m") || !Tools5.formatDistance(10D).equals("10.0m")
                || !Tools5.formatDistance(299.99D).equals("299.9m")) {
            helper.fail("Distances are cut to one decimal"); return;
        }
        // The item itself must not throw on either side.
        ItemStack finder = new ItemStack(Tools5.item("rangefinder"));
        finder.use(level, player, InteractionHand.MAIN_HAND);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void laserDetonatorFiresTheBombItLooksAt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos charge = new BlockPos(FAR + 64, 120, FAR);
        level.setBlockAndUpdate(charge.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(charge, ExplosivesRegistration.CHARGE_DYNAMITE.get().defaultBlockState());
        ItemStack laser = new ItemStack(Tools5.item("detonator_laser"));
        player.setItemInHand(InteractionHand.MAIN_HAND, laser);

        // Aimed at plain stone: a boop and nothing happens.
        BlockPos plain = new BlockPos(FAR + 64, 120, FAR + 8);
        level.setBlockAndUpdate(plain, Blocks.STONE.defaultBlockState());
        lookDown(player, plain.getX() + 0.5D, 123D, plain.getZ() + 0.5D);
        HbmSounds.startRecording();
        laser.use(level, player, InteractionHand.MAIN_HAND);
        List<HbmSounds.Played> first = HbmSounds.recorded();
        HbmSounds.stopRecording();
        if (first.size() != 1 || !first.get(0).key().equals("item.techBoop")) { helper.fail("Stone must give a boop: " + first); return; }
        if (!level.getBlockState(charge).is(ExplosivesRegistration.CHARGE_DYNAMITE.get())) { helper.fail("The charge went off by itself"); return; }

        // Aimed at the charge: a bleep and the charge explodes.
        lookDown(player, charge.getX() + 0.5D, 123D, charge.getZ() + 0.5D);
        HbmSounds.startRecording();
        laser.use(level, player, InteractionHand.MAIN_HAND);
        List<HbmSounds.Played> second = HbmSounds.recorded();
        HbmSounds.stopRecording();
        if (second.size() != 1 || !second.get(0).key().equals("item.techBleep")) { helper.fail("A bomb must give a bleep: " + second); return; }
        if (!level.getBlockState(charge).isAir()) { helper.fail("The charge did not detonate"); return; }
        helper.succeed();
    }

    @GameTest(template = "solar_layout")
    public static void mirrorToolAimsMirrorsAtTheBoiler(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos core = helper.absolutePos(new BlockPos(4, 4, 4));
        BlockPos anchor = core.relative(Direction.SOUTH);
        BlockState state = SolarRegistration.MACHINE_SOLAR_BOILER.get().defaultBlockState().setValue(SolarBoilerBlock.FACING, Direction.SOUTH);
        level.setBlockAndUpdate(anchor, state);
        BlockState placed = level.getBlockState(anchor);
        ((SolarBoilerBlock) placed.getBlock()).setPlacedBy(level, anchor, placed, helper.makeMockPlayer(), ItemStack.EMPTY);
        if (!level.getBlockState(core).is(SolarRegistration.MACHINE_SOLAR_BOILER.get())) { helper.fail("Boiler core missing"); return; }

        ItemStack tool = new ItemStack(Tools5.item("mirror_tool"));
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        BlockPos near = helper.absolutePos(new BlockPos(4, 1, 6));
        BlockPos steep = helper.absolutePos(new BlockPos(13, 1, 13));
        level.setBlockAndUpdate(near, SolarRegistration.SOLAR_MIRROR.get().defaultBlockState());
        level.setBlockAndUpdate(steep, SolarRegistration.SOLAR_MIRROR.get().defaultBlockState());

        // A mirror clicked before a boiler is memorized does nothing.
        tool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, click(near)));
        SolarMirrorEntity mirror = (SolarMirrorEntity) level.getBlockEntity(near);
        if (mirror.tX != 0 || mirror.tY != 0 || mirror.tZ != 0) { helper.fail("An unlinked tool must not aim"); return; }

        // Clicking a part of the boiler stores the position one above the core.
        BlockPos part = core.above();
        tool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, click(part)));
        if (!tool.hasTag() || tool.getTag().getInt("posX") != core.getX() || tool.getTag().getInt("posY") != core.getY() + 1
                || tool.getTag().getInt("posZ") != core.getZ()) {
            helper.fail("The tool must store the core with y + 1: " + tool.getTag()); return;
        }

        tool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, click(near)));
        if (mirror.tX != core.getX() || mirror.tY != core.getY() + 1 || mirror.tZ != core.getZ()) {
            helper.fail("The mirror was not aimed at the boiler: " + mirror.tX + "," + mirror.tY + "," + mirror.tZ); return;
        }

        tool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, click(steep)));
        SolarMirrorEntity shallow = (SolarMirrorEntity) level.getBlockEntity(steep);
        if (shallow.tX != 0 || shallow.tY != 0 || shallow.tZ != 0) { helper.fail("A mirror below 45 degrees must refuse"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rbmkToolLinksConsolesToAColumn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = new BlockPos(FAR + 128, 120, FAR + 128);
        BlockPos column = base.east(4);
        BlockPos consolePos = base;
        BlockPos displayPos = base.west(2);
        level.setBlockAndUpdate(column, RbmkRegistration.RBMK_BLANK.get().defaultBlockState());
        level.setBlockAndUpdate(consolePos, RbmkPanelRegistration.RBMK_CONSOLE.get().defaultBlockState());
        level.setBlockAndUpdate(displayPos, RbmkPanelRegistration.RBMK_DISPLAY.get().defaultBlockState());
        BlockEntity console = level.getBlockEntity(consolePos);
        BlockEntity display = level.getBlockEntity(displayPos);
        if (!(console instanceof RbmkConsoleEntity consoleEntity) || !(display instanceof RbmkDisplayEntity displayEntity)) {
            helper.fail("Panels missing"); return;
        }
        ItemStack tool = new ItemStack(Tools5.item("rbmk_tool"));
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);

        tool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, click(consolePos)));
        if (consoleEntity.getTargetX() != consolePos.getX()) { helper.fail("An unlinked tool must not retarget"); return; }

        tool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, click(column)));
        if (!tool.hasTag() || tool.getTag().getInt("posX") != column.getX() || tool.getTag().getInt("posY") != column.getY()) {
            helper.fail("The column was not memorized: " + tool.getTag()); return;
        }
        tool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, click(consolePos)));
        tool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, click(displayPos)));
        if (consoleEntity.getTargetX() != column.getX() || consoleEntity.getTargetY() != column.getY()
                || consoleEntity.getTargetZ() != column.getZ()) {
            helper.fail("The console was not linked"); return;
        }
        if (displayEntity.getTargetX() != column.getX() || displayEntity.getTargetY() != column.getY()
                || displayEntity.getTargetZ() != column.getZ()) {
            helper.fail("The display was not linked"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesExist(GameTestHelper helper) {
        for (String name : List.of("rangefinder", "detonator_laser", "mirror_tool", "rbmk_tool")) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, name)).isEmpty()) {
                helper.fail("Missing recipe " + name); return;
            }
        }
        helper.succeed();
    }
}
