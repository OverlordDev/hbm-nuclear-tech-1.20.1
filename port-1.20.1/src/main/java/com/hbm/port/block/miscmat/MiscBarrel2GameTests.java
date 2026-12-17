package com.hbm.port.block.miscmat;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.material.Components;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** The explosive (red), kerosene (pink) and radioactive (yellow) barrels. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MiscBarrel2GameTests {
    private static Block block(String id) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    @GameTest(template = "gases_test", batch = "miscmat1")
    public static void redPinkAndYellowBarrels(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = h.absolutePos(new BlockPos(12, 5, 12));
        for (int x = -2; x <= 2; x++) for (int y = -1; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            level.setBlockAndUpdate(c.offset(x, y, z), y == -1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        for (String id : List.of("red_barrel", "pink_barrel", "yellow_barrel")) {
            Block barrel = block(id);
            if (!(barrel instanceof MiscBarrel) || ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id)) == null) {
                h.fail("Missing barrel " + id); return;
            }
            if (barrel.dropFromExplosion(null)) { h.fail(id + " must not drop from explosions"); return; }
        }
        ItemStack tank = new ItemStack(Components.TANK_STEEL.get());
        if (!FluidContainerRegistry.getFullContainer(tank, HbmFluids.DIESEL).is(block("red_barrel").asItem())
                || !FluidContainerRegistry.getFullContainer(tank, HbmFluids.KEROSENE).is(block("pink_barrel").asItem())) {
            h.fail("Red and pink barrels are the diesel and kerosene containers"); return;
        }
        BlockPos pos = c;
        BlockPos spot = pos.east();
        if (block("red_barrel").defaultBlockState().getFlammability(level, pos, Direction.UP) != 15
                || block("pink_barrel").defaultBlockState().getFireSpreadSpeed(level, pos, Direction.UP) != 2
                || block("yellow_barrel").defaultBlockState().getFlammability(level, pos, Direction.UP) != 0) {
            h.fail("Only the red and pink barrels burn"); return;
        }
        // Yellow barrel keeps irradiating: the update tick is scheduled when it is placed.
        level.setBlockAndUpdate(pos, block("yellow_barrel").defaultBlockState());
        if (!level.getBlockTicks().hasScheduledTick(pos, block("yellow_barrel"))) { h.fail("Yellow barrel schedules its radiation tick"); return; }
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        // A red barrel next to fire goes off: the block is replaced by a primed barrel.
        level.setBlockAndUpdate(pos, block("red_barrel").defaultBlockState());
        level.setBlockAndUpdate(spot, Blocks.FIRE.defaultBlockState());
        if (!level.getBlockState(pos).isAir()) { h.fail("A red barrel beside fire should ignite"); return; }
        List<PrimedBarrel> primed = level.getEntitiesOfClass(PrimedBarrel.class, new AABB(pos).inflate(2D));
        if (primed.size() != 1 || primed.get(0).getBomb() != block("red_barrel")) { h.fail("Ignited barrel primes itself: " + primed.size()); return; }
        primed.get(0).discard();
        level.setBlockAndUpdate(spot, Blocks.AIR.defaultBlockState());
        // The pink barrel's blast is the same 2.5 block explosion; the yellow one does not prime when exploded elsewhere.
        BarrelEffects.explode(MiscBarrel.Kind.PINK, level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, null, level.random);
        h.succeed();
    }
}
