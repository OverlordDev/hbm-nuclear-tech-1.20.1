package com.hbm.port.material.tool.ability;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Registers the ability activation listeners on the game bus. Called from
 * {@code ToolRegistration#register(IEventBus)} so {@code HbmPort} stays untouched.
 *
 * <p>No packet or key mapping is registered: the original activation keybind defaulted to the right
 * mouse button, and the right-click events are already server-authoritative. See
 * {@link ToolAbilityActivation}.</p>
 */
public final class AbilityRegistration {
    private static boolean registered;

    private AbilityRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        MinecraftForge.EVENT_BUS.register(ToolAbilityEvents.class);
    }
}
