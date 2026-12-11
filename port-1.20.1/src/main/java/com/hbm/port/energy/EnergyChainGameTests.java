package com.hbm.port.energy;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.electricfurnace.ElectricFurnaceBlock;
import com.hbm.port.machine.electricfurnace.ElectricFurnaceEntity;
import com.hbm.port.machine.electricfurnace.ElectricFurnaceRegistration;
import com.hbm.port.machine.woodburner.WoodBurnerBlock;
import com.hbm.port.machine.woodburner.WoodBurnerEntity;
import com.hbm.port.machine.woodburner.WoodBurnerRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class EnergyChainGameTests {
    @GameTest(template = "blast_layout", timeoutTicks = 500)
    public static void generatorCableFurnaceChain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos core = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(core, WoodBurnerRegistration.WOOD_BURNER.get().defaultBlockState()
                .setValue(WoodBurnerBlock.FACING, Direction.NORTH));
        WoodBurnerBlock.createParts(level, core, Direction.NORTH);

        BlockPos cablePos = core.south(2);
        level.setBlockAndUpdate(cablePos, EnergyRegistration.RED_CABLE.get().defaultBlockState());
        BlockPos furnacePos = core.south(3);
        level.setBlockAndUpdate(furnacePos, ElectricFurnaceRegistration.ELECTRIC_FURNACE.get().defaultBlockState()
                .setValue(ElectricFurnaceBlock.FACING, Direction.NORTH));

        if (!(level.getBlockEntity(core) instanceof WoodBurnerEntity burner)
                || !(level.getBlockEntity(cablePos) instanceof CableEntity cable)
                || !(level.getBlockEntity(furnacePos) instanceof ElectricFurnaceEntity furnace)) {
            helper.fail("Energy chain block entities are missing");
            return;
        }
        burner.setItem(0, new ItemStack(Items.COAL));
        burner.isOn = true;
        furnace.setItem(1, new ItemStack(Items.IRON_ORE));

        for (int tick = 0; tick < 400 && furnace.getItem(2).isEmpty(); tick++) {
            UniNodespace.tick(level);
            cable.tick(level);
            burner.tick();
            furnace.tick(level, furnacePos, level.getBlockState(furnacePos));
        }

        if (!furnace.getItem(2).is(Items.IRON_INGOT) || furnace.getItem(2).getCount() != 1) {
            helper.fail("Generator -> cable -> electric furnace chain did not smelt iron");
            return;
        }
        if (burner.getPower() <= 0) {
            helper.fail("Wood burner did not retain surplus power after the chain ran");
            return;
        }
        if (furnace.getPower() < 0 || furnace.getPower() > furnace.getMaxPower()) {
            helper.fail("Electric furnace power escaped its buffer");
            return;
        }
        helper.succeed();
    }
}
