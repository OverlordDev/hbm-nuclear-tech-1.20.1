package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.rbmk.TileEntityRBMKRod}: the rod burns the flux
 * received last tick, transfers core heat to the hull, hands hull heat to the column, and
 * spreads the output as four fresh streams for the next tick. The fuel arithmetic lives in
 * {@link RbmkFuelRodItem}.
 *
 * <p>{@link #lastInFlux} and {@link #lastOutFlux} are diagnostic copies of the local values of
 * the original tick; they do not feed back into the simulation.</p>
 */
public class RbmkRodEntity extends RbmkColumnEntity implements IRbmkFluxReceiver, IRbmkLoadable {
    public double fluxFastRatio;
    public double fluxQuantity;
    public double lastFluxQuantity;
    public double lastFluxRatio;
    public double lastInFlux;
    public double lastOutFlux;

    public boolean hasRod;
    public int rodColor;
    /** Set when this column held {@code rbmk_fuel_drx} at meltdown; drives the digamma shell pass. */
    public boolean digammaMelt;

    private final NonNullList<ItemStack> inventory = NonNullList.withSize(1, ItemStack.EMPTY);

    public RbmkRodEntity(BlockPos pos, BlockState state) {
        this(RbmkRegistration.RBMK_ROD_ENTITY.get(), pos, state);
    }

    protected RbmkRodEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public RbmkType getRbmkType() {
        return RbmkType.ROD;
    }

    @Override
    public RbmkColumnType getConsoleType() {
        return RbmkColumnType.FUEL;
    }

    /** {@code TileEntityRBMKRod.getNBTForConsole}: fuel data plus the rod melting point. */
    @Override
    public CompoundTag getNBTForConsole() {
        CompoundTag data = new CompoundTag();
        ItemStack stack = this.inventory.get(0);
        if (!stack.isEmpty() && stack.getItem() instanceof RbmkFuelRodItem rod) {
            data.putDouble("enrichment", RbmkFuelRodItem.getEnrichment(stack));
            data.putDouble("xenon", RbmkFuelRodItem.getPoison(stack));
            data.putDouble("c_heat", RbmkFuelRodItem.getHullHeat(stack));
            data.putDouble("c_coreHeat", RbmkFuelRodItem.getCoreHeat(stack));
            data.putDouble("c_maxHeat", rod.meltingPoint);
        }
        return data;
    }

    @Override
    public boolean isModerated() {
        return this.getBlockState().getBlock() instanceof RbmkRodBlock block && block.moderated;
    }

    @Override
    public void receiveFlux(RbmkNeutronStream stream) {
        double fastFlux = this.fluxQuantity * this.fluxFastRatio;
        double fastFluxIn = stream.fluxQuantity * stream.fluxRatio;
        this.fluxQuantity += stream.fluxQuantity;
        this.fluxFastRatio = (fastFlux + fastFluxIn) / this.fluxQuantity;
    }

    @Override
    public void tickColumn() {
        if (!(this.level instanceof ServerLevel server)) return;

        ItemStack stack = this.inventory.get(0);
        if (!stack.isEmpty() && stack.getItem() instanceof RbmkFuelRodItem rod) {
            this.rodColor = rod.colorTint;
            double fluxRatioOut;
            double fluxQuantityOut;

            if (rod.specialFluxCurve) {
                fluxRatioOut = rod.fluxRatioOut(this.fluxFastRatio, RbmkFuelRodItem.getEnrichment(stack));
                double fluxIn = rod.fluxFromRatio(this.fluxQuantity, this.fluxFastRatio);
                this.lastInFlux = fluxIn;
                fluxQuantityOut = rod.burn(server, stack, fluxIn);
            } else {
                fluxRatioOut = rod.rType == NType.SLOW ? 0 : 1;
                double fluxIn = fluxFromType(rod.nType);
                this.lastInFlux = fluxIn;
                fluxQuantityOut = rod.burn(server, stack, fluxIn);
            }
            this.lastOutFlux = fluxQuantityOut;

            rod.updateHeat(server, stack, 1.0D);
            this.heat += rod.provideHeat(server, stack, this.heat, 1.0D);

            if (!this.hasLid()) this.radiateFromFlux(server, this.fluxQuantity);

            super.tickColumn();

            if (this.heat > this.maxHeat()) {
                if (RBMKDials.getMeltdownsDisabled(server)) {
                    server.sendParticles(ParticleTypes.FLAME, this.worldPosition.getX() + 0.5D,
                            this.worldPosition.getY() + RBMKDials.getColumnHeight(server) + 0.5D,
                            this.worldPosition.getZ() + 0.5D, 1, 0D, 0.2D, 0D, 0D);
                } else {
                    this.meltdown();
                }
                this.lastFluxRatio = 0;
                this.lastFluxQuantity = 0;
                this.fluxQuantity = 0;
                return;
            }

            if (this.heat > 10_000D) this.heat = 10_000D;

            this.lastFluxQuantity = this.fluxQuantity;
            this.lastFluxRatio = this.fluxFastRatio;
            this.fluxQuantity = 0;
            this.fluxFastRatio = 0;

            this.spreadFlux(fluxQuantityOut, fluxRatioOut);
            this.hasRod = true;
            this.setChanged();
        } else {
            this.lastFluxRatio = 0;
            this.lastFluxQuantity = 0;
            this.fluxQuantity = 0;
            this.fluxFastRatio = 0;
            this.hasRod = false;
            super.tickColumn();
        }
    }

    private double fluxFromType(NType type) {
        double fastFlux = this.fluxQuantity * this.fluxFastRatio;
        double slowFlux = this.fluxQuantity * (1 - this.fluxFastRatio);
        return switch (type) {
            case SLOW -> slowFlux + fastFlux * 0.5;
            case FAST -> fastFlux + slowFlux * 0.3;
            case ANY -> this.fluxQuantity;
        };
    }

    protected void spreadFlux(double flux, double ratio) {
        if (flux == 0D) return;
        if (!(this.level instanceof ServerLevel server)) return;
        RbmkSimulation simulation = RbmkSimulation.get(server);
        simulation.enqueue(new RbmkNeutronStream(this, 0, -1, flux, ratio));
        simulation.enqueue(new RbmkNeutronStream(this, 1, 0, flux, ratio));
        simulation.enqueue(new RbmkNeutronStream(this, 0, 1, flux, ratio));
        simulation.enqueue(new RbmkNeutronStream(this, -1, 0, flux, ratio));
    }

    public ItemStack getRod() {
        return this.inventory.get(0);
    }

    public void setRod(ItemStack stack) {
        this.inventory.set(0, stack);
        this.setChanged();
    }

    /** {@code TileEntityRBMKRod.coldEnoughForAutoloader}: hull heat at most 1,000 TU. */
    public boolean coldEnoughForAutoloader() {
        ItemStack stack = this.inventory.get(0);
        if (!stack.isEmpty() && stack.getItem() instanceof RbmkFuelRodItem) {
            return RbmkFuelRodItem.getHullHeat(stack) <= 1_000D;
        }
        return true;
    }

    /** The original nulls the slot on meltdown without dropping the rod. */
    public void destroyRod() {
        this.inventory.set(0, ItemStack.EMPTY);
        this.hasRod = false;
        this.fluxQuantity = 0;
        this.fluxFastRatio = 0;
        this.setChanged();
    }

    /**
     * {@code TileEntityRBMKRod.onMelt}. A loaded channel fills its column with corium in 1.7.10
     * and throws one to three fuel chunks; the corium block is not ported, so the column uses the
     * original pribris shell instead while keeping the fuel debris count. {@code rbmk_fuel_drx}
     * still marks the meltdown as digamma, exactly like the original static flag.
     */
    @Override
    public void onMelt(int reduce) {
        boolean moderated = this.isModerated();
        int h = Math.max(1, RBMKDials.getColumnHeight(this.level));
        reduce = Mth.clamp(reduce, 1, h);
        if (this.level.random.nextInt(3) == 0) reduce++;

        ItemStack stack = this.inventory.get(0);
        boolean corium = !stack.isEmpty() && stack.getItem() instanceof RbmkFuelRodItem;
        if (corium && stack.is(RbmkItems.RBMK_FUEL_DRX.get())) this.digammaMelt = true;

        this.destroyRod();
        this.standardMelt(reduce);

        if (corium) {
            int count = 1 + this.level.random.nextInt(h);
            for (int i = 0; i < count; i++) this.spawnDebris(RbmkDebrisType.FUEL);
        }

        if (moderated) {
            int count = 2 + this.level.random.nextInt(2);
            for (int i = 0; i < count; i++) this.spawnDebris(RbmkDebrisType.GRAPHITE);
        }

        this.spawnDebris(RbmkDebrisType.ELEMENT);
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("fluxQuantity", this.lastFluxQuantity);
        tag.putDouble("fluxMod", this.lastFluxRatio);
        tag.putBoolean("hasRod", this.hasRod);
        CompoundTag items = new CompoundTag();
        ContainerHelper.saveAllItems(items, this.inventory);
        tag.put("items", items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("fluxFast") || tag.contains("fluxSlow")) {
            this.fluxQuantity = tag.getDouble("fluxFast") + tag.getDouble("fluxSlow");
            this.fluxFastRatio = this.fluxQuantity > 0 ? tag.getDouble("fluxFast") / this.fluxQuantity : 0;
        } else {
            this.fluxQuantity = tag.getDouble("fluxQuantity");
            this.fluxFastRatio = tag.getDouble("fluxMod");
        }
        this.hasRod = tag.getBoolean("hasRod");
        if (tag.contains("items")) ContainerHelper.loadAllItems(tag.getCompound("items"), this.inventory);
    }

    @Override
    public boolean canLoad(ItemStack toLoad) {
        return !toLoad.isEmpty() && this.inventory.get(0).isEmpty();
    }

    @Override
    public void load(ItemStack toLoad) {
        this.setRod(toLoad.copy());
    }

    @Override
    public boolean canUnload() {
        return !this.inventory.get(0).isEmpty();
    }

    @Override
    public ItemStack provideNext() {
        return this.inventory.get(0);
    }

    @Override
    public void unload() {
        this.setRod(ItemStack.EMPTY);
    }
}
