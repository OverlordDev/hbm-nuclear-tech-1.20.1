package com.hbm.port.block.fluidvalves;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidPipe;
import com.hbm.port.item.copytool.CopyToolKeys;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Shared helpers of the fluid valve slice.
 *
 * <p>{@link #OPEN} is the port of the original metadata 0/1 state shared by {@code fluid_valve},
 * {@code fluid_switch} and {@code fluid_counter_valve}. {@link #handleIdentifier} ports
 * {@code FluidDuctBase.handleActivation} for the identifier item that exists in the port
 * ({@code ItemFluidIdentifier}); the original keybind-controlled recursive change runs when the
 * player sneaks with the identifier, exactly like the original's {@code TOOL_CTRL}/sneak branch.</p>
 */
public final class FluidValves {
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    /** {@code FluidDuctBase.handleActivation(..., 64)} recursion budget. */
    public static final int RECURSION_LOOPS = 64;

    private FluidValves() { }

    /**
     * Port of {@code FluidDuctBase.handleActivation}. Returns {@code true} when the original would
     * have consumed the interaction: a different fluid on a plain right click, or any recursive
     * change attempt while sneaking. A same-type plain click returns {@code false}.
     */
    public static boolean handleIdentifier(Level level, BlockPos pos, Player player, ItemStack held) {
        if (!(held.getItem() instanceof ItemFluidIdentifier)) return false;
        if (!(level.getBlockEntity(pos) instanceof IFluidPipe pipe)) return false;
        HbmFluid next = ItemFluidIdentifier.getPrimary(held);
        if (!player.isShiftKeyDown()) {
            if (pipe.getFluidType() != next) {
                if (!level.isClientSide) pipe.setFluidType(next);
                return true;
            }
            return false;
        }
        if (!level.isClientSide) changeTypeRecursively(level, pos, pipe.getFluidType(), next, RECURSION_LOOPS);
        return true;
    }

    /**
     * Original {@code TileEntityPipeBaseNT.pasteSettings} / {@code TileEntityFluidPipeAnchor}
     * paste for the settings tool: entry {@code index} of {@code fluidID} (id 0 past the end),
     * applied to this pipe alone, or recursively over the {@code 64}-loop matching run while
     * Ctrl is held ({@code TOOL_CTRL} key state on the server).
     */
    public static void pastePipeType(Level level, BlockPos pos, Player player, CompoundTag nbt, int index, IFluidPipe pipe) {
        int[] ids = nbt.getIntArray("fluidID");
        if (ids.length == 0) return;
        int id = index >= 0 && index < ids.length ? ids[index] : 0;
        HbmFluid fluid = HbmFluids.fromId(id);
        if (CopyToolKeys.isCtrlDown(player)) {
            changeTypeRecursively(level, pos, pipe.getFluidType(), fluid, RECURSION_LOOPS);
        } else {
            pipe.setFluidType(fluid);
        }
    }

    /** {@code FluidDuctBase.changeTypeStandard} plus the anchor's linked-position recursion. */
    public static void changeTypeRecursively(Level level, BlockPos pos, HbmFluid prev, HbmFluid next, int loopsRemaining) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof IFluidPipe pipe)) return;
        if (pipe.getFluidType() != prev || pipe.getFluidType() == next) return;
        pipe.setFluidType(next);
        if (loopsRemaining <= 0) return;
        for (Direction dir : Direction.values()) {
            changeTypeRecursively(level, pos.relative(dir), prev, next, loopsRemaining - 1);
        }
        if (be instanceof FluidPipeAnchorEntity anchor) {
            for (BlockPos linked : anchor.getConnected()) {
                changeTypeRecursively(level, linked, prev, next, loopsRemaining - 1);
            }
        }
    }
}
