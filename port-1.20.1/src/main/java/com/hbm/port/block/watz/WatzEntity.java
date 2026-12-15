package com.hbm.port.block.watz;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.radiation.RadiationData;
import com.hbm.port.sound.HbmSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

public final class WatzEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IFluidCopiable{
    static final int CAPACITY = 64_000;
    static final int SLOTS = 24;
    private static final int[] INDICES = IntStream.range(0, SLOTS).toArray();
    private static final HbmFluid[] FLUIDS = {HbmFluids.COOLANT, HbmFluids.COOLANT_HOT, HbmFluids.WATZ};
    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final NonNullList<ItemStack> locks = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    final HbmFluidTank[] tanks = {new HbmFluidTank(FLUIDS[0], CAPACITY), new HbmFluidTank(FLUIDS[1], CAPACITY), new HbmFluidTank(FLUIDS[2], CAPACITY)};
    private final HbmFluidTank[] receiving = {tanks[0]}, sending = {tanks[1], tanks[2]};
    int heat, displayHeat;
    double baseFlux, reactionFlux;
    boolean on, locked;
    int[] display = {0, 0, 0, CAPACITY};

    WatzEntity(BlockPos pos, BlockState state) { super(WatzRegistration.CORE.get(), pos, state); }

    static void tick(Level level, BlockPos pos, BlockState state, WatzEntity top) {
        if (level.getBlockEntity(pos.above(3)) instanceof WatzEntity) return;
        boolean powered = level.getBlockState(pos.above(3)).is(WatzRegistration.PUMP.get()) && level.getSignal(pos.above(5), Direction.DOWN) > 0;
        List<WatzEntity> segments = new ArrayList<>();
        for (BlockPos p = pos; level.getBlockEntity(p) instanceof WatzEntity segment; p = p.below(3)) segments.add(segment);
        // Keep overflow until redistribution. HbmFluidTank.setFill clamps immediately.
        int[] shared = {0, 0, 0, segments.size() * CAPACITY};
        for (WatzEntity segment : segments) {
            for (int i = 0; i < 3; i++) shared[i] += segment.tanks[i].getFill();
        }
        for (int i = segments.size() - 1; i >= 0; i--) segments.get(i).cool(shared);
        WatzEntity above = null;
        for (WatzEntity segment : segments) {
            segment.react(above, shared, powered);
            above = segment;
        }
        int[] snapshot = shared.clone();
        for (int i = segments.size() - 1; i >= 0; i--) {
            WatzEntity segment = segments.get(i);
            segment.display = snapshot;
            segment.displayHeat = segment.heat;
            segment.heat *= .99;
            for (int j = 0; j < 3; j++) {
                int fill = Math.min(CAPACITY, shared[j]);
                segment.tanks[j].setFill(fill);
                shared[j] -= fill;
            }
            segment.setChanged();
        }
        if (shared[2] > 0) top.disassemble();
    }

    void cool(int[] shared) {
        int cycles = Math.min((int) (heat * .2 / 300), Math.min(shared[0], shared[3] - shared[1]));
        heat -= cycles * 300;
        shared[0] -= cycles;
        shared[1] += cycles;
    }

    private static boolean fresh(ItemStack stack) { return stack.getItem() instanceof WatzPellet fuel && !fuel.depleted; }

    void react(WatzEntity above, int[] shared, boolean powered) {
        on = powered;
        baseFlux = 0;
        if (powered) {
            for (ItemStack stack : items) if (fresh(stack)) baseFlux += ((WatzPellet) stack.getItem()).type.passive;
        }
        double input = baseFlux + reactionFlux;
        reactionFlux = 0;
        if (powered) {
            double addedHeat = 0;
            // Burn before absorption. Both passes see the same input and pre-reaction heat.
            for (int pass = 0; pass < 2; pass++) {
                for (ItemStack stack : items) {
                    if (!fresh(stack)) continue;
                    WatzPellet.Type type = ((WatzPellet) stack.getItem()).type;
                    if ((type.emission == 0) != (pass == 1)) continue;
                    double rate = type.rate(input, heat);
                    double remaining = WatzPellet.remaining(stack) - rate;
                    stack.getOrCreateTag().putDouble("yield", remaining);
                    shared[2] += (int) Math.round(type.mud * rate);
                    if (pass == 0) reactionFlux += rate;
                    addedHeat += pass == 0 ? type.emission * rate : rate;
                }
            }
            heat += addedHeat;
        }
        for (int i : INDICES) {
            ItemStack bottom = items.get(i);
            if (fresh(bottom) && WatzPellet.remaining(bottom) <= 0) {
                bottom = new ItemStack(((WatzPellet) bottom.getItem()).type.spent.get());
                items.set(i, bottom);
            }
            if (above == null) continue;
            ItemStack top = above.items.get(i);
            if (bottom.isEmpty() || (fresh(bottom) && top.getItem() instanceof WatzPellet pellet && pellet.depleted)) {
                items.set(i, top);
                above.items.set(i, bottom);
            }
        }
    }

