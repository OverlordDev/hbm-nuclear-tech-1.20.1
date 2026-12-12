package com.hbm.port.machine.pwr;

import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.fluid.IFluidProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code BlockPWR.TileEntityBlockPWR}: the assembled shell cell. It stores the block that
 * was replaced ({@code block}) and the controller position ({@code cX/cY/cZ}), and delegates the
 * fluid and item networks to the controller when it is a port cell.
 *
 * <p>The original checked every 20 ticks whether the controller still exists and is assembled;
 * if not, the shell broke itself and restored the original block. The same check runs here, but
 * it skips the tick when the controller's chunk is not loaded so a shell never restores itself
 * because its core is merely outside the loaded area.</p>
 */
public class PwrShellEntity extends BlockEntity implements WorldlyContainer, IFluidProxy {
    @Nullable private Block originalBlock;
    @Nullable private BlockPos corePos;
    private int checkTimer = 20;
    private boolean loaded = true;

    public PwrShellEntity(BlockPos pos, BlockState state) {
        super(PwrRegistration.PWR_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PwrShellEntity shell) {
        shell.tick();
    }

    /** {@code TileEntityBlockPWR.updateEntity}. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (--this.checkTimer > 0) return;
        this.checkTimer = 20;
        if (this.corePos == null || !this.level.hasChunkAt(this.corePos)) return;
        BlockEntity core = this.level.getBlockEntity(this.corePos);
        if (!(core instanceof PwrControllerEntity controller) || !controller.assembled) {
            PwrShellBlock.restore(this.level, this.worldPosition);
        }
    }

    @Nullable public Block getOriginalBlock() { return this.originalBlock; }
    public void setOriginalBlock(@Nullable Block block) { this.originalBlock = block; }
    @Nullable public BlockPos getCorePos() { return this.corePos; }
    public void setCorePos(@Nullable BlockPos pos) { this.corePos = pos == null ? null : pos.immutable(); }

    private boolean isPort() {
        return this.getBlockState().hasProperty(PwrShellBlock.PORT)
                && this.getBlockState().getValue(PwrShellBlock.PORT);
    }

    @Nullable private PwrControllerEntity controller() {
        if (this.level == null || this.corePos == null || !this.level.hasChunkAt(this.corePos)) return null;
        return this.level.getBlockEntity(this.corePos) instanceof PwrControllerEntity controller ? controller : null;
    }

    /** {@code TileEntityBlockPWR.getCore}; only port cells participate in the networks. */
    @Override
    @Nullable
    public IFluidUser getFluidCore() {
        return this.isPort() ? this.controller() : null;
    }

    /// INVENTORY PROXY, original meta 1 only ///

    @Override public int getContainerSize() {
        PwrControllerEntity controller = this.isPort() ? this.controller() : null;
        return controller == null ? 0 : controller.getContainerSize();
    }

    @Override public boolean isEmpty() {
        PwrControllerEntity controller = this.isPort() ? this.controller() : null;
        return controller == null || controller.isEmpty();
    }

    @Override public ItemStack getItem(int slot) {
        PwrControllerEntity controller = this.isPort() ? this.controller() : null;
        return controller == null ? ItemStack.EMPTY : controller.getItem(slot);
    }

    @Override public ItemStack removeItem(int slot, int count) {
        PwrControllerEntity controller = this.isPort() ? this.controller() : null;
        return controller == null ? ItemStack.EMPTY : controller.removeItem(slot, count);
    }

    @Override public ItemStack removeItemNoUpdate(int slot) {
        PwrControllerEntity controller = this.isPort() ? this.controller() : null;
        return controller == null ? ItemStack.EMPTY : controller.removeItemNoUpdate(slot);
    }

    @Override public void setItem(int slot, ItemStack stack) {
        PwrControllerEntity controller = this.isPort() ? this.controller() : null;
        if (controller != null) controller.setItem(slot, stack);
    }

    @Override public int getMaxStackSize() {
        PwrControllerEntity controller = this.isPort() ? this.controller() : null;
        return controller == null ? 0 : controller.getMaxStackSize();
    }

    @Override public boolean stillValid(Player player) {
        PwrControllerEntity controller = this.isPort() ? this.controller() : null;
        return controller != null && controller.stillValid(player);
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        PwrControllerEntity controller = this.isPort() ? this.controller() : null;
        return controller != null && controller.canPlaceItem(slot, stack);
    }

    @Override public void clearContent() {
        PwrControllerEntity controller = this.isPort() ? this.controller() : null;
        if (controller != null) controller.clearContent();
    }

    @Override public int[] getSlotsForFace(Direction side) {
        PwrControllerEntity controller = this.isPort() ? this.controller() : null;
        return controller == null ? new int[0] : controller.getSlotsForFace(side);
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        PwrControllerEntity controller = this.isPort() ? this.controller() : null;
        return controller != null && controller.canPlaceItemThroughFace(slot, stack, side);
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        PwrControllerEntity controller = this.isPort() ? this.controller() : null;
        return controller != null && controller.canTakeItemThroughFace(slot, stack, side);
    }

    /// FLUID NODE LIFECYCLE ///

    public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        String id = tag.getString("block");
        this.originalBlock = id.isEmpty() ? null : BuiltInRegistries.BLOCK.get(new ResourceLocation(id));
        if (this.originalBlock == Blocks.AIR) this.originalBlock = null;
        if (tag.contains("cX")) this.corePos = new BlockPos(tag.getInt("cX"), tag.getInt("cY"), tag.getInt("cZ"));
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (this.originalBlock != null) {
            tag.putString("block", BuiltInRegistries.BLOCK.getKey(this.originalBlock).toString());
            if (this.corePos != null) {
                tag.putInt("cX", this.corePos.getX());
                tag.putInt("cY", this.corePos.getY());
                tag.putInt("cZ", this.corePos.getZ());
            }
        }
    }

    /** Convenience for the shell's own container checks; kept to mirror the original delegation. */
    @Nullable public Container inventoryCore() {
        return this.isPort() ? this.controller() : null;
    }
}
