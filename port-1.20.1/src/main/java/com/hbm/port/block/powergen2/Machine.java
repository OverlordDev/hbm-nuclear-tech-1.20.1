package com.hbm.port.block.powergen2;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

enum Machine {
    STEAM("machine_steam_engine", 1, 5, 1, 1),
    STIRLING("machine_stirling", 1, 1, 1, 1),
    STEEL("machine_stirling_steel", 1, 1, 1, 1),
    CREATIVE("machine_stirling_creative", 1, 1, 1, 1),
    GAS("machine_turbinegas", 2, 1, 4, 5),
    HEATER("heater_heatex", 0, 1, 1, 1);

    final String id;
    final int up, back, west, east;

    Machine(String id, int up, int back, int west, int east) {
        this.id = id;
        this.up = up;
        this.back = back;
        this.west = west;
        this.east = east;
    }

    MachineBlock block() { return Powergen2Registration.CORES.get(this).get(); }

    // ForgeDirection.SOUTH.getRotation(UP) was WEST. Positive port X goes clockwise.
    List<BlockPos> cells(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>();
        for (int y = 0; y <= up; y++) {
            for (int z = -back; z <= 1; z++) {
                for (int x = -east; x <= west; x++) {
                    result.add(core.relative(facing, z).relative(facing.getClockWise(), x).above(y));
                }
            }
        }
        return result;
    }

    int port(BlockPos core, Direction facing, BlockPos pos) {
        BlockPos d = pos.subtract(core);
        int x = d.getZ() * facing.getStepX() - d.getX() * facing.getStepZ();
        int z = Math.abs(d.getX() * facing.getStepX() + d.getZ() * facing.getStepZ());
        int y = d.getY();
        return switch (this) {
            case STEAM -> x == 1 && y == 1 && z <= 1 ? 3 : 0;
            case HEATER -> Math.abs(x) == 1 && z == 1 && y == 0 ? 1 : 0;
            case GAS -> y == 1 && z == 0 ? (x == 4 ? 2 : x == -5 ? 1 : 0)
                    : y == 0 && z == 1 && (x == 1 || x == -4) ? 1 : 0;
            default -> y == 0 && Math.abs(x) + z == 1 ? 2 : 0;
        };
    }
}
