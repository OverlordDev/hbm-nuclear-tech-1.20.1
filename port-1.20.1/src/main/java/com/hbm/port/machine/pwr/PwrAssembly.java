package com.hbm.port.machine.pwr;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Port of the flood fill in {@code MachinePWRController.assemble}.
 *
 * <p>The controller is the seed of the part map. The fill starts in the cell behind the
 * controller's front face and walks the six block directions in the original order. Casing
 * blocks ({@code pwr_casing}, {@code pwr_reflector}, {@code pwr_port}) are recorded and stop the
 * walk; the six core blocks (fuel, control, channel, heat exchanger, heatsink, neutron source)
 * are recorded and continue it. Anything else, including air, is an error. The original 4096
 * part limit, the non-reactor error and the fuel/neutron-source checks are unchanged.</p>
 */
public final class PwrAssembly {
    /** {@code MachinePWRController.maxSize}. */
    public static final int MAX_SIZE = 4096;

    public static final String ERROR_NON_REACTOR = "Non-reactor block";
    public static final String ERROR_MAX_SIZE = "Max size exceeded";
    public static final String ERROR_NO_FUEL = "Fuel rods required";
    public static final String ERROR_NO_SOURCE = "Neutron sources required";

    private PwrAssembly() { }

    /** Result of one assembly scan. {@code rods} is the subset of {@code parts} containing fuel. */
    public record Result(boolean errored, List<String> errors, Map<BlockPos, Block> parts,
                         Map<BlockPos, Block> rods) {
        public int sourceCount() {
            int count = 0;
            for (Block block : this.parts.values()) if (block == PwrRegistration.PWR_NEUTRON_SOURCE.get()) count++;
            return count;
        }
    }

    /**
     * Scans the reactor around {@code controller}. The controller block must already be placed;
     * {@code facing} is its front face, so the interior is on the opposite side.
     */
    public static Result scan(Level level, BlockPos controller, Direction facing) {
        Map<BlockPos, Block> parts = new LinkedHashMap<>();
        Map<BlockPos, Block> rods = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();

        parts.put(controller.immutable(), level.getBlockState(controller).getBlock());

        Deque<BlockPos> stack = new ArrayDeque<>();
        stack.push(controller.relative(facing.getOpposite()));
        while (!stack.isEmpty()) {
            BlockPos pos = stack.pop();
            if (parts.containsKey(pos)) continue;
            if (parts.size() >= MAX_SIZE) {
                errors.add(ERROR_MAX_SIZE);
                break;
            }

            Block block = level.getBlockState(pos).getBlock();
            if (isValidCasing(block)) {
                parts.put(pos, block);
                continue;
            }

            if (isValidCore(block)) {
                parts.put(pos, block);
                if (block == PwrRegistration.PWR_FUEL.get()) rods.put(pos, block);
                // Reverse push order so the pop order is the original x+, x-, y+, y-, z+, z-.
                stack.push(pos.relative(Direction.SOUTH));
                stack.push(pos.relative(Direction.NORTH));
                stack.push(pos.relative(Direction.DOWN));
                stack.push(pos.relative(Direction.UP));
                stack.push(pos.relative(Direction.WEST));
                stack.push(pos.relative(Direction.EAST));
                continue;
            }

            errors.add(ERROR_NON_REACTOR);
        }

        if (rods.isEmpty()) errors.add(ERROR_NO_FUEL);
        if (!parts.containsValue(PwrRegistration.PWR_NEUTRON_SOURCE.get())) errors.add(ERROR_NO_SOURCE);
        return new Result(!errors.isEmpty(), List.copyOf(errors), parts, rods);
    }

    /** {@code MachinePWRController.isValidCasing}. */
    public static boolean isValidCasing(Block block) {
        return block == PwrRegistration.PWR_CASING.get()
                || block == PwrRegistration.PWR_REFLECTOR.get()
                || block == PwrRegistration.PWR_PORT.get();
    }

    /** {@code MachinePWRController.isValidCore}; the reflector is casing, not core. */
    public static boolean isValidCore(Block block) {
        return block == PwrRegistration.PWR_FUEL.get()
                || block == PwrRegistration.PWR_CONTROL.get()
                || block == PwrRegistration.PWR_CHANNEL.get()
                || block == PwrRegistration.PWR_HEATEX.get()
                || block == PwrRegistration.PWR_HEATSINK.get()
                || block == PwrRegistration.PWR_NEUTRON_SOURCE.get();
    }
}
