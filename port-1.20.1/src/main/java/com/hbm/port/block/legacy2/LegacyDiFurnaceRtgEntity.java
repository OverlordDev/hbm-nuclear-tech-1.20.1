package com.hbm.port.block.legacy2;

import com.hbm.port.machine.slopperradiolysis.RtgPelletItem;
import com.hbm.port.machine.slopperradiolysis.RtgPellets;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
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
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityDiFurnaceRTG}: nine slots (0 upper input,
 * 1 lower input, 2 output, 3..8 RTG pellets), {@code timeRequired = 1200}. Every call to
 * {@code hasPower()} runs {@code RTGUtil.updateRTGs} over slots 3..8, summing the port's
 * {@link RtgPelletItem} heat and decaying those pellets, and requires at least 15 heat; the sum is
 * the per-tick progress speed. The literal call order of {@code updateEntity} is kept, so the
 * pellets decay as often per tick as they did in the original.
 *
 * <p>NBT keys are the original ones: {@code progress} short, {@code speed} short, {@code modes}
 * byte pair (sideUpper, sideLower, default 1 = up), {@code items} and {@code name}. Output is slot
 * 2; slot 1 accepts only from {@code sideUpper}, slot 0 only from {@code sideLower}; pellets
 * cannot be inserted into slots 0..2, and slots 3..8 cannot be extracted while they hold a
 * (non-depleted) pellet. Stack limit 64.</p>
 */
public class LegacyDiFurnaceRtgEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    public static final short TIME_REQUIRED = 1200;
    public static final int MIN_HEAT = 15;
    private static final int[] RTG_SLOTS = {3, 4, 5, 6, 7, 8};
    private static final int[] ACCESSIBLE_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};

    private final NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);
    private short progress;
    private short processSpeed;
    private String customName = "";
    private byte sideUpper = 1;
    private byte sideLower = 1;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> processSpeed;
                case 2 -> sideUpper;
                case 3 -> sideLower;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) {
            switch (index) {
                case 0 -> progress = (short) value;
                case 1 -> processSpeed = (short) value;
                case 2 -> sideUpper = (byte) value;
                case 3 -> sideLower = (byte) value;
            }
        }
        @Override public int getCount() { return 4; }
    };

    public LegacyDiFurnaceRtgEntity(BlockPos pos, BlockState state) {
        super(Legacy2Registration.DIFURNACE_RTG_ENTITY.get(), pos, state);
    }

    @Override public Component getDisplayName() {
        return customName.isEmpty() ? Component.translatable("container.diFurnaceRTG") : Component.literal(customName);
    }
    public void setCustomName(String name) {
        this.customName = name == null ? "" : name;
        setChanged();
    }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new LegacyDiFurnaceRtgMenu(id, inventory, this, data);
    }

    /** {@code hasPower}: updates the pellet decay and stores the summed heat speed. */
    public boolean hasPower() {
        processSpeed = (short) RtgPellets.updateRtgs(items, RTG_SLOTS);
        return processSpeed >= MIN_HEAT;
    }

    public int getPower() { return processSpeed; }
    public boolean isProcessing() { return progress > 0; }
    public int getProgress() { return progress; }
    public int getProcessSpeed() { return processSpeed; }
    public int getSideUpper() { return sideUpper & 255; }
    public int getSideLower() { return sideLower & 255; }
    public int getDiFurnaceProgressScaled(int scale) { return progress * scale / TIME_REQUIRED; }

    public void cycleSide(int slot) {
        if (slot == 0) sideUpper = (byte) ((sideUpper + 1) % 6);
        if (slot == 1) sideLower = (byte) ((sideLower + 1) % 6);
        setChanged();
    }

    public boolean canProcess() {
        if ((items.get(0).isEmpty() || items.get(1).isEmpty()) && !hasPower()) return false;
        ItemStack recipeResult = LegacyBlastRecipes.getOutput(items.get(0), items.get(1));
        if (recipeResult.isEmpty()) return false;
        ItemStack output = items.get(2);
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItem(output, recipeResult)) return false;
        if (output.getCount() + recipeResult.getCount() > getInventoryStackLimit()) return false;
        if (output.getCount() < getInventoryStackLimit() && output.getCount() < output.getMaxStackSize()) return true;
        return output.getCount() < recipeResult.getMaxStackSize();
    }

    private void processItem() {
        if (!canProcess()) return;
        ItemStack recipeOut = LegacyBlastRecipes.getOutput(items.get(0), items.get(1));
        if (recipeOut.isEmpty()) return;
        ItemStack output = items.get(2);
        if (output.isEmpty()) items.set(2, recipeOut.copy());
        else if (ItemStack.isSameItem(output, recipeOut)) output.grow(recipeOut.getCount());
        for (int i = 0; i < 2; i++) {
            ItemStack input = items.get(i);
            if (input.isEmpty()) continue;
            input.shrink(1);
            if (input.isEmpty()) items.set(i, ItemStack.EMPTY);
        }
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LegacyDiFurnaceRtgEntity furnace) {
        if (level.isClientSide) return;
        if (furnace.canProcess() && furnace.hasPower()) {
            furnace.progress += furnace.processSpeed;
            if (furnace.progress >= TIME_REQUIRED) {
                furnace.processItem();
                furnace.progress = 0;
            }
        } else {
            furnace.progress = 0;
        }
        boolean lit = furnace.isProcessing() || (furnace.canProcess() && furnace.hasPower());
        if (state.getValue(LegacyDiFurnaceRtgBlock.LIT) != lit) {
            level.setBlock(pos, state.setValue(LegacyDiFurnaceRtgBlock.LIT, lit), 3);
        }
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(items, slot, count);
        if (!result.isEmpty()) setChanged();
        return result;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (!stack.isEmpty() && stack.getCount() > getInventoryStackLimit()) stack.setCount(getInventoryStackLimit());
        setChanged();
    }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }
    public int getInventoryStackLimit() { return 64; }

    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (slot == 2) return false;
        if (stack.getItem() instanceof RtgPelletItem) return slot > 2;
        return !(stack.getItem() instanceof RtgPelletItem);
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return isItemValidForSlot(slot, stack); }

    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        if (slot == 0 && (sideUpper & 255) != side) return false;
        if (slot == 1 && (sideLower & 255) != side) return false;
        return isItemValidForSlot(slot, stack);
    }

    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        if (slot > 2) return !(stack.getItem() instanceof RtgPelletItem);
        return slot == 2;
    }

    @Override public int[] getSlotsForFace(Direction side) { return ACCESSIBLE_SLOTS; }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        if (side == null) return canPlaceItem(slot, stack);
        return canInsertItem(slot, stack, side.get3DDataValue());
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canExtractItem(slot, stack, side.get3DDataValue());
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot") & 255;
            if (slot < items.size()) items.set(slot, ItemStack.of(entry));
        }
        customName = tag.getString("name");
        progress = tag.getShort("progress");
        processSpeed = tag.getShort("speed");
        byte[] modes = tag.getByteArray("modes");
        if (modes.length >= 2) {
            sideUpper = modes[0];
            sideLower = modes[1];
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).isEmpty()) continue;
            CompoundTag entry = items.get(i).save(new CompoundTag());
            entry.putByte("slot", (byte) i);
            list.add(entry);
        }
        tag.put("items", list);
        if (!customName.isEmpty()) tag.putString("name", customName);
        tag.putShort("progress", progress);
        tag.putShort("speed", processSpeed);
        tag.putByteArray("modes", new byte[] {sideUpper, sideLower});
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            return handlers[side.get3DDataValue()].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        handlers = SidedInvWrapper.create(this, Direction.values());
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate();
    }
}
