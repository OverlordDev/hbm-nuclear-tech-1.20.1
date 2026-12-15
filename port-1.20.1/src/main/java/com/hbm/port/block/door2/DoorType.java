package com.hbm.port.block.door2;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** DoorDecl coordinates relative to a north-facing core. Part zero is always the core. */
public enum DoorType {
    CARGO_DOOR(5, 50, 60, 1, 1, 3, 0, "cargo_door", "garage_move", "garage_stop", ""),
    FIRE_DOOR(10, 1000, 160, 1, 2, 3, 0, "fire_door", "wghStart", "wghStop", "", "black", "orange", "yellow", "trefoil"),
    LARGE_VEHICLE_DOOR(10, 1000, 60, 3, 3, 6, 0, "vehicle_door", "garage_move", "garage_stop", "", "black", "blue", "red"),
    QE_CONTAINMENT(10, 1000, 160, 1, 1, 3, 0, "containment_door", "wgh_start", "wgh_stop", "", "trefoil", "trefoil_yellow"),
    QE_SLIDING(10, 1000, 10, 0, 1, 2, 0, "sliding_door", "qe_sliding_opening", "qe_sliding_opened", "", "black", "grid", "plate", "white"),
    ROUND_AIRLOCK_DOOR(10, 1000, 60, 1, 2, 4, 0, "airlock_door", "garage_move", "garage_stop", "", "clean", "green"),
    SECURE_ACCESS_DOOR(20, 2000, 120, 2, 2, 5, 0, "secure_door", "garage_move", "garage_stop", "", "grey", "black", "yellow"),
    SILO_HATCH(10, 100, 60, 2, 2, 1, 2, "silo_hatch", "wgh_big_start", "wgh_big_stop"),
    SILO_HATCH_LARGE(10, 100, 60, 3, 3, 1, 3, "silo_hatch_large", "wgh_big_start", "wgh_big_stop"),
    SLIDING_BLAST_DOOR(10, 750, 24, 3, 3, 4, 0, "blast_door", "sliding_door_opening", "sliding_door_opened", "", "industrial"),
    SLIDING_SEAL_DOOR(10, 1000, 20, 0, 0, 2, 0, "seal_door", null, "sliding_seal_stop", "", "clean", "trefoil"),
    TRANSITION_SEAL(10, 1000, 480, 12, 13, 24, 0, "seal", null, null),
    VAULT_DOOR(10, 1000, 120, 2, 2, 5, 0, "vault_door", null, null, "101", "87", "106", "81", "111", "2", "99"),
    WATER_DOOR(5, 50, 60, 1, 1, 3, 0, "water_door", "wgh_big_start", "wgh_big_stop", "", "clean");

    final int hardness, resistance, ticks, offset;
    final String model, loop, stop;
    final String[] skins;
    final List<BlockPos> cells;

    DoorType(int hardness, int resistance, int ticks, int left, int right, int height, int offset,
            String model, String loop, String stop, String... skins) {
        this.hardness = hardness;
        this.resistance = resistance;
        this.ticks = ticks;
        this.offset = offset;
        this.model = (offset == 0 && !model.equals("seal") ? "pheodoors/" : "doors/") + model;
        this.loop = loop;
        this.stop = stop;
        this.skins = skins;
        List<BlockPos> parts = new ArrayList<>();
        parts.add(BlockPos.ZERO);
        for (int x = -left; x <= right; x++) {
            for (int y = 0; y < height; y++) {
                for (int z = -offset; z <= offset; z++) {
                    if (x != 0 || y != 0 || z != 0) parts.add(new BlockPos(x, y, z));
                }
            }
        }
        if (model.equals("vault_door")) for (int x = -2; x <= 2; x++) parts.add(new BlockPos(x, 0, 1));
        cells = List.copyOf(parts);
    }

    String id() {
        return this == QE_SLIDING ? "qe_sliding_door" : name().toLowerCase(Locale.ROOT);
    }

    BlockPos delta(int index, Direction facing) {
        BlockPos p = cells.get(index);
        return BlockPos.ZERO.relative(facing.getClockWise(), p.getX()).above(p.getY()).relative(facing, -p.getZ());
    }

