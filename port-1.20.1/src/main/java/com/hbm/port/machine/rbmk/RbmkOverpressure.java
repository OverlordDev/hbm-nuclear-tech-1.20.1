package com.hbm.port.machine.rbmk;

import com.hbm.port.api.fluid.IFluidReceiver;
import com.hbm.port.api.tile.IOverpressurable;
import com.hbm.port.fluid.FluidNet;
import com.hbm.port.fluid.FluidNode;
import com.hbm.port.fluid.FluidNodespace;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of the fluid-pipe overpressure event in {@code TileEntityRBMKBase.meltdown}: the RBMK
 * boiler's {@code onMelt} collects the steam nets of its outgoing ports into the static
 * {@code pipes} set, then the meltdown removes up to {@code min(links / 5, 100)} pipe nodes
 * (only positions that hold a block entity) and handles every subscribed receiver: an
 * {@link IOverpressurable} receiver gets its own {@code explode} callback, any other receiver
 * block entity is deleted and blown up with the original radius 5, no-fire, no-block-damage
 * explosion.
 *
 * <p>In 1.7.10 the pipes were {@code FluidNetMK2} objects and the receivers
 * {@code IFluidReceiverMK2}. The port's {@link FluidNet} keeps the same link and receiver sets in
 * {@link FluidNodespace}; {@link #pipes()} exposes the collected nets for tests.</p>
 */
public final class RbmkOverpressure {
    private static final Set<FluidNet> PIPES = new LinkedHashSet<>();

    private RbmkOverpressure() { }

    public static void clear() {
        PIPES.clear();
    }

    public static void addPipes(Collection<FluidNet> nets) {
        PIPES.addAll(nets);
    }

    public static Set<FluidNet> pipes() {
        return Collections.unmodifiableSet(PIPES);
    }

    public static int pipeCount() {
        return PIPES.size();
    }

    /** {@code TileEntityRBMKBase.meltdown}'s overpressure block. */
    public static void apply(ServerLevel level) {
        if (!RBMKDials.getOverpressure(level) || PIPES.isEmpty()) return;

        HashSet<FluidNode> pipeBlocks = new HashSet<>();
        HashSet<IFluidReceiver> pipeReceivers = new HashSet<>();
        for (FluidNet net : PIPES) {
            pipeBlocks.addAll(FluidNodespace.netLinks(net));
            pipeReceivers.addAll(FluidNodespace.netReceivers(net));
        }

        int count = 0;
        int max = Math.min(pipeBlocks.size() / 5, 100);
        Iterator<FluidNode> itPipes = pipeBlocks.iterator();

        while (itPipes.hasNext() && count < max) {
            FluidNode node = itPipes.next();
            for (BlockPos pos : node.positions) {
                if (level.getBlockEntity(pos) != null) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
            count++;
        }

        Iterator<IFluidReceiver> itReceivers = pipeReceivers.iterator();
        while (itReceivers.hasNext()) {
            IFluidReceiver con = itReceivers.next();
            if (!(con instanceof BlockEntity tile)) continue;
            if (con instanceof IOverpressurable overpressurable) {
                overpressurable.explode(level, tile.getBlockPos());
            } else {
                BlockPos pos = tile.getBlockPos();
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                level.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                        5F, false, Level.ExplosionInteraction.NONE);
            }
        }
    }
}
