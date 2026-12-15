package com.hbm.port.block.legacy2;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.pyrocoker.PyroCokerRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityDiFurnace}: four slots (0 upper input,
 * 1 lower input, 2 fuel, 3 output), {@code maxFuel = 12800}, {@code processingSpeed = 400}.
 * One fuel unit is burned per processing tick; an extension above adds 3 progress instead of 1
 * without saving fuel. The fuel table is the original {@code getItemPower}: coal and charcoal 200
 * (one 1.7.10 item), coal block 2000, coal coke block 4000, lava bucket 12800 (leaves the empty
 * bucket), blaze rod 1000, blaze powder 300, lignite and lignite powder 150, coal powder 200,
 * coke 400, solid fuel 400. {@code briquette} is not registered in the port; its 200 is absent.
 *
 * <p>NBT keys are the original ones: {@code powerTime}, {@code cookTime}, {@code modes}
 * (sideFuel, sideUpper, sideLower direction ordinals, default 1 = up), {@code items} and
 * {@code name}. The lit state follows {@code MachineDiFurnace.updateBlockState}: it is only
 * refreshed when {@code !(canProcess() && progress == 0)}, so a running furnace stays lit across a
 * batch boundary.</p>
 */
public class LegacyDiFurnaceEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    public static final int MAX_FUEL = 12800;
    public static final int PROCESSING_SPEED = 400;
    private static final int[] ACCESSIBLE_SLOTS = {0, 1, 2, 3};

    private final NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
    private int progress;
    private int fuel;
    private byte sideFuel = 1;
    private byte sideUpper = 1;
    private byte sideLower = 1;
    private int canProcessFlag;
    private String customName = "";
    private static Item[] cokeBlocks;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> fuel;
                case 2 -> sideUpper;
                case 3 -> sideLower;
                case 4 -> sideFuel;
                case 5 -> canProcessFlag;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) {
            switch (index) {
                case 0 -> progress = value;
                case 1 -> fuel = value;
                case 2 -> sideUpper = (byte) value;
                case 3 -> sideLower = (byte) value;
                case 4 -> sideFuel = (byte) value;
                case 5 -> canProcessFlag = value;
            }
        }
        @Override public int getCount() { return 6; }
    };

    public LegacyDiFurnaceEntity(BlockPos pos, BlockState state) {
        super(Legacy2Registration.DIFURNACE_ENTITY.get(), pos, state);
    }

    @Override public Component getDisplayName() {
        return customName.isEmpty() ? Component.translatable("container.diFurnace") : Component.literal(customName);
    }
    public void setCustomName(String name) {
        this.customName = name == null ? "" : name;
        setChanged();
    }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new LegacyDiFurnaceMenu(id, inventory, this, data);
    }

    /** {@code getItemPower}: the original hard-coded fuel table. */
    public static int getItemPower(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        Item item = stack.getItem();
        // 1.7.10 Items.coal covered both metadata 0 (coal) and 1 (charcoal); 1.20 splits the items.
        if (item == Items.COAL || item == Items.CHARCOAL) return 200;
        if (item == Items.COAL_BLOCK) return 2000;
        if (item == Items.LAVA_BUCKET) return 12800;
        if (item == Items.BLAZE_ROD) return 1000;
        if (item == Items.BLAZE_POWDER) return 300;
        if (item == HbmPort.LIGNITE.get()) return 150;
        if (item == HbmPort.POWDER_LIGNITE.get()) return 150;
        if (item == HbmPort.POWDER_COAL.get()) return 200;
        if (item == MissingItems2Registration.item("solid_fuel")) return 400;
        if (item == PyroCokerRegistration.COKE_COAL.get() || item == PyroCokerRegistration.COKE_LIGNITE.get()
                || item == PyroCokerRegistration.COKE_PETROLEUM.get()) return 400;
        // ModBlocks.block_coke metadata variants 0..2 are three separate blocks in the port.
        if (cokeBlocks == null) {
            cokeBlocks = new Item[] {findItem("block_coke"), findItem("block_coke_lignite"), findItem("block_coke_petroleum")};
        }
        for (Item block : cokeBlocks) if (block != null && item == block) return 4000;
        return 0;
    }

    private static Item findItem(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
        return item == null || item == Items.AIR ? null : item;
    }

    public boolean hasPower() { return fuel > 0; }
    public boolean isProcessing() { return progress > 0; }
    public int getProgress() { return progress; }
    public int getFuel() { return fuel; }
    public int getSideUpper() { return sideUpper & 255; }
    public int getSideLower() { return sideLower & 255; }
    public int getSideFuel() { return sideFuel & 255; }
    public int getDiFurnaceProgressScaled(int scale) { return progress * scale / PROCESSING_SPEED; }
    public int getPowerRemainingScaled(int scale) { return fuel * scale / MAX_FUEL; }

    /** {@code ContainerDiFurnace.slotClick} right-click cycle: slot 0 upper, 1 lower, 2 fuel. */
    public void cycleSide(int slot) {
        if (slot == 0) sideUpper = (byte) ((sideUpper + 1) % 6);
        if (slot == 1) sideLower = (byte) ((sideLower + 1) % 6);
        if (slot == 2) sideFuel = (byte) ((sideFuel + 1) % 6);
        setChanged();
    }

    public boolean canProcess() {
        if (items.get(0).isEmpty() || items.get(1).isEmpty()) return false;
        if (!hasPower()) return false;
        ItemStack output = LegacyBlastRecipes.getOutput(items.get(0), items.get(1));
        if (output.isEmpty()) return false;
        ItemStack result = items.get(3);
        if (result.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(result, output)) return false;
        return result.getCount() + output.getCount() <= result.getMaxStackSize();
    }

    private void processItem() {
        ItemStack output = LegacyBlastRecipes.getOutput(items.get(0), items.get(1));
        if (output.isEmpty()) return;
        ItemStack result = items.get(3);
        if (result.isEmpty()) items.set(3, output.copy());
        else if (ItemStack.isSameItemSameTags(result, output)) result.grow(output.getCount());
        for (int i = 0; i < 2; i++) {
            ItemStack input = items.get(i);
            input.shrink(1);
            if (input.isEmpty()) items.set(i, ItemStack.EMPTY);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LegacyDiFurnaceEntity furnace) {
        furnace.tick(level, pos, state);
    }

    private void tick(Level level, BlockPos pos, BlockState state) {
        boolean extension = level.getBlockState(pos.above()).is(Legacy2Registration.MACHINE_DIFURNACE_EXTENSION.get());
        boolean markDirty = false;

        ItemStack fuelStack = items.get(2);
        int power = getItemPower(fuelStack);
        if (power > 0 && fuel <= MAX_FUEL - power) {
            fuel += power;
            if (!fuelStack.isEmpty()) {
                markDirty = true;
                ItemStack remainder = fuelStack.getCraftingRemainingItem();
                fuelStack.shrink(1);
                if (fuelStack.isEmpty()) items.set(2, remainder);
            }
        }

        if (canProcess()) {
            fuel -= 1;
            progress += extension ? 3 : 1;
            if (progress >= PROCESSING_SPEED) {
                progress -= PROCESSING_SPEED;
                processItem();
                markDirty = true;
            }
            if (fuel < 0) fuel = 0;
        } else {
            progress = 0;
        }

        if (!(canProcess() && progress == 0)) {
            boolean lit = progress > 0;
            if (state.getValue(LegacyDiFurnaceBlock.LIT) != lit) {
                level.setBlock(pos, state.setValue(LegacyDiFurnaceBlock.LIT, lit), 3);
            }
        }
        canProcessFlag = canProcess() ? 1 : 0;
        if (markDirty) setChanged();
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
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot != 3; }
    @Override public int[] getSlotsForFace(Direction side) { return ACCESSIBLE_SLOTS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        if (side == null) return canPlaceItem(slot, stack);
        int dir = side.get3DDataValue();
        if (slot == 0 && (sideUpper & 255) != dir) return false;
        if (slot == 1 && (sideLower & 255) != dir) return false;
        if (slot == 2 && (sideFuel & 255) != dir) return false;
        if (slot == 3) return false;
        return canPlaceItem(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == 3; }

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
        fuel = tag.getInt("powerTime");
        progress = tag.getShort("cookTime");
        byte[] modes = tag.getByteArray("modes");
        if (modes.length >= 3) {
            sideFuel = modes[0];
            sideUpper = modes[1];
            sideLower = modes[2];
        }
        canProcessFlag = 0;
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
        tag.putInt("powerTime", fuel);
        tag.putShort("cookTime", (short) progress);
        tag.putByteArray("modes", new byte[] {sideFuel, sideUpper, sideLower});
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
