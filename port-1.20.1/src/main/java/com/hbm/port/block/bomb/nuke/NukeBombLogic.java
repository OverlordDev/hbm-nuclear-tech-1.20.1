package com.hbm.port.block.bomb.nuke;

import net.minecraft.world.Container;
import net.minecraft.world.item.Item;

/**
 * The original {@code exp1()}..{@code exp4()}, {@code isReady()} and {@code isFilled()} checks of
 * the four bomb tile entities, shared by the block entity (server gating) and the menu (the client
 * screen computes the same flags from its synchronised slots, exactly like the 1.7.10 GUI read the
 * live tile entity).
 *
 * <p>Component tables, straight from {@code TileEntityNukeGadget/Boy/Man/Mike}:</p>
 * <ul>
 *   <li>Gadget: lens slots 1..4 {@code early_explosive_lenses}, slot 0 {@code gadget_wireing},
 *       slot 5 {@code gadget_core}.</li>
 *   <li>Boy: slot 0 {@code boy_shielding}, 1 {@code boy_target}, 2 {@code boy_bullet},
 *       3 {@code boy_propellant}, 4 {@code boy_igniter}.</li>
 *   <li>Man: lens slots 1..4 {@code early_explosive_lenses}, slot 0 {@code man_igniter},
 *       slot 5 {@code man_core}.</li>
 *   <li>Mike: lens slots 0..3 {@code explosive_lenses}, slot 4 {@code man_core}; filled adds
 *       slot 5 {@code mike_core}, 6 {@code mike_deut}, 7 {@code mike_cooling_unit}.</li>
 * </ul>
 *
 * <p>{@code isFilled()} is not an ignition gate: the original {@code NukeMike} neighbour handler
 * calls {@code isReady() && !isFilled()} and then {@code isFilled()} separately, and
 * {@code isFilled()} already implies {@code isReady()} for slots 0..4. The port therefore ignites on
 * {@code isReady()} for all four bombs and keeps {@code isFilled()} only for the Ivy Mike GUI and
 * for the original (unused) radius branch.</p>
 */
final class NukeBombLogic {
    private NukeBombLogic() { }

    static boolean isReady(NukeBombKind kind, Container container) {
        return switch (kind) {
            case GADGET -> lenses(container, 1, 2, 3, 4)
                    && is(container, 0, NukeBombRegistration.GADGET_WIRING.get())
                    && is(container, 5, NukeBombRegistration.GADGET_CORE.get());
            case BOY -> is(container, 0, NukeBombRegistration.BOY_SHIELDING.get())
                    && is(container, 1, NukeBombRegistration.BOY_TARGET.get())
                    && is(container, 2, NukeBombRegistration.BOY_BULLET.get())
                    && is(container, 3, NukeBombRegistration.BOY_PROPELLANT.get())
                    && is(container, 4, NukeBombRegistration.BOY_IGNITER.get());
            case MAN -> lenses(container, 1, 2, 3, 4)
                    && is(container, 0, NukeBombRegistration.MAN_IGNITER.get())
                    && is(container, 5, NukeBombRegistration.MAN_CORE.get());
            case MIKE -> lensesOf(container, NukeBombRegistration.EXPLOSIVE_LENSES.get(), 0, 1, 2, 3)
                    && is(container, 4, NukeBombRegistration.MAN_CORE.get());
        };
    }

    /** {@code TileEntityNukeMike.isFilled}: the full eight-slot stage 2 set, not just the extras. */
    static boolean isFilled(Container container) {
        return lensesOf(container, NukeBombRegistration.EXPLOSIVE_LENSES.get(), 0, 1, 2, 3)
                && is(container, 4, NukeBombRegistration.MAN_CORE.get())
                && is(container, 5, NukeBombRegistration.MIKE_CORE.get())
                && is(container, 6, NukeBombRegistration.MIKE_DEUT.get())
                && is(container, 7, NukeBombRegistration.MIKE_COOLING_UNIT.get());
    }

    /** {@code exp1()}..{@code exp4()}: only Gadget and Man draw those four lenses. */
    static boolean lens(NukeBombKind kind, Container container, int socket) {
        if (kind != NukeBombKind.GADGET && kind != NukeBombKind.MAN) return false;
        return is(container, socket, NukeBombRegistration.EARLY_LENSES.get());
    }

    private static boolean lenses(Container container, int... slots) {
        return lensesOf(container, NukeBombRegistration.EARLY_LENSES.get(), slots);
    }

    private static boolean lensesOf(Container container, Item lens, int... slots) {
        for (int slot : slots) {
            if (!is(container, slot, lens)) return false;
        }
        return true;
    }

    private static boolean is(Container container, int slot, Item item) {
        return container.getItem(slot).is(item);
    }
}
