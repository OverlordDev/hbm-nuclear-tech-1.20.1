package com.hbm.port.block.radio;

import com.hbm.port.HbmPort;
import com.hbm.port.block.bomb.ChargeBlock;
import com.hbm.port.block.bomb.ChargeBlockEntity;
import com.hbm.port.block.bomb.ExplosivesRegistration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Port of {@code com.hbm.world.gen.util.LogicBlockActions}. */
public final class LogicBlockActions {
    public static LinkedHashMap<String, Consumer<LogicBlock.TileEntityLogicBlock>> actions;

    public static Consumer<LogicBlock.TileEntityLogicBlock> FODDER_WAVE = (tile) -> {
        Level world = tile.getLevel();
        BlockPos pos = tile.getBlockPos();
        if (tile.phase == 1) {
            double vx = 5, vz = 0;
            int y = world.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
            for (int i = 0; i < 10; i++) {
                Zombie mob = EntityType.ZOMBIE.create(world);
                if (mob != null) {
                    mob.moveTo(pos.getX() + 0.5 + vx, y, pos.getZ() + 0.5 + vz, i * 36F, 0);
                    world.addFreshEntity(mob);
                }
                double cos = Math.cos(Math.toRadians(36D));
                double sin = Math.sin(Math.toRadians(36D));
                double nx = vx * cos + vz * sin;
                double nz = vz * cos - vx * sin;
                vx = nx;
                vz = nz;
            }
            world.setBlock(pos, HbmPort.BLOCK_STEEL.get().defaultBlockState(), 3);
        }
    };

    private static void collapseRoof(LogicBlock.TileEntityLogicBlock tile, int r) {
        Level world = tile.getLevel();
        BlockPos origin = tile.getBlockPos();
        if (tile.phase == 0) return;
        int r2 = r * r;
        int r22 = r2 / 2;
        for (int xx = -r; xx < r; xx++) {
            int x = origin.getX() + xx;
            int xx2 = xx * xx;
            for (int yy = -r; yy < r; yy++) {
                int y = origin.getY() + yy;
                int yy2 = xx2 + yy * yy;
                for (int zz = -r; zz < r; zz++) {
                    int z = origin.getZ() + zz;
                    if (yy2 + zz * zz < r22) {
                        BlockPos pos = new BlockPos(x, y, z);
                        BlockState state = world.getBlockState(pos);
                        if (state.isAir()) continue;
                        if (state.getExplosionResistance(world, pos, null) <= 70) {
                            FallingBlockEntity.fall(world, pos, state);
                        }
                    }
                }
            }
        }
        world.setBlock(origin, Blocks.AIR.defaultBlockState(), 3);
    }

    public static Consumer<LogicBlock.TileEntityLogicBlock> COLLAPSE_ROOF_RAD_5 = (tile) -> collapseRoof(tile, 4);
    public static Consumer<LogicBlock.TileEntityLogicBlock> COLLAPSE_ROOF_RAD_10 = (tile) -> collapseRoof(tile, 8);

    public static Consumer<LogicBlock.TileEntityLogicBlock> BOMB_CRANE = (tile) -> {
        Level world = tile.getLevel();
        BlockPos pos = tile.getBlockPos();
        if (tile.phase == 0) {
            BlockPos above = pos.above();
            world.setBlock(above, ExplosivesRegistration.CHARGE_C4.get().defaultBlockState()
                    .setValue(ChargeBlock.FACING, Direction.UP), 3);
            if (world.getBlockEntity(above) instanceof ChargeBlockEntity bomb) bomb.timer = 1200;
        }
        if (tile.phase >= 1) {
            if (world.getBlockEntity(pos.above()) instanceof ChargeBlockEntity bomb) bomb.started = true;
            world.setBlock(pos, HbmPort.BLOCK_STEEL.get().defaultBlockState(), 3);
        }
    };

    public static List<String> getActionNames() {
        return new ArrayList<>(actions.keySet());
    }

    private LogicBlockActions() { }

    static {
        initialize();
    }

    public static void initialize() {
        actions = new LinkedHashMap<>();
        actions.put("FODDER_WAVE", FODDER_WAVE);
        actions.put("COLLAPSE_ROOF_RAD_5", COLLAPSE_ROOF_RAD_5);
        actions.put("COLLAPSE_ROOF_RAD_10", COLLAPSE_ROOF_RAD_10);
        actions.put("BOMB_CRANE", BOMB_CRANE);
    }
}
