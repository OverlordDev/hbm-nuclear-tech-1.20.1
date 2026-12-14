package com.hbm.port.machine.ammopress;

import com.hbm.port.machine.ammopress.AmmoPressRecipes.Recipe;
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
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code TileEntityMachineAmmoPress}.
 *
 * <p>Slots 0..8 are the selected recipe's input grid, slot 9 is the output. The original machine is
 * not powered and has no progress timer: every server tick it produces the selected recipe until the
 * ingredients run out or the output blocks. That is reproduced with a loop instead of the original
 * recursion. The selected recipe index is stored as {@code recipe} in NBT.</p>
 *
 * <p>The original press animation ({@code playAnimation}, lift/press floats) is cosmetic and only
 * consumed by {@code RenderAmmoPress}; the renderer is not ported, so the animation state is
 * omitted.</p>
 */
public class AmmoPressEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    public static final int SLOT_COUNT = 10;
    public static final int OUTPUT_SLOT = 9;
    private static final int[] ACCESS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9};

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    public int selectedRecipe = -1;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) { return index == 0 ? selectedRecipe : 0; }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 1; }
    };

    public AmmoPressEntity(BlockPos pos, BlockState state) { super(AmmoPressRegistration.AMMO_PRESS_ENTITY.get(), pos, state); }

    public static void tick(Level level, BlockPos pos, BlockState state, AmmoPressEntity press) {
        if (!level.isClientSide) press.serverTick();
    }

    public void serverTick() {
        Recipe recipe = AmmoPressRecipes.get(selectedRecipe);
        if (recipe == null) return;
        boolean changed = false;
        while (canProduce(recipe)) {
            produce(recipe);
            changed = true;
        }
        if (changed) setChanged();
    }

    public boolean canProduce(Recipe recipe) {
        if (recipe == null) return false;
        ItemStack result = AmmoPressRecipes.output(recipe);
        if (result.isEmpty()) return false;
        ItemStack output = items.get(OUTPUT_SLOT);
        if (!output.isEmpty()) {
            if (!output.is(result.getItem())) return false;
            if (output.getCount() + result.getCount() > output.getMaxStackSize()) return false;
        }
        return AmmoPressRecipes.hasIngredients(recipe, this);
    }

    private void produce(Recipe recipe) {
        AmmoPressRecipes.consume(recipe, this);
        ItemStack result = AmmoPressRecipes.output(recipe);
        ItemStack output = items.get(OUTPUT_SLOT);
        if (output.isEmpty()) items.set(OUTPUT_SLOT, result.copy());
        else output.grow(result.getCount());
        setChanged();
    }

    public void selectRecipe(int index) {
        if (index < 0 || index >= AmmoPressRecipes.recipeCount()) selectedRecipe = -1;
        else selectedRecipe = selectedRecipe == index ? -1 : index;
        setChanged();
    }

    public ContainerData data() { return data; }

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

    @Override public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 144D;
    }

    @Override public void clearContent() { items.clear(); setChanged(); }

    /** Original {@code isItemValidForSlot}: only the selected recipe's nine input slots. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= AmmoPressRecipes.INPUT_SLOTS) return false;
        Recipe recipe = AmmoPressRecipes.get(selectedRecipe);
        return AmmoPressRecipes.matches(recipe, slot, stack);
    }

    @Override public int[] getSlotsForFace(Direction side) { return ACCESS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == OUTPUT_SLOT; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.ammo_press"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new AmmoPressMenu(id, inventory, this, data); }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        selectedRecipe = tag.getInt("recipe");
        if (AmmoPressRecipes.get(selectedRecipe) == null) selectedRecipe = -1;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("recipe", selectedRecipe);
    }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(worldPosition.getX() - 1, worldPosition.getY(), worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 2, worldPosition.getZ() + 2);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            return handlers[side == Direction.UP ? 0 : side == Direction.DOWN ? 1 : 2].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate();
    }
}
