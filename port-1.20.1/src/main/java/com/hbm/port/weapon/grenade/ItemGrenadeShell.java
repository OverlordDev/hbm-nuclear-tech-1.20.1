package com.hbm.port.weapon.grenade;

import net.minecraft.world.item.Item;

/** Port of {@code ItemGrenadeShell}: one item per shell constant, with the original stack limit. */
public class ItemGrenadeShell extends Item {
    private final GrenadeShell shell;

    public ItemGrenadeShell(GrenadeShell shell) {
        super(new Item.Properties().stacksTo(shell.stackLimit()));
        this.shell = shell;
    }

    public GrenadeShell shell() { return shell; }
}
