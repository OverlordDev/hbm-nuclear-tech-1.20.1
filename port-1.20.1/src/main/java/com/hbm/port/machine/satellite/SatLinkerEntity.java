package com.hbm.port.machine.satellite;

import com.hbm.port.api.rtty.ROR;
import com.hbm.port.block.signals.RadioEndpoint;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineSatLinker}.
 *
 * <p>Three chip slots: slot 0 copies its frequency into slot 1 every tick, slot 2 receives a new
 * random frequency in {@code 0..9,999,999} if that frequency is still free in the orbit registry,
 * exactly the original {@code updateEntity}. The RTTY {@code freq}/{@code setfreq} functions of
 * {@code IRORValueProvider} have no ported radio system and are omitted.</p>
 */
public class SatLinkerEntity extends BlockEntity implements WorldlyContainer, MenuProvider, RadioEndpoint.Provider, RadioEndpoint.Interactive {
    /** {@code TileEntityMachineSatLinker.SAT_ID_RANGE}. */
    public static final int SAT_ID_RANGE = SatelliteRegistry.SAT_ID_RANGE;
    public static final int SLOT_COUNT = 3;
    public static final int SLOT_SOURCE = 0;
    public static final int SLOT_TARGET = 1;
    public static final int SLOT_RANDOM = 2;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private boolean loaded = true;

    public SatLinkerEntity(BlockPos pos, BlockState state) {
        super(SatelliteRegistration.SAT_LINKER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SatLinkerEntity linker) {
        linker.tick();
    }

    /** {@code updateEntity}. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        ItemStack source = this.items.get(SLOT_SOURCE);
        ItemStack target = this.items.get(SLOT_TARGET);
        if (source.getItem() instanceof SatChip && target.getItem() instanceof SatChip) {
            SatChip.setFrequency(target, SatChip.frequency(source));
        }

        ItemStack random = this.items.get(SLOT_RANDOM);
        if (random.getItem() instanceof SatChip) {
            SatelliteSavedData data = SatelliteSavedData.get(this.level);
            int id = this.level.getRandom().nextInt(SAT_ID_RANGE);
            if (!data.isFreqTaken(id)) SatChip.setFrequency(random, id);
        }
    }

    /** Original RoR values/functions: {@code VAL:freq} and {@code FUN:setfreq} on slot 0. */
    public String[] getFunctionInfo() {
        return new String[]{"VAL:freq", "FUN:setfreq!freq"};
    }

    @Override
    public String provideRORValue(String name) {
        if (("VAL:freq").equals(name)) return Integer.toString(SatChip.frequency(this.items.get(SLOT_SOURCE)));
        return null;
    }

    @Override
    public void runRORFunction(String name, String[] params) {
        if (("FUN:setfreq").equals(name) && params.length == 1) {
            SatChip.setFrequency(this.items.get(SLOT_SOURCE), ROR.parseInt(params[0], 1, SAT_ID_RANGE));
        }
    }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.sat_linker"); }

    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new SatLinkerMenu(id, inventory, this);
    }

    @Override public int getContainerSize() { return this.items.size(); }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    @Override public boolean stillValid(Player player) { return net.minecraft.world.Container.stillValidBlockEntity(this, player); }

    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return stack.getItem() instanceof SatChip; }

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_TARGET}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
    }

    @Override public void onChunkUnloaded() { this.loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { this.loaded = false; super.setRemoved(); }
    @Override public void reviveCaps() { super.reviveCaps(); this.loaded = true; }
}
