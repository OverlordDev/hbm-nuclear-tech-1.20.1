package com.hbm.port.machine.utilmachines;

import com.hbm.port.api.multiblock.IDummyPart;

/**
 * Invisible shell block of a ported {@code BlockDummyable} multiblock: knows which core it belongs
 * to from its own block state, exactly like the original dummy metadata. Migrated to the shared
 * {@link IDummyPart} layer ({@code dummyable1}); {@code coreOf} keeps the slice-local meaning.
 */
public interface UtilMachinePart extends IDummyPart {
}
