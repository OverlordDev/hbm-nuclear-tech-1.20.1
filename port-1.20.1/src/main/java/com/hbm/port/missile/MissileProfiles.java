package com.hbm.port.missile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The ordered union of the missile tables, addressed by a single index in the entity data
 * watcher and in the entity NBT.
 *
 * <p>The first ten entries are {@link MissileType} in declaration order, so the index of a tier
 * 0..2 missile is its enum ordinal and every entity saved by the first missile stage keeps its
 * exact {@code missile} NBT value. The tier 3 rows follow at index 10..13, the tier 4 rows at
 * 14..17 and the fxentities1 special rows at 18..27.</p>
 */
public final class MissileProfiles {
    private static final List<MissileProfile> ALL;

    static {
        List<MissileProfile> all = new ArrayList<>();
        Collections.addAll(all, MissileType.values());
        Collections.addAll(all, Missile3Type.values());
        Collections.addAll(all, Missile4Type.values());
        Collections.addAll(all, MissileSpecialType.values());
        ALL = Collections.unmodifiableList(all);
    }

    private MissileProfiles() { }

    /** Stable index of a row; unknown profiles map to 0 ({@code missile_test}) rather than throwing. */
    public static int indexOf(MissileProfile profile) {
        int index = ALL.indexOf(profile);
        return index < 0 ? 0 : index;
    }

    /** Row for an index written by {@link #indexOf}. */
    public static MissileProfile byIndex(int index) {
        return index >= 0 && index < ALL.size() ? ALL.get(index) : MissileType.GENERIC;
    }

    public static List<MissileProfile> all() { return ALL; }
}
