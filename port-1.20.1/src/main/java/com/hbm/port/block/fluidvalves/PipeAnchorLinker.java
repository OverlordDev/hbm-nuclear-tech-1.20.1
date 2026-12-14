package com.hbm.port.block.fluidvalves;

/**
 * Port of the pipe-anchor half of {@code ItemWrench} and
 * {@code TileEntityPipelineBase.canConnect(TileEntityPipelineBase, TileEntityPipelineBase)}:
 * the five original status codes and the 10-block link range. The wrench item itself is not in
 * the port; the port exposes the same operation as {@link #link(PipeAnchorEntity, PipeAnchorEntity)}.
 */
public final class PipeAnchorLinker {
    /** {@code TileEntityPipelineBase.getMaxPipeLength} = 10. */
    public static final double MAX_PIPE_LENGTH = 10.0D;

    private PipeAnchorLinker() { }

    /**
     * Status codes: 0 connected, 1 incompatible network type, 2 same anchor, 3 too far away,
     * 4 fluid types do not match.
     */
    public static int canConnect(PipeAnchorEntity first, PipeAnchorEntity second) {
        if (first.networkType() != second.networkType()) return 1;
        if (first == second) return 2;
        int result = first.canConnectAnchor(second);
        if (result != 0) return result;
        double dx = second.getBlockPos().getX() - first.getBlockPos().getX();
        double dy = second.getBlockPos().getY() - first.getBlockPos().getY();
        double dz = second.getBlockPos().getZ() - first.getBlockPos().getZ();
        double len = Math.min(MAX_PIPE_LENGTH, MAX_PIPE_LENGTH);
        return len >= Math.sqrt(dx * dx + dy * dy + dz * dz) ? 0 : 3;
    }

    /** The wrench's success branch: on status 0 both anchors add each other to their lists. */
    public static int link(PipeAnchorEntity first, PipeAnchorEntity second) {
        int result = canConnect(first, second);
        if (result == 0) {
            first.addConnection(second.getBlockPos());
            second.addConnection(first.getBlockPos());
        }
        return result;
    }
}
