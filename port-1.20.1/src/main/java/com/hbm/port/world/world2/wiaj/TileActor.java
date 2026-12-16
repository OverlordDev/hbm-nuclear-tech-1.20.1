package com.hbm.port.world.world2.wiaj;

import net.minecraft.nbt.CompoundTag;

/**
 * Headless data port of {@code com.hbm.wiaj.actors.ActorTileEntity}: the renderer is reduced to
 * its original descriptor id (e.g. {@code "firebox"}, {@code "stirling"}, {@code "gascent"},
 * {@code "silex"}, {@code "fel"}, {@code "crucible"}, {@code "foundry"}) and the original NBT
 * data the scene configures through {@code ActionUpdateActor}. The OpenGL actor renderers are
 * client code and are not ported.
 */
public final class TileActor implements WiajActor {
    private final String rendererId;
    private final CompoundTag data;

    public TileActor(String rendererId, CompoundTag data) {
        this.rendererId = rendererId;
        this.data = data.copy();
    }

    public String rendererId() { return this.rendererId; }
    public CompoundTag data() { return this.data; }

    @Override
    public void setActorData(CompoundTag data) {
        this.data.merge(data);
    }

    @Override
    public void setDataPoint(String tag, Object value) {
        if (value instanceof String s) this.data.putString(tag, s);
        if (value instanceof Integer i) this.data.putInt(tag, i);
        if (value instanceof Float f) this.data.putFloat(tag, f);
        if (value instanceof Double d) this.data.putDouble(tag, d);
        if (value instanceof Boolean b) this.data.putBoolean(tag, b);
        if (value instanceof Byte b) this.data.putByte(tag, b);
        if (value instanceof Short s) this.data.putShort(tag, s);
    }
}
