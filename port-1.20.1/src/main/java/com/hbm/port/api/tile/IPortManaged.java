package com.hbm.port.api.tile;

/**
 * Marker for block entities (cores and dummy parts) whose power/fluid network participation is
 * governed by {@code TilePort} nodes instead of the nodespaces' neighbour scan.
 *
 * <p>{@code UniNodespace} and {@code FluidNodespace} skip such block entities when they scan the
 * neighbours of a net for handlers, so a migrated machine connects only through the cells and
 * directions its port definitions declare - and only while its ports are enabled. Unmigrated
 * machines do not implement this interface and keep the legacy scan behaviour.</p>
 */
public interface IPortManaged {
}
