package com.hbm.port.worldgen.ntm;

import com.hbm.port.block.door2.GenericDoorBlock;
import com.hbm.port.block.machines3.Machines3Registration;
import com.hbm.port.machine.storage.MachineFluidTankBlock;
import com.hbm.port.machine.turret.TurretBaseBlock;
import com.hbm.port.missile.LaunchPadRustedBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The 1.7.10 templates list every dummy cell of a multiblock machine; the port builds those from the core. The
 * converter keeps only the core (facing included) and marks the other cells structure_void, and this step then
 * builds the parts the way the block's own placement does.
 */
final class NtmMultiblocks {
    private static final List<String> IDS = List.of("silo_hatch", "cargo_door", "machine_fluidtank",
            "launch_pad_rusted", "vending_machine", "turret_howard_damaged");

    private NtmMultiblocks() { }

    static void build(LevelAccessor level, StructureTemplate template, BlockPos at, StructurePlaceSettings settings) {
        for (String id : IDS) {
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", id));
            if (block == null) continue;
            for (StructureTemplate.StructureBlockInfo info : template.filterBlocks(at, settings, block)) {
                BlockState state = info.state();
                Direction facing = facing(state);
                if (facing == null) continue;
                facing = settings.getRotation().rotate(facing);
                BlockPos core = info.pos();
                if (block instanceof MachineFluidTankBlock) {
                    level.setBlock(core, state.setValue(MachineFluidTankBlock.FACING, facing), 2);
                    MachineFluidTankBlock.createParts(level, core, facing);
                } else if (block instanceof LaunchPadRustedBlock) {
                    level.setBlock(core, state.setValue(LaunchPadRustedBlock.FACING, facing), 2);
                    LaunchPadRustedBlock.createParts(level, core);
                } else if (block instanceof TurretBaseBlock turret) {
                    level.setBlock(core, state.setValue(TurretBaseBlock.FACING, facing), 2);
                    turret.createParts(level, core, facing);
                } else if (block instanceof GenericDoorBlock door) {
                    door.buildAt(level, core, facing);
                } else {
                    Machines3Registration.buildAround(level, block, core, facing);
                }
            }
        }
    }

    private static Direction facing(BlockState state) {
        for (var property : state.getProperties()) {
            if (property instanceof DirectionProperty dir && dir.getValueClass() == Direction.class
                    && state.getValue(dir).getAxis() != Axis.Y) return state.getValue(dir);
        }
        return null;
    }
}
