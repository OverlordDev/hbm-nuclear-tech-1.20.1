package com.hbm.port.block.misc5;

import com.hbm.port.HbmPort;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.radiation.source.HazardRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** The fan, the spikes and the fallout block. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Misc5GameTests {
    private static final BlockPos C = new BlockPos(12, 5, 12);

    private static Block block(String id) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    private static BlockPos arena(ServerLevel level, GameTestHelper h) {
        BlockPos c = h.absolutePos(C);
        for (int x = -4; x <= 14; x++) for (int y = -1; y <= 3; y++) for (int z = -3; z <= 3; z++) {
            level.setBlockAndUpdate(c.offset(x, y, z), y == -1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        return c;
    }

    private static Pig pig(ServerLevel level, double x, double y, double z) {
        Pig pig = new Pig(EntityType.PIG, level);
        pig.setPos(x, y, z);
        pig.setNoAi(true);
        level.addFreshEntity(pig);
        return pig;
    }

    @GameTest(template = "gases_test", batch = "misc5")
    public static void fanPushesAlongItsFacingWhenPowered(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = arena(level, h);
        BlockState fan = block("fan").defaultBlockState().setValue(FanBlock.FACING, Direction.EAST);
        level.setBlockAndUpdate(c, fan);
        FanEntity entity = (FanEntity) level.getBlockEntity(c);
        if (entity == null) { h.fail("The fan has a block entity"); return; }
        Pig pig = pig(level, c.getX() + 3.5D, c.getY() + 0.1D, c.getZ() + 0.5D);
        pig.setDeltaMovement(Vec3.ZERO);
        entity.tick(level, c, fan);
        if (pig.getDeltaMovement().x != 0D || entity.spin != 0F) { h.fail("An unpowered fan does nothing"); return; }
        level.setBlockAndUpdate(c.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        entity.tick(level, c, fan);
        // coefficient 0.1 * 1.5 * (1 - dist / range / 2) with the pig three blocks away.
        double expected = 0.1D * 1.5D * (1D - 3D / 10D / 2D);
        if (Math.abs(pig.getDeltaMovement().x - expected) > 2e-3 || pig.getDeltaMovement().z != 0D || entity.spin != 30F) {
            h.fail("Push " + pig.getDeltaMovement() + " expected x=" + expected + ", spin " + entity.spin); return;
        }
        entity.falloff = false;
        pig.setDeltaMovement(Vec3.ZERO);
        entity.tick(level, c, fan);
        if (Math.abs(pig.getDeltaMovement().x - 0.1D) > 1e-6) { h.fail("Without falloff the push is a flat 0.1: " + pig.getDeltaMovement()); return; }
        entity.suck = true;
        pig.setDeltaMovement(Vec3.ZERO);
        entity.tick(level, c, fan);
        if (Math.abs(pig.getDeltaMovement().x + 0.1D) > 1e-6) { h.fail("Suck mode pulls: " + pig.getDeltaMovement()); return; }
        // A solid block ends the beam.
        entity.suck = false;
        level.setBlockAndUpdate(c.east(2), Blocks.STONE.defaultBlockState());
        pig.setDeltaMovement(Vec3.ZERO);
        entity.tick(level, c, fan);
        if (pig.getDeltaMovement().x != 0D) { h.fail("A wall stops the fan"); return; }
        pig.discard();
        h.succeed();
    }

    @GameTest(template = "gases_test", batch = "misc5")
    public static void fanToolsAndPersistence(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = arena(level, h);
        BlockState fan = block("fan").defaultBlockState().setValue(FanBlock.FACING, Direction.NORTH);
        level.setBlockAndUpdate(c, fan);
        FanBlock block = (FanBlock) fan.getBlock();
        Player player = h.makeMockPlayer();
        if (!block.onToolUse(level, player, c, Direction.UP, 0, 0, 0, SpecialToolType.SCREWDRIVER)
                || level.getBlockState(c).getValue(FanBlock.FACING) != Direction.SOUTH) { h.fail("The screwdriver flips the fan"); return; }
        FanEntity entity = (FanEntity) level.getBlockEntity(c);
        if (!entity.falloff || entity.suck) { h.fail("A new fan falls off and blows"); return; }
        block.onToolUse(level, player, c, Direction.UP, 0, 0, 0, SpecialToolType.HAND_DRILL);
        block.onToolUse(level, player, c, Direction.UP, 0, 0, 0, SpecialToolType.DEFUSER);
        if (entity.falloff || !entity.suck) { h.fail("The hand drill toggles falloff and the defuser toggles suction"); return; }
        if (block.onToolUse(level, player, c, Direction.UP, 0, 0, 0, SpecialToolType.WRENCH)) {
            h.fail("Other tools do nothing"); return;
        }
        CompoundTag tag = entity.saveWithoutMetadata();
        entity.falloff = true;
        entity.suck = false;
        entity.load(tag);
        if (entity.falloff || !entity.suck) { h.fail("The fan settings persist"); return; }
        h.succeed();
    }

    @GameTest(template = "gases_test", batch = "misc5")
    public static void spikesImpaleFallingEntitiesOnly(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = arena(level, h);
        BlockState spikes = block("spikes").defaultBlockState();
        level.setBlockAndUpdate(c, spikes);
        if (!spikes.getCollisionShape(level, c).isEmpty()) { h.fail("Spikes have no collision box"); return; }
        Pig slow = pig(level, c.getX() + 0.5D, c.getY(), c.getZ() + 0.5D);
        slow.setDeltaMovement(0D, -0.05D, 0D);
        spikes.getBlock().entityInside(spikes, level, c, slow);
        if (slow.getHealth() < slow.getMaxHealth()) { h.fail("Walking through spikes is harmless"); return; }
        slow.setDeltaMovement(0D, -0.5D, 0D);
        spikes.getBlock().entityInside(spikes, level, c, slow);
        if (!slow.isDeadOrDying()) { h.fail("A fast fall onto spikes kills a pig"); return; }
        slow.discard();
        h.succeed();
    }

    @GameTest(template = "gases_test", batch = "misc5")
    public static void falloutBlockIsRadioactiveAndPacksNine(GameTestHelper h) {
        Block fallout = block("block_fallout");
        if (!(fallout instanceof FallingBlock)) { h.fail("block_fallout falls like sand"); return; }
        float yellowcake = HazardRegistry.getBlockRadiation(block("block_yellowcake"));
        if (yellowcake <= 0F || HazardRegistry.getBlockRadiation(fallout) != yellowcake) {
            h.fail("block_fallout irradiates like yellowcake: " + HazardRegistry.getBlockRadiation(fallout)); return;
        }
        var recipes = h.getLevel().getRecipeManager();
        for (String id : new String[]{"matblocks2/fallout_pack", "matblocks2/fallout_unpack", "fan", "spikes"}) {
            if (recipes.byKey(new ResourceLocation(HbmPort.MOD_ID, id)).isEmpty()) { h.fail("Missing recipe " + id); return; }
        }
        h.succeed();
    }
}
