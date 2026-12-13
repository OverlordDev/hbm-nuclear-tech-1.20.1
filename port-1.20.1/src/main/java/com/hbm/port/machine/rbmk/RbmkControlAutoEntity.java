package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code TileEntityRBMKControlAuto}: the automatic control rod maps the column
 * temperature through one of the three original interpolation functions onto a target
 * extraction between {@code levelLower} and {@code levelUpper} percent.
 *
 * <p>The original curves are copied literally, including the fact that the heat bounds are
 * sorted for the {@code below/above} early-outs but the raw {@code heatLower}/{@code heatUpper}
 * pair is used inside the interpolation. The target is {@code fauxLevel * 0.01} clamped to
 * {@code 0..1} and then driven by the inherited 0.00277/tick rod movement.</p>
 *
 * <p>Two crash-only defects of the original are not reproduced: a tag without a
 * {@code function} key leaves {@code function = null} in 1.7.10 and the next tick throws, and
 * {@code receiveControl} reduces the function index modulo the five-entry colour table instead
 * of the three-entry function table. The port keeps {@link RBMKFunction#LINEAR} when the key is
 * missing and reduces modulo the function table.</p>
 */
public class RbmkControlAutoEntity extends RbmkControlEntity implements RbmkControlReceiver, MenuProvider {
    public RBMKFunction function = RBMKFunction.LINEAR;
    public double levelLower;
    public double levelUpper;
    public double heatLower;
    public double heatUpper;

    public RbmkControlAutoEntity(BlockPos pos, BlockState state) {
        this(RbmkStage3Registration.RBMK_CONTROL_AUTO_ENTITY.get(), pos, state);
    }

    public RbmkControlAutoEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public RbmkColumnType getConsoleType() {
        return RbmkColumnType.CONTROL_AUTO;
    }

    /** {@code TileEntityRBMKControlAuto.updateEntity}: target from the column heat, then the control tick. */
    @Override
    public void tickColumn() {
        double fauxLevel = 0D;
        double lowerBound = Math.min(this.heatLower, this.heatUpper);
        double upperBound = Math.max(this.heatLower, this.heatUpper);

        if (this.heat < lowerBound) {
            fauxLevel = this.levelLower;
        } else if (this.heat > upperBound) {
            fauxLevel = this.levelUpper;
        } else {
            switch (this.function) {
                case LINEAR -> fauxLevel = (this.heat - this.heatLower)
                        * ((this.levelUpper - this.levelLower) / (this.heatUpper - this.heatLower)) + this.levelLower;
                case QUAD_UP -> fauxLevel = Math.pow((this.heat - this.heatLower) / (this.heatUpper - this.heatLower), 2)
                        * (this.levelUpper - this.levelLower) + this.levelLower;
                case QUAD_DOWN -> fauxLevel = Math.pow((this.heat - this.heatUpper) / (this.heatLower - this.heatUpper), 2)
                        * (this.levelLower - this.levelUpper) + this.levelUpper;
            }
        }

        this.targetLevel = Mth.clamp(fauxLevel * 0.01D, 0D, 1D);
        super.tickColumn();
    }

    @Override
    public void receiveControl(Player player, CompoundTag data) {
        if (data.contains("function")) {
            int index = Math.abs(data.getInt("function")) % RBMKFunction.values().length;
            this.function = RBMKFunction.values()[index];
        } else {
            this.levelLower = data.getDouble("levelLower");
            this.levelUpper = data.getDouble("levelUpper");
            this.heatLower = data.getDouble("heatLower");
            this.heatUpper = data.getDouble("heatUpper");
        }
        this.setChanged();
    }

    @Override
    public boolean hasPermission(Player player) {
        return new Vec3(this.worldPosition.getX() - player.getX(), this.worldPosition.getY() - player.getY(),
                this.worldPosition.getZ() - player.getZ()).length() < 20D;
    }

    /** The five GUI fields plus the current extraction, for the control screen. */
    @Override
    public CompoundTag settingsTag() {
        CompoundTag data = super.settingsTag();
        data.putDouble("levelLower", this.levelLower);
        data.putDouble("levelUpper", this.levelUpper);
        data.putDouble("heatLower", this.heatLower);
        data.putDouble("heatUpper", this.heatUpper);
        data.putInt("function", this.function == null ? 0 : this.function.ordinal());
        data.putBoolean("auto", true);
        return data;
    }

    @Override
    public void applySettings(CompoundTag data) {
        super.applySettings(data);
        if (data.contains("levelLower")) this.levelLower = data.getDouble("levelLower");
        if (data.contains("levelUpper")) this.levelUpper = data.getDouble("levelUpper");
        if (data.contains("heatLower")) this.heatLower = data.getDouble("heatLower");
        if (data.contains("heatUpper")) this.heatUpper = data.getDouble("heatUpper");
        if (data.contains("function")) this.function = RBMKFunction.values()[Math.abs(data.getInt("function")) % RBMKFunction.values().length];
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("levelLower", this.levelLower);
        tag.putDouble("levelUpper", this.levelUpper);
        tag.putDouble("heatLower", this.heatLower);
        tag.putDouble("heatUpper", this.heatUpper);
        if (this.function != null) tag.putInt("function", this.function.ordinal());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.levelLower = tag.getDouble("levelLower");
        this.levelUpper = tag.getDouble("levelUpper");
        this.heatLower = tag.getDouble("heatLower");
        this.heatUpper = tag.getDouble("heatUpper");
        if (tag.contains("function")) {
            int index = Mth.clamp(tag.getInt("function"), 0, RBMKFunction.values().length - 1);
            this.function = RBMKFunction.values()[index];
        } else {
            this.function = RBMKFunction.LINEAR;
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.rbmkControlAuto");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkControlMenu(id, inventory, this.worldPosition);
    }

    /** Original {@code RBMKFunction}; the GUI tooltips name them Linear/Quadratic/Inverse Quadratic. */
    public enum RBMKFunction {
        LINEAR,
        QUAD_UP,
        QUAD_DOWN
    }
}
