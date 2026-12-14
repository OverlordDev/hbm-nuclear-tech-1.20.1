package com.hbm.port.item.plain3;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.IEventBus;

public final class Plain3Registration {
    private static boolean registered;

    private Plain3Registration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        Plain3Items.ITEMS.register(modBus);
    }
}
