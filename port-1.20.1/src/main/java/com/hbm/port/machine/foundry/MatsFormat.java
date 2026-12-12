package com.hbm.port.machine.foundry;

/** Port of {@code Mats.formatAmount}; the shift "mB" view is not part of the foundry GUI. */
final class MatsFormat {
    private MatsFormat() { }

    static String amount(int amount) {
        int blocks = amount / MoltenShapes.BLOCK.q(1);
        amount -= MoltenShapes.BLOCK.q(blocks);
        int ingots = amount / MoltenShapes.INGOT.q(1);
        amount -= MoltenShapes.INGOT.q(ingots);
        int nuggets = amount / MoltenShapes.NUGGET.q(1);
        amount -= MoltenShapes.NUGGET.q(nuggets);
        StringBuilder builder = new StringBuilder();
        if (blocks > 0) builder.append(blocks).append(blocks == 1 ? " block " : " blocks ");
        if (ingots > 0) builder.append(ingots).append(ingots == 1 ? " ingot " : " ingots ");
        if (nuggets > 0) builder.append(nuggets).append(nuggets == 1 ? " nugget " : " nuggets ");
        if (amount > 0) builder.append(amount).append(amount == 1 ? " quantum" : " quanta");
        return builder.toString().trim();
    }
}
