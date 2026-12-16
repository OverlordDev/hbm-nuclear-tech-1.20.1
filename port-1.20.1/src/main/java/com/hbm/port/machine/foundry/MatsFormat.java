package com.hbm.port.machine.foundry;

/** Port of {@code Mats.formatAmount}; the shift "mB" view and the English shape names. */
public final class MatsFormat {
    private MatsFormat() { }

    static String amount(int amount) {
        return amount(amount, false);
    }

    /** Original {@code Mats.formatAmount(amount, showInMb)}: shift shows {@code amount * 2 + "mB"}. */
    public static String amount(int amount, boolean showInMb) {
        if (showInMb) return (amount * 2) + "mB";
        int rest = amount;
        int blocks = rest / MoltenShapes.BLOCK.q(1);
        rest -= MoltenShapes.BLOCK.q(blocks);
        int ingots = rest / MoltenShapes.INGOT.q(1);
        rest -= MoltenShapes.INGOT.q(ingots);
        int nuggets = rest / MoltenShapes.NUGGET.q(1);
        rest -= MoltenShapes.NUGGET.q(nuggets);
        StringBuilder builder = new StringBuilder();
        if (blocks > 0) builder.append(blocks).append(blocks == 1 ? " block " : " blocks ");
        if (ingots > 0) builder.append(ingots).append(ingots == 1 ? " ingot " : " ingots ");
        if (nuggets > 0) builder.append(nuggets).append(nuggets == 1 ? " nugget " : " nuggets ");
        if (rest > 0) builder.append(rest).append(rest == 1 ? " quantum" : " quanta");
        return builder.toString().trim();
    }
}
