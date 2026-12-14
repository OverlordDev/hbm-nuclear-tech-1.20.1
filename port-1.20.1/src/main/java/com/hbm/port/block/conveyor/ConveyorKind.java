package com.hbm.port.block.conveyor;

/**
 * The four belt variants of the original: {@code BlockConveyor}, {@code BlockConveyorExpress},
 * {@code BlockConveyorDouble} and {@code BlockConveyorTriple}.
 *
 * <p>The speed multiplier is the express override ({@code super.getTravelLocation(..., speed * 3)});
 * the wand metadata is {@code ItemConveyorWand.damageDropped} 0..3. The plain conveyor alone has
 * the {@code BlockConveyor.onScrew} right-curve-to-lift conversion.</p>
 */
public enum ConveyorKind {
    REGULAR(1.0D, 0, true),
    EXPRESS(3.0D, 1, false),
    DOUBLE(1.0D, 2, false),
    TRIPLE(1.0D, 3, false);

    /** {@code EXPRESS.getTravelLocation} multiplies the base 0.0625 by three. */
    public final double speedMultiplier;
    /** {@code damageDropped} of the original, i.e. the wand sub-item 0..3. */
    public final int wandMeta;
    /** {@code ItemConveyorWand.hasSnakesAndLadders}: only the regular belt bends into a lift. */
    public final boolean snakesAndLadders;

    ConveyorKind(double speedMultiplier, int wandMeta, boolean snakesAndLadders) {
        this.speedMultiplier = speedMultiplier;
        this.wandMeta = wandMeta;
        this.snakesAndLadders = snakesAndLadders;
    }
}
