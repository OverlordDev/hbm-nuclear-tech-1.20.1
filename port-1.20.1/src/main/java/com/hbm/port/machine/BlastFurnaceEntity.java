package com.hbm.port.machine;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.BlastFurnaceFluidHandler;
import com.hbm.port.fluid.HbmFluidTank;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

public class BlastFurnaceEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IFluidCopiable{
    private final NonNullList<ItemStack> items = NonNullList.withSize(5, ItemStack.EMPTY);
    private final BlastFurnaceProcess process = new BlastFurnaceProcess();
    private LazyOptional<IItemHandlerModifiable>[] itemHandlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);
    private LazyOptional<IFluidHandler> fluidHandler = LazyOptional.of(() -> new BlastFurnaceFluidHandler(process, this::setChanged));
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) { return switch (index) {
            case 0 -> process.fuel() / 2; case 1 -> Math.round(process.progress() * 10000);
            case 2 -> Math.round(process.speed() * 100); case 3 -> process.air(); case 4 -> process.flue(); default -> 0;
        }; }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 5; }
    };

    public BlastFurnaceEntity(BlockPos pos, BlockState state) { super(HbmPort.BLAST_FURNACE_ENTITY.get(), pos, state); }
    public static void serverTick(Level level, BlockPos pos, BlockState state, BlastFurnaceEntity entity) {
        // shortcut: flue overflow pollution awaits the original pollution system; connect it when that system is ported.
        entity.process.tick(level, entity, false);
        entity.setChanged();
    }
    @Override public Component getDisplayName() { return Component.translatable("container.hbm.blast_furnace"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new BlastFurnaceMenu(id, inventory, this, data); }
    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize()); setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == 0 ? BlastFurnaceProcess.fuelValue(stack) > 0 : slot == 1 || slot == 2; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{1, 2, 0, 3, 4}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot >= 3; }
    @Override public void load(CompoundTag tag) { super.load(tag); ContainerHelper.loadAllItems(tag, items); process.load(tag.getCompound("Process")); }
    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); ContainerHelper.saveAllItems(tag, items); tag.put("Process", process.save()); }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && capability == ForgeCapabilities.FLUID_HANDLER) return fluidHandler.cast();
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER)
            return itemHandlers[side == Direction.UP ? 0 : side == Direction.DOWN ? 1 : 2].cast();
        return super.getCapability(capability, side);
    }
    @Override public void reviveCaps() {
        super.reviveCaps(); itemHandlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);
        fluidHandler = LazyOptional.of(() -> new BlastFurnaceFluidHandler(process, this::setChanged));
    }
    @Override public void invalidateCaps() {
        super.invalidateCaps(); fluidHandler.invalidate(); for (LazyOptional<IItemHandlerModifiable> handler : itemHandlers) handler.invalidate();
    }

    /// FLUID NETWORK ///
    public HbmFluidTank airTank() { return process.airTank(); }
    public HbmFluidTank flueTank() { return process.flueTank(); }
    @Override public HbmFluidTank[] getAllTanks() { return process.tanks(); }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[] {process.airTank()}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[] {process.flueTank()}; }
    /** TileEntityMachineBlastFurnace.getProviderSpeed: flue fill ratio, never below 8 mB/t. */
    @Override public long getProviderSpeed(HbmFluid type, int pressure) {
        HbmFluidTank flue = process.flueTank();
        return Math.max(flue.getFill() * 50L / flue.getMaxFill(), 8L);
    }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }
}