    // TileEntityDoorGeneric compares j / abs(signedLength - 1), including negative ranges.
    // A negative threshold marks a fixed cell. The hatches' remap(20,20) is NaN at tick 20.
    float threshold(BlockPos p) {
        int x = p.getX(), y = p.getY(), z = p.getZ();
        return switch (this) {
            case SLIDING_BLAST_DOOR -> Math.abs(x) <= 2 ? y / 3F : -1;
            case SLIDING_SEAL_DOOR -> Float.NaN; // single-column range, j / (1 - 1)
            case TRANSITION_SEAL -> x >= -9 && x <= 10 && y >= 2 && y <= 21 ? (y - 2) / 19F : -1;
            case VAULT_DOOR -> Math.abs(x) <= 1 && y >= 1 && y <= 3 ? (x + 1) / 2F : -1;
            case WATER_DOOR -> (1 - x) / 4F;
            case CARGO_DOOR -> y == 2 ? -1 : (y + 1) / 2F;
            case FIRE_DOOR, QE_CONTAINMENT -> y / 2F;
            case SECURE_ACCESS_DOOR -> (y - 1) / 3F;
            case QE_SLIDING -> x;
            case ROUND_AIRLOCK_DOOR -> x < 0 ? -x / 3F : x / 2F;
            case LARGE_VEHICLE_DOOR -> x < 0 ? -x / 5F : x / 3F;
            case SILO_HATCH, SILO_HATCH_LARGE -> {
                int radius = offset - 1;
                int length = radius == 2 && Math.abs(x) < 2 ? 5 : 3;
                yield Math.abs(x) > radius || Math.abs(z) > length / 2 ? -1 : (length / 2 - z) / (length + 1F);
            }
        };
    }

    VoxelShape shape(int index, Direction facing, boolean open, boolean collision) {
        BlockPos cell = cells.get(index);
        AABB b = bounds(-cell.getX(), cell.getY(), open, collision);
        if (b == null || b.maxY == b.minY) return Shapes.empty();
        return Shapes.create(switch (facing) {
            case NORTH -> new AABB(1-b.maxX, b.minY, 1-b.maxZ, 1-b.minX, b.maxY, 1-b.minZ);
            case WEST -> new AABB(1-b.maxZ, b.minY, b.minX, 1-b.minZ, b.maxY, b.maxX);
            case EAST -> new AABB(b.minZ, b.minY, 1-b.maxX, b.maxZ, b.maxY, 1-b.minX);
            default -> b;
        });
    }

    private AABB bounds(int z, int y, boolean open, boolean collision) {
        if (this == SLIDING_SEAL_DOOR) return open && collision ? null : new AABB(0, 0, .75, 1, 1, 1);
        if (this == WATER_DOOR) {
            if (!open || y == 2) return new AABB(0, open ? .85 : 0, .75, 1, 1, 1);
            return y == 0 && !collision ? new AABB(0, 0, .75, 1, .15, 1) : null;
        }
        if (this == SLIDING_BLAST_DOOR && open) {
            if (y == 3) return new AABB(0, .5, 0, 1, 1, 1);
            return y == 0 && !collision ? new AABB(0, 0, 0, 1, .08, 1) : null;
        }
        if (this == TRANSITION_SEAL || this == VAULT_DOOR) {
            return open && (this != VAULT_DOOR || y > 0) ? null : new AABB(0, 0, 0, 1, 1, 1);
        }
        if (this == QE_SLIDING) {
            if (open && collision) return new AABB(z == 0 ? .875 : 0, 0, .8125, z == 0 ? 1 : .125, 1, 1);
            return new AABB(0, 0, .8125, 1, 1, 1);
        }
        if (this == CARGO_DOOR || this == QE_CONTAINMENT) {
            double front = this == CARGO_DOOR ? .375 : .5, back = this == CARGO_DOOR ? .625 : 1;
            if (!open || y > 1) return new AABB(0, open ? .25 : 0, front, 1, 1, back);
            return y == 0 && !collision ? new AABB(0, 0, front, 1, .125, back) : null;
        }
        if (this == SECURE_ACCESS_DOOR && y > 0) {
            if (!open) return new AABB(0, 0, .375, 1, 1, .625);
            if (y == 4) return new AABB(0, .5, .15, 1, 1, .85);
            return y == 1 && !collision ? new AABB(0, 0, 0, 1, .0625, 1) : null;
        }
        if (!open || this == SECURE_ACCESS_DOOR) return new AABB(0, 0, 0, 1, 1, 1);
        if (offset > 0) return null;
        double edge = this == FIRE_DOOR ? .5 : .4;
        if (z == (this == LARGE_VEHICLE_DOOR ? 3 : 1)) return new AABB(edge, 0, 0, 1, 1, 1);
        if (z == (this == LARGE_VEHICLE_DOOR ? -3 : -2)) return new AABB(0, 0, 0, 1-edge, 1, 1);
        if (this == FIRE_DOOR && y > 1) return new AABB(0, .75, 0, 1, 1, 1);
        if (this == ROUND_AIRLOCK_DOOR && y == 3) return new AABB(0, .5, 0, 1, 1, 1);
        return y == 0 && !collision ? new AABB(0, 0, 0, 1, this == FIRE_DOOR ? .1 : .0625, 1) : null;
    }
}
