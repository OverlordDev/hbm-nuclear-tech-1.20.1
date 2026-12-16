package com.hbm.port.item.armorfood;

import net.minecraft.client.Minecraft;

/** Client-only bridge so the item classes never reference client types on a dedicated server. */
public final class RttyClientHooks {
    private RttyClientHooks() { }

    public static void open(boolean pager, String initialChannel) {
        Minecraft.getInstance().setScreen(new RttyChannelScreen(pager, initialChannel == null ? "" : initialChannel));
    }
}
