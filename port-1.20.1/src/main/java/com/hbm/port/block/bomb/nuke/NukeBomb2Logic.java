package com.hbm.port.block.bomb.nuke;

import net.minecraft.world.Container;
import net.minecraft.world.item.Item;

/**
 * The original arming checks of the six gated warheads, shared by the block entity (server gating)
 * and the menu (the client screen computes the same flags from its synchronised slots, exactly like
 * the 1.7.10 GUI read the live tile entity).
 *
 * <p>Component tables, straight from the tile entities:</p>
 * <ul>
 *   <li>F.L.E.I.J.A.: 0/1 {@code fleija_igniter}, 2/3/4 {@code fleija_propellant},
 *       5..10 {@code fleija_core} (eleven parts).</li>
 *   <li>Tsar Bomba: 0..3 {@code explosive_lenses} and 4 {@code man_core}; filled adds
 *       slot 5 {@code tsar_core}.</li>
 *   <li>The Prototype: 0/1 and 12/13 {@code cell_sas3}, 2/3 and 10/11 quad uranium rods,
 *       4/5 and 8/9 quad lead rods, 6/7 quad neptunium-237 rods.</li>
 *   <li>The Blue Rinse: igniter, propellant, propellant, igniter, core, igniter, propellant,
 *       propellant, igniter.</li>
 *   <li>N² Mine: twelve {@code n2_charge}.</li>
 *   <li>Balefire Bomb: {@code egg_balefire} plus a {@code battery_spark} or
 *       {@code battery_trixite} (handled by {@link NukeBomb2Entity#isLoaded()}).</li>
 * </ul>
 *
 * <p>The custom nuke has no arming check at all: its original redstone handler detonated it
 * unconditionally, even with an empty grid.</p>
 */
final class NukeBomb2Logic {
    private NukeBomb2Logic() { }

    static boolean isReady(NukeBomb2Kind kind, Container container) {
        return switch (kind) {
            case CUSTOM -> true;
            case FLEIJA -> is(container, 0, NukeBomb2Registration.FLEIJA_IGNITER.get())
                    && is(container, 1, NukeBomb2Registration.FLEIJA_IGNITER.get())
                    && is(container, 2, NukeBomb2Registration.FLEIJA_PROPELLANT.get())
                    && is(container, 3, NukeBomb2Registration.FLEIJA_PROPELLANT.get())
                    && is(container, 4, NukeBomb2Registration.FLEIJA_PROPELLANT.get())
                    && cores(container, NukeBomb2Registration.FLEIJA_CORE.get(), 5, 6, 7, 8, 9, 10);
            case TSAR -> lenses(container, 0, 1, 2, 3)
                    && is(container, 4, NukeBombRegistration.MAN_CORE.get());
            case PROTOTYPE -> is(container, 0, NukeBomb2Registration.cellSas3())
                    && is(container, 1, NukeBomb2Registration.cellSas3())
                    && rods(container, NukeBomb2Registration.ROD_QUAD_URANIUM.get(), 2, 3, 10, 11)
                    && rods(container, NukeBomb2Registration.ROD_QUAD_LEAD.get(), 4, 5, 8, 9)
                    && rods(container, NukeBomb2Registration.ROD_QUAD_NP237.get(), 6, 7)
                    && is(container, 12, NukeBomb2Registration.cellSas3())
                    && is(container, 13, NukeBomb2Registration.cellSas3());
            case SOLINIUM -> is(container, 0, NukeBomb2Registration.SOLINIUM_IGNITER.get())
                    && is(container, 1, NukeBomb2Registration.SOLINIUM_PROPELLANT.get())
                    && is(container, 2, NukeBomb2Registration.SOLINIUM_PROPELLANT.get())
                    && is(container, 3, NukeBomb2Registration.SOLINIUM_IGNITER.get())
                    && is(container, 4, NukeBomb2Registration.SOLINIUM_CORE.get())
                    && is(container, 5, NukeBomb2Registration.SOLINIUM_IGNITER.get())
                    && is(container, 6, NukeBomb2Registration.SOLINIUM_PROPELLANT.get())
                    && is(container, 7, NukeBomb2Registration.SOLINIUM_PROPELLANT.get())
                    && is(container, 8, NukeBomb2Registration.SOLINIUM_IGNITER.get());
            case N2 -> charges(container, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11);
            case BALEFIRE -> false;
        };
    }

    /** {@code TileEntityNukeTsar.isFilled}: the ready set plus the optional Tsar core. */
    static boolean isFilled(Container container) {
        return lenses(container, 0, 1, 2, 3)
                && is(container, 4, NukeBombRegistration.MAN_CORE.get())
                && is(container, 5, NukeBomb2Registration.TSAR_CORE.get());
    }

    private static boolean lenses(Container container, int... slots) {
        return all(container, NukeBombRegistration.EXPLOSIVE_LENSES.get(), slots);
    }

    private static boolean cores(Container container, Item item, int... slots) {
        return all(container, item, slots);
    }

    private static boolean rods(Container container, Item item, int... slots) {
        return all(container, item, slots);
    }

    private static boolean charges(Container container, int... slots) {
        return all(container, NukeBomb2Registration.N2_CHARGE.get(), slots);
    }

    private static boolean all(Container container, Item item, int... slots) {
        for (int slot : slots) {
            if (!is(container, slot, item)) return false;
        }
        return true;
    }

    private static boolean is(Container container, int slot, Item item) {
        return container.getItem(slot).is(item);
    }
}