    private void disassemble() {
        BlockPos p = worldPosition;
        for (BlockPos cell : BlockPos.betweenClosed(p.offset(-3, 3, -3), p.offset(3, 5, 3))) level.removeBlock(cell, false);
        Block mud = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", "mud_block"));
        BlockState residue = (mud == null ? Blocks.AIR : mud).defaultBlockState();
        for (int y = 0; y < 3; y++) level.setBlockAndUpdate(p.above(y), residue);
        for (BlockPos d : WatzBlock.CELLS) {
            if (d.getY() != 0 || d.equals(BlockPos.ZERO)) continue;
            BlockState block = WatzStructure.component(d);
            int min = block.is(WatzRegistration.END.get()) ? 1 : 0;
            int height = min + level.random.nextInt(3 - min);
            for (int y = 0; y < 3; y++) level.setBlockAndUpdate(p.offset(d).above(y), y <= height ? block : residue);
        }
        RadiationData.increment(level, p.getX(), p.getY() + 1, p.getZ(), 1000F);
        HbmSounds.play(level, p.getX() + .5, p.getY() + 2, p.getZ() + .5, "block.rbmk_explosion", 50, 1);
    }

    void toggleLock() {
        locked = !locked;
        for (int i : INDICES) locks.set(i, locked ? items.get(i).copy() : ItemStack.EMPTY);
        setChanged();
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        locks.clear();
        ContainerHelper.loadAllItems(tag, items);
        ListTag list = tag.getList("locks", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag lock = list.getCompound(i);
            int index = lock.getByte("slot");
            if (index >= 0 && index < SLOTS) locks.set(index, ItemStack.of(lock));
        }
        for (int i = 0; i < 3; i++) {
            tanks[i].readFromNBT(tag, "t" + i);
            tanks[i].setTankType(FLUIDS[i]);
            tanks[i].changeTankSize(CAPACITY);
        }
        heat = tag.getInt("heat");
        baseFlux = tag.getDouble("lastFluxB");
        reactionFlux = tag.getDouble("lastFluxR");
        locked = tag.getBoolean("isLocked");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        ListTag list = new ListTag();
        for (int i : INDICES) {
            if (locks.get(i).isEmpty()) continue;
            CompoundTag lock = locks.get(i).save(new CompoundTag());
            lock.putByte("slot", (byte) i);
            list.add(lock);
        }
        tag.put("locks", list);
        for (int i = 0; i < 3; i++) tanks[i].writeToNBT(tag, "t" + i);
        tag.putInt("heat", heat);
        tag.putDouble("lastFluxB", baseFlux);
        tag.putDouble("lastFluxR", reactionFlux);
        tag.putBoolean("isLocked", locked);
    }

    @Override public HbmFluidTank[] getAllTanks() { return tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return sending; }
    @Override public HbmFluidTank[] getReceivingTanks() { return receiving; }
    @Override public boolean isLoaded() { return !isRemoved() && level != null && level.hasChunkAt(worldPosition); }
    @Override public boolean canConnect(HbmFluid fluid, Direction side) {
        return (side == Direction.UP || side == Direction.DOWN) && (fluid == FLUIDS[0] || fluid == FLUIDS[1] || fluid == FLUIDS[2]);
    }
    @Override public Component getDisplayName() { return Component.translatable("block.hbm.watz"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new WatzMenu(id, inventory, this); }
    @Override public int getContainerSize() { return SLOTS; }
    @Override public int getMaxStackSize() { return 1; }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int index) { return items.get(index); }
    @Override public ItemStack removeItem(int index, int count) { ItemStack stack = ContainerHelper.removeItem(items, index, count); setChanged(); return stack; }
    @Override public ItemStack removeItemNoUpdate(int index) { return ContainerHelper.takeItem(items, index); }
    @Override public void setItem(int index, ItemStack stack) {
        if (stack.getCount() > 1) stack.setCount(1);
        items.set(index, stack);
        setChanged();
    }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }
    @Override public int[] getSlotsForFace(Direction side) { return INDICES.clone(); }
    @Override public boolean canPlaceItem(int index, ItemStack stack) { return fresh(stack) && (!locked || locks.get(index).is(stack.getItem())); }
    @Override public boolean canPlaceItemThroughFace(int i, ItemStack stack, Direction side) { return canPlaceItem(i, stack); }
    @Override public boolean canTakeItemThroughFace(int i, ItemStack stack, Direction side) { return !fresh(stack); }
}
