package com.hbm.port.machine.icf;

import com.hbm.port.api.energy.IEnergyReceiver;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code BlockICF.TileEntityBlockICF}: stores the original component block state and the
 * controller core position, restores the component when the controller disappears or is no longer
 * assembled (checked once every 20 ticks), and forwards the energy contract of the five port cells
 * to the controller.
 *
 * <p>NBT keys follow the original names: {@code block} (registry id instead of the numeric block
 * id), {@code meta} (the component variant), {@code cX}, {@code cY}, {@code cZ}.</p>
 */
public class IcfBlockEntity extends BlockEntity implements IEnergyReceiver {
    @Nullable
    private BlockState original;
    private BlockPos core = BlockPos.ZERO;

    public IcfBlockEntity(BlockPos pos, BlockState state) {
        super(IcfRegistration.ICF_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IcfBlockEntity block) {
        block.tick();
    }

    public void setOriginal(BlockState original, BlockPos core) {
        this.original = original;
        this.core = core.immutable();
        this.setChanged();
    }

    @Nullable
    public BlockState original() {
        return this.original;
    }

    public BlockPos core() {
        return this.core;
    }

    public void clearOriginal() {
        this.original = null;
    }

    /** {@code TileEntityBlockICF.updateEntity}: check the core once every 20 ticks. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (this.level.getGameTime() % 20 != 0) return;
        if (this.original == null) return;

        if (!this.level.hasChunkAt(this.core)) return;
        BlockEntity be = this.level.getBlockEntity(this.core);
        if (!(be instanceof IcfControllerEntity controller) || !controller.assembled) this.restore();
    }

    /** {@code BlockICF.breakBlock}'s restore path. */
    public void restore() {
        if (this.level == null || this.level.isClientSide || this.original == null) return;
        BlockState state = this.original;
        this.original = null;
        this.level.setBlock(this.worldPosition, state, 3);
    }

    /// ENERGY ///

    @Override
    public long getPower() {
        IcfControllerEntity controller = this.controller();
        return controller == null ? 0L : controller.getPower();
    }

    @Override
    public void setPower(long power) {
        IcfControllerEntity controller = this.controller();
        if (controller != null) controller.setPower(power);
    }

    @Override
    public long getMaxPower() {
        if (!this.getBlockState().getValue(IcfBlock.PORT)) return 0L;
        IcfControllerEntity controller = this.controller();
        return controller == null ? 0L : controller.getMaxPower();
    }

    /** {@code TileEntityBlockICF.canConnect}: only the metadata 1 port cells accept energy. */
    @Override
    public boolean canConnect(Direction side) {
        return this.getBlockState().getValue(IcfBlock.PORT);
    }

    @Override
    public boolean isLoaded() {
        IcfControllerEntity controller = this.controller();
        return controller != null && controller.isLoaded();
    }

    @Nullable
    private IcfControllerEntity controller() {
        if (this.level == null || !this.level.hasChunkAt(this.core)) return null;
        return this.level.getBlockEntity(this.core) instanceof IcfControllerEntity controller ? controller : null;
    }

    /// NBT ///

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.core = new BlockPos(tag.getInt("cX"), tag.getInt("cY"), tag.getInt("cZ"));
        String id = tag.getString("block");
        this.original = null;
        if (!id.isEmpty()) {
            Block block = BuiltInRegistries.BLOCK.get(new ResourceLocation(id));
            if (block == IcfRegistration.ICF_LASER_COMPONENT.get()) {
                this.original = block.defaultBlockState()
                        .setValue(IcfLaserComponentBlock.VARIANT, tag.getInt("meta"));
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (this.original != null) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(this.original.getBlock());
            if (id != null) tag.putString("block", id.toString());
            tag.putInt("meta", this.original.getValue(IcfLaserComponentBlock.VARIANT));
            tag.putInt("cX", this.core.getX());
            tag.putInt("cY", this.core.getY());
            tag.putInt("cZ", this.core.getZ());
        }
    }
}
