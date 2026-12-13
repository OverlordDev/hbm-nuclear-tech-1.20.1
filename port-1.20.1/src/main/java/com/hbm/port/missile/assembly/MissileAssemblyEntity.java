package com.hbm.port.missile.assembly;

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
import net.minecraft.world.Nameable;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineMissileAssembly}. The original is a
 * single block (there is no multiblock footprint to reproduce) with six slots, no power or fluid
 * requirement, instant assembly on the GUI button and the state helpers now in
 * {@link MissileAssemblyRules}.
 *
 * <p>NBT keeps the original envelope: an {@code items} list whose compounds carry a byte
 * {@code slot}, and the optional {@code name} string. The item payload inside each compound is the
 * 1.20 item stack format because 1.7.10 numeric item ids do not exist; the container keys are
 * unchanged. The original per-tick multipart packet (used only to render the 3D preview) is not
 * ported, so the block entity has no ticker.</p>
 */
public class MissileAssemblyEntity extends BlockEntity implements WorldlyContainer, MenuProvider, Nameable {
    public static final int SLOT_CHIP = 0;
    public static final int SLOT_WARHEAD = 1;
    public static final int SLOT_FUSELAGE = 2;
    public static final int SLOT_FINS = 3;
    public static final int SLOT_THRUSTER = 4;
    public static final int SLOT_OUTPUT = 5;
    public static final int SLOT_COUNT = 6;
    /** Original {@code access = {0}}; the original also refuses insertion and extraction. */
    private static final int[] ACCESS = {SLOT_CHIP};

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    @Nullable
    private String customName;

    public MissileAssemblyEntity(BlockPos pos, BlockState state) {
        super(MissileAssemblyRegistration.ASSEMBLY_ENTITY.get(), pos, state);
    }

    public int chipState() { return MissileAssemblyRules.chipState(this); }
    public int warheadState() { return MissileAssemblyRules.warheadState(this); }
    public int fuselageState() { return MissileAssemblyRules.fuselageState(this); }
    public int stabilityState() { return MissileAssemblyRules.stabilityState(this); }
    public int thrusterState() { return MissileAssemblyRules.thrusterState(this); }
    public boolean canBuild() { return MissileAssemblyRules.canBuild(this); }

    /** Original {@code construct}; the custom {@code hbm:block.missileAssembly2} sound is not ported. */
    public void construct() {
        if (!canBuild()) return;
        ItemStack built = ItemCustomMissile.buildMissile(items.get(SLOT_CHIP), items.get(SLOT_WARHEAD),
                items.get(SLOT_FUSELAGE), items.get(SLOT_FINS), items.get(SLOT_THRUSTER));
        items.set(SLOT_OUTPUT, built);
        if (stabilityState() == 1) items.set(SLOT_FINS, ItemStack.EMPTY);
        items.set(SLOT_CHIP, ItemStack.EMPTY);
        items.set(SLOT_WARHEAD, ItemStack.EMPTY);
        items.set(SLOT_FUSELAGE, ItemStack.EMPTY);
        items.set(SLOT_THRUSTER, ItemStack.EMPTY);
        setChanged();
    }

    @Override public Component getName() {
        return this.customName != null && !this.customName.isEmpty()
                ? Component.literal(this.customName) : Component.translatable("container.missileAssembly");
    }

    @Override public Component getDisplayName() {
        return getName();
    }

    @Override @Nullable public Component getCustomName() {
        return this.customName == null || this.customName.isEmpty() ? null : Component.literal(this.customName);
    }

    public void setCustomName(@Nullable Component name) {
        this.customName = name == null ? null : name.getString();
        setChanged();
    }

    /** Original {@code setCustomName(String)}. */
    public void setCustomName(String name) {
        this.customName = name;
        setChanged();
    }

    public boolean hasCustomName() {
        return this.customName != null && !this.customName.isEmpty();
    }

    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MissileAssemblyMenu(id, inventory, this);
    }

    @Override public int getContainerSize() { return SLOT_COUNT; }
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

    /** Original {@code isItemValidForSlot}: always false, so automation can neither insert nor extract. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

    @Override public int[] getSlotsForFace(Direction side) { return ACCESS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot");
            if (slot >= 0 && slot < SLOT_COUNT) items.set(slot, ItemStack.of(entry));
        }
        this.customName = tag.contains("name") ? tag.getString("name") : null;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (items.get(i).isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("slot", (byte) i);
            items.get(i).save(entry);
            list.add(entry);
        }
        tag.put("items", list);
        if (this.customName != null) tag.putString("name", this.customName);
    }
}
