package com.hbm.port.block.machines5;

import com.hbm.port.HbmPort;
import com.hbm.port.material.oreworld.OreWorldRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Ore-world slice interaction test kept in the machines5 package because {@code MachineEntity.scan}
 * and {@code bufferedHeat} are package-private: the Hephaestus geothermal generator counts
 * {@code ore_volcano} as 300 heat and triples its total inside the original 20-tick fissure
 * window.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class OreWorldHeatGameTests {
    @GameTest(template = "empty", batch = "oreworld1")
    public static void hephaestusCountsVolcanoHeat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos geoPos = helper.absolutePos(new BlockPos(2, 1, 2)).atY(210);
        level.setBlockAndUpdate(geoPos, Machines5Registration.GEO.get().defaultBlockState());
        if (!(level.getBlockEntity(geoPos) instanceof MachineEntity geo)) {
            helper.fail("Hephaestus block entity missing"); return;
        }
        level.setBlockAndUpdate(geoPos.below(), OreWorldRegistration.ORE_VOLCANO.get().defaultBlockState());
        geo.scan(100);
        if (geo.bufferedHeat != 900) {
            helper.fail("Hephaestus did not triple the 300 volcano heat to 900, got " + geo.bufferedHeat); return;
        }
        geo.scan(121);
        if (geo.bufferedHeat != 300) {
            helper.fail("Hephaestus volcano heat after the 20-tick window is " + geo.bufferedHeat + " not 300"); return;
        }
        level.removeBlock(geoPos, false);
        level.setBlockAndUpdate(geoPos.below(), Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    private OreWorldHeatGameTests() { }
}
