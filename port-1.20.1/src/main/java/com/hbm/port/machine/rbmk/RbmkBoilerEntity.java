package com.hbm.port.machine.rbmk;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.rbmk.TileEntityRBMKBoiler}: a 10,000 mB water tank, a
 * 1,000,000 mB steam tank and the original RBMK heat-to-steam conversion.
 *
 * <p>The original consumes {@code RBMKDials.getBoilerHeatConsumption} (0.1) TU per mB of water and
 * produces {@code 100 / steamFactor} mB of steam per mB of water, where the factor is 1 (steam),
 * 10 (hot steam), 100 (superhot steam) or 1000 (ultrahot steam). The steam type itself is only
 * changed by the compressor button and its heat floor is 100/300/450/600 TU. The vent counter is
 * kept but the particle and sound effects are omitted like the other stage 2b visuals.</p>
 *
 * <p>Stage 2b collapses the four-block column to one block, so the original
 * {@code ModulePortManFluidAdaptive} and its loader-shape variants are replaced by the standard
 * UNINOS transceiver tanks: {@link #feed} receives and {@link #steam} sends on every side.</p>
 */
public class RbmkBoilerEntity extends RbmkColumnEntity implements IFluidStandardTransceiver, MenuProvider, ContainerData {
    public static final int FEED_CAPACITY = 10_000;
    public static final int STEAM_CAPACITY = 1_000_000;
    /** Data slot 0: feed fill; 1: feed capacity; 2: steam fill in 1/1000; 3: steam type id; 4: heat. */
    public static final int DATA_COUNT = 5;
    private static final int STEAM_SCALE = 1_000;

    public final HbmFluidTank feed = new HbmFluidTank(HbmFluids.WATER, FEED_CAPACITY);
    public final HbmFluidTank steam = new HbmFluidTank(HbmFluids.STEAM, STEAM_CAPACITY);
    public int consumption;
    public int output;
    public int ventDelay;

    public RbmkBoilerEntity(BlockPos pos, BlockState state) {
        super(RbmkAuxRegistration.RBMK_BOILER_ENTITY.get(), pos, state);
    }

    /** {@code TileEntityRBMKBoiler.updateEntity}: boil first, then the shared column heat pass. */
    @Override
    public void tickColumn() {
        if (this.level instanceof ServerLevel server) this.boil(server);
        super.tickColumn();
    }

    protected void boil(ServerLevel level) {
        this.consumption = 0;
        this.output = 0;
        if (this.ventDelay > 0) this.ventDelay--;

        double heatCap = getHeatFromSteam(this.steam.getTankType());
        double heatProvided = this.heat - heatCap;
        if (heatProvided <= 0D) return;

        double heatPerMbWater = RBMKDials.getBoilerHeatConsumption(level);
        double steamFactor = getFactorFromSteam(this.steam.getTankType());
        int waterUsed;
        int steamProduced;

        if (this.steam.getTankType() == HbmFluids.ULTRAHOTSTEAM) {
            steamProduced = (int) Math.floor((heatProvided / heatPerMbWater) * 100D / steamFactor);
            waterUsed = (int) Math.floor(steamProduced / 100D * steamFactor);

            if (this.feed.getFill() < waterUsed) {
                steamProduced = (int) Math.floor(this.feed.getFill() * 100D / steamFactor);
                waterUsed = (int) Math.floor(steamProduced / 100D * steamFactor);
            }
        } else {
            waterUsed = (int) Math.floor(heatProvided / heatPerMbWater);
            waterUsed = Math.min(waterUsed, this.feed.getFill());
            steamProduced = (int) Math.floor((waterUsed * 100D) / steamFactor);
        }

        this.consumption = waterUsed;
        this.output = steamProduced;

        this.feed.setFill(this.feed.getFill() - waterUsed);
        this.steam.setFill(this.steam.getFill() + steamProduced);

        if (this.steam.getFill() > this.steam.getMaxFill()) {
            this.steam.setFill(this.steam.getMaxFill());
            if (this.ventDelay <= 0) this.ventDelay = 20 + level.random.nextInt(10);
        }

        this.heat -= waterUsed * heatPerMbWater;
        this.setChanged();
    }

    /** {@code TileEntityRBMKBoiler.getHeatFromSteam}. */
    public static double getHeatFromSteam(HbmFluid type) {
        if (type == HbmFluids.STEAM) return 100D;
        if (type == HbmFluids.HOTSTEAM) return 300D;
        if (type == HbmFluids.SUPERHOTSTEAM) return 450D;
        if (type == HbmFluids.ULTRAHOTSTEAM) return 600D;
        return 0D;
    }

    /** {@code TileEntityRBMKBoiler.getFactorFromSteam}. */
    public static double getFactorFromSteam(HbmFluid type) {
        if (type == HbmFluids.STEAM) return 1D;
        if (type == HbmFluids.HOTSTEAM) return 10D;
        if (type == HbmFluids.SUPERHOTSTEAM) return 100D;
        if (type == HbmFluids.ULTRAHOTSTEAM) return 1000D;
        return 0D;
    }

    /**
     * {@code TileEntityRBMKBoiler.cyceCompressor}. The original calls {@code setTankType} first,
     * which clears the tank, and only then divides the already zero fill; that ordering is kept.
     */
    public void cycleCompressor() {
        if (this.heat > 50D && this.feed.getFill() > 0) return;

        HbmFluid type = this.steam.getTankType();
        if (type == HbmFluids.STEAM) {
            this.steam.setTankType(HbmFluids.HOTSTEAM);
            this.steam.setFill(this.steam.getFill() / 10);
        }
        if (type == HbmFluids.HOTSTEAM) {
            this.steam.setTankType(HbmFluids.SUPERHOTSTEAM);
            this.steam.setFill(this.steam.getFill() / 10);
        }
        if (type == HbmFluids.SUPERHOTSTEAM) {
            this.steam.setTankType(HbmFluids.ULTRAHOTSTEAM);
            this.steam.setFill(this.steam.getFill() / 10);
        }
        if (type == HbmFluids.ULTRAHOTSTEAM) {
            this.steam.setTankType(HbmFluids.STEAM);
            this.steam.setFill(Math.min(this.steam.getFill() * 1000, this.steam.getMaxFill()));
        }
        this.setChanged();
    }

    /**
     * {@code TileEntityRBMKBoiler.onMelt}: with the overpressure dial on, collect the valid fluid
     * nets of the outgoing steam ports into the static pipes set before the melt sequence runs.
     * The port boiler's steam tank sends on every side, so its subscribed provider nets of the
     * steam tank's fluid type are the equivalent of the original outgoing port connections.
     */
    @Override
    public void onMelt(int reduce) {
        if (this.level instanceof ServerLevel level && RBMKDials.getOverpressure(level)) {
            RbmkOverpressure.addPipes(com.hbm.port.fluid.FluidNodespace.providerNets(level, this,
                    this.steam.getTankType()));
        }
        super.onMelt(reduce);
    }

    @Override
    public RbmkColumnType getConsoleType() {
        return RbmkColumnType.BOILER;
    }

    @Override
    public CompoundTag getNBTForConsole() {
        CompoundTag data = new CompoundTag();
        data.putInt("water", this.feed.getFill());
        data.putInt("maxWater", this.feed.getMaxFill());
        data.putInt("steam", this.steam.getFill());
        data.putInt("maxSteam", this.steam.getMaxFill());
        data.putShort("type", (short) this.steam.getTankType().getId());
        return data;
    }

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[] { this.feed, this.steam }; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[] { this.steam }; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[] { this.feed }; }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.feed.writeToNBT(tag, "feed");
        this.steam.writeToNBT(tag, "steam");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.feed.readFromNBT(tag, "feed");
        this.steam.readFromNBT(tag, "steam");
    }

    public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }

    @Override public Component getDisplayName() { return Component.translatable("container.rbmkBoiler"); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkBoilerMenu(id, inventory, this);
    }

    @Override public int getCount() { return DATA_COUNT; }

    @Override
    public int get(int index) {
        return switch (index) {
            case 0 -> this.feed.getFill();
            case 1 -> this.feed.getMaxFill();
            case 2 -> (int) ((long) this.steam.getFill() * STEAM_SCALE / this.steam.getMaxFill());
            case 3 -> this.steam.getTankType().getId();
            case 4 -> (int) Mth.clamp(this.heat, 0D, 32_767D);
            default -> 0;
        };
    }

    /** Client-side only: {@code SimpleContainerData} owns the received values. */
    @Override public void set(int index, int value) { }

    /** Converts the scaled data slot back to millibuckets for the screen tooltip. */
    public static int steamFromScale(int scaled) {
        return (int) ((long) scaled * STEAM_CAPACITY / STEAM_SCALE);
    }
}
