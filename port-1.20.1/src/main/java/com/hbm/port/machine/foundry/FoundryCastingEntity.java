package com.hbm.port.machine.foundry;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code TileEntityFoundryBase} and {@code TileEntityFoundryCastingBase}: one material at
 * a time, a capacity dictated by the installed mold, the original 100/200 tick cooling timer and
 * two slots (mold, output).
 */
public abstract class FoundryCastingEntity extends BlockEntity implements WorldlyContainer, FoundryAcceptor {
    public MoltenMaterial type;
    public int amount;
    public int cooloff = 100;
    protected final NonNullList<ItemStack> slots;
    private LazyOptional<IItemHandlerModifiable>[] itemHandlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);

    protected FoundryCastingEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state, int slotCount) {
        super(type, pos, state);
        this.slots = NonNullList.withSize(slotCount, ItemStack.EMPTY);
    }

    public abstract int getMoldSize();

    public static void serverTick(Level level, BlockPos pos, BlockState state, FoundryCastingEntity entity) {
        entity.tickServer();
    }

    public void tickServer() {
        if (amount > getCapacity()) amount = getCapacity();
        if (amount == 0) type = null;

        ItemMold.Mold mold = getInstalledMold();
        if (mold != null && amount == getCapacity() && slots.get(1).isEmpty()) {
            cooloff--;
            if (cooloff <= 0) {
                amount = 0;
                ItemStack out = mold.getOutput(type);
                if (!out.isEmpty()) slots.set(1, out.copy());
                cooloff = 200;
                setChanged();
            }
        } else {
            cooloff = 200;
        }
    }

    @Nullable public ItemMold.Mold getInstalledMold() {
        ItemStack stack = slots.get(0);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemMold)) return null;
        ItemMold.Mold mold = ItemMold.getMold(stack);
        return mold.size == getMoldSize() ? mold : null;
    }

    public int getCapacity() {
        ItemMold.Mold mold = getInstalledMold();
        return mold == null ? 0 : mold.getCost();
    }

    @Override public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MoltenStack stack) {
        return standardCheck(stack);
    }

    @Override public MoltenStack flow(Level level, BlockPos pos, Direction side, MoltenStack stack) {
        return standardAdd(stack);
    }

    @Override public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        return side == Direction.UP && standardCheck(stack);
    }

    @Override public MoltenStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        return standardAdd(stack);
    }

    public boolean standardCheck(MoltenStack stack) {
        if (type != null && type != stack.material && amount > 0) return false;
        if (amount >= getCapacity()) return false;
        if (!slots.get(1).isEmpty()) return false;
        ItemMold.Mold mold = getInstalledMold();
        return mold != null && !mold.getOutput(stack.material).isEmpty();
    }

    public MoltenStack standardAdd(MoltenStack stack) {
        type = stack.material;
        if (stack.amount + amount <= getCapacity()) {
            amount += stack.amount;
            setChanged();
            return null;
        }
        int required = getCapacity() - amount;
        amount = getCapacity();
        setChanged();
        stack.amount -= required;
        return stack;
    }

    public void setMolten(MoltenMaterial material, int amount) {
        this.type = material;
        this.amount = amount;
        setChanged();
    }

    /// INVENTORY ///
    @Override public int getContainerSize() { return slots.size(); }
    @Override public boolean isEmpty() { return slots.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return slots.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(slots, slot, count);
        if (!result.isEmpty()) setChanged();
        return result;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(slots, slot); }
    @Override public void setItem(int slot, ItemStack stack) {
        slots.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }
    @Override public boolean stillValid(net.minecraft.world.entity.player.Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { slots.clear(); setChanged(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{1}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == 1; }

    /// NBT ///
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        type = MoltenMaterials.byId(tag.getInt("type"));
        amount = tag.getInt("amount");
        cooloff = Math.max(tag.getInt("cooloff"), 0);
        slots.clear();
        ListTag list = tag.getList("items", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot");
            if (slot >= 0 && slot < slots.size()) slots.set(slot, ItemStack.of(entry));
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("type", type == null ? -1 : type.id());
        tag.putInt("amount", amount);
        tag.putInt("cooloff", cooloff);
        ListTag list = new ListTag();
        for (int i = 0; i < slots.size(); i++) {
            ItemStack stack = slots.get(i);
            if (stack.isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("slot", (byte) i);
            stack.save(entry);
            list.add(entry);
        }
        tag.put("items", list);
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    /// CAPABILITIES ///
    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            return itemHandlers[side == Direction.UP ? 0 : side == Direction.DOWN ? 1 : 2].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        itemHandlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : itemHandlers) handler.invalidate();
    }
}
