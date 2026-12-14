package com.hbm.port.block.reactorleft;

import com.hbm.port.machine.slopperradiolysis.RtgPelletItem;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

public class RtgFurnaceEntity extends BlockEntity implements WorldlyContainer, MenuProvider, ContainerData {
    public static final int SPEED = 1000;
    private final NonNullList<ItemStack> items = NonNullList.withSize(5, ItemStack.EMPTY);
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);
    private int progress;
    private String name = "";

    public RtgFurnaceEntity(BlockPos pos, BlockState state) { super(ReactorLeftRegistration.FURNACE_ENTITY.get(), pos, state); }
    public void setName(String name) { this.name = name; setChanged(); }
    @Override public Component getDisplayName() { return name.isEmpty() ? Component.translatable("container.rtgFurnace") : Component.literal(name); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) { return new RtgFurnaceMenu(id, inv, this, this); }
    @Override public int getCount() { return 1; }
    @Override public int get(int index) { return progress; }
    @Override public void set(int index, int value) { progress = value; }

    private ItemStack result() {
        if (items.get(0).isEmpty()) return ItemStack.EMPTY;
        ItemStack result = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, this, level)
                .map(recipe -> recipe.assemble(this, level.registryAccess())).orElse(ItemStack.EMPTY);
        ItemStack output = items.get(4);
        if (output.isEmpty() || ItemStack.isSameItem(output, result) && output.getCount() < output.getMaxStackSize()) return result;
        return ItemStack.EMPTY;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RtgFurnaceEntity furnace) {
        furnace.tick(state);
    }

    private void tick(BlockState state) {
        int heat = 0;
        boolean loaded = false;
        boolean powered = false;
        for (int slot = 1; slot <= 3; slot++) {
            ItemStack stack = items.get(slot);
            if (stack.getItem() instanceof RtgPelletItem pellet) {
                loaded = true;
                heat += pellet.power(stack);
                items.set(slot, pellet.update(stack));
                powered |= items.get(slot).getItem() instanceof RtgPelletItem;
            }
        }
        ItemStack product = loaded ? result() : ItemStack.EMPTY;
        int previous = progress;
        progress = product.isEmpty() ? 0 : progress + heat;
        if (progress >= SPEED) {
            progress = 0;
            items.get(0).shrink(1);
            if (items.get(4).isEmpty()) items.set(4, product.copy());
            else items.get(4).grow(product.getCount());
        }
        // Keep the previous light on a zero-progress tick between consecutive batches.
        boolean lit = progress > 0;
        if (state.getValue(RtgFurnaceBlock.LIT) != lit && (lit || !powered || result().isEmpty()))
            level.setBlock(worldPosition, state.setValue(RtgFurnaceBlock.LIT, lit), 3);
        if (loaded || previous != progress) setChanged();
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize()); setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }
    @Override public int[] getSlotsForFace(Direction side) {
        return side == Direction.UP ? new int[]{0} : side == Direction.DOWN ? new int[]{4} : new int[]{1, 2, 3};
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return true; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != Direction.DOWN || slot != 1 || stack.is(Items.BUCKET);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        progress = tag.getShort(tag.contains("cookTime") ? "cookTime" : "CookTime");
        name = tag.getString("name");
        items.clear();
        for (Tag entry : tag.getList("items", Tag.TAG_COMPOUND)) {
            CompoundTag item = (CompoundTag) entry;
            int slot = item.getByte("slot");
            if (slot >= 0 && slot < items.size()) items.set(slot, ItemStack.of(item));
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putShort("cookTime", (short) progress);
        if (!name.isEmpty()) tag.putString("name", name);
        ListTag list = new ListTag();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).isEmpty()) continue;
            CompoundTag item = items.get(i).save(new CompoundTag());
            item.putByte("slot", (byte) i);
            list.add(item);
        }
        tag.put("items", list);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER)
            return handlers[side == Direction.UP ? 0 : side == Direction.DOWN ? 1 : 2].cast();
        return super.getCapability(capability, side);
    }
    @Override public void reviveCaps() { super.reviveCaps(); handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate(); }
}
