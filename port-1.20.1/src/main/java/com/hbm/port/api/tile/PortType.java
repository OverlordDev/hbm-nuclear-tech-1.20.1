package com.hbm.port.api.tile;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.Objects;

/**
 * Port of the {@code INetworkProvider} a {@code TilePort} is typed with: either the power
 * provider ({@code Nodespace.THE_POWER_PROVIDER}) or one fluid's provider. A {@code null} type
 * and the {@code NONE} fluid disable the port, exactly like the original {@code TilePort.isEnabled}.
 */
public final class PortType {
    public enum Kind { POWER, FLUID }

    /** {@code Nodespace.THE_POWER_PROVIDER}. */
    public static final PortType POWER = new PortType(Kind.POWER, null);

    private final Kind kind;
    private final HbmFluid fluid;

    private PortType(Kind kind, HbmFluid fluid) {
        this.kind = kind;
        this.fluid = fluid;
    }

    /** The network provider of one fluid tank type; {@code fluid(HbmFluids.NONE)} disables the port. */
    public static PortType fluid(HbmFluid fluid) {
        return new PortType(Kind.FLUID, fluid);
    }

    public Kind kind() {
        return this.kind;
    }

    /** The fluid of a fluid type, {@code null} for power. */
    public HbmFluid fluid() {
        return this.fluid;
    }

    public boolean isPower() {
        return this.kind == Kind.POWER;
    }

    /** The {@code NONE} fluid type: a fluid port typed with it never creates a node. */
    public boolean isNoneFluid() {
        return this.kind == Kind.FLUID && this.fluid == HbmFluids.NONE;
    }

    @Override public boolean equals(Object other) {
        return other instanceof PortType type && this.kind == type.kind && this.fluid == type.fluid;
    }

    @Override public int hashCode() {
        return Objects.hash(this.kind, this.fluid);
    }

    @Override public String toString() {
        return this.isPower() ? "POWER" : "FLUID(" + (this.fluid == null ? "null" : this.fluid.getId()) + ")";
    }
}
