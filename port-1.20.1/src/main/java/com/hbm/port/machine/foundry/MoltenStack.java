package com.hbm.port.machine.foundry;

/** Port of {@code Mats.MaterialStack}: a mutable amount of one material. */
public final class MoltenStack {
    public final MoltenMaterial material;
    public int amount;

    public MoltenStack(MoltenMaterial material, int amount) {
        this.material = material;
        this.amount = amount;
    }

    public MoltenStack copy() { return new MoltenStack(material, amount); }
}
