package com.hbm.port.material.tool.ability;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Port of {@code com.hbm.handler.ability.IBaseAbility}.
 *
 * <p>Abilities are stateless singletons; the level is always passed in as an {@code int}. As in
 * the original, {@link #levels()} returns {@code 1} for abilities without levels, and every call
 * that takes a level must receive a value in {@code [0, levels() - 1]}.</p>
 */
public interface IBaseAbility extends Comparable<IBaseAbility> {
    String getName();

    default String getExtension(int level) {
        return "";
    }

    /** Client-side display name including the level extension; the original returned a formatted string. */
    default Component getFullName(int level) {
        MutableComponent name = Component.translatable(getName());
        String extension = getExtension(level);
        return extension.isEmpty() ? name : name.append(extension);
    }

    default boolean isAllowed() {
        return true;
    }

    default int levels() {
        return 1;
    }

    default int sortOrder() {
        return hashCode();
    }

    @Override
    default int compareTo(IBaseAbility other) {
        return Integer.compare(sortOrder(), other.sortOrder());
    }
}
