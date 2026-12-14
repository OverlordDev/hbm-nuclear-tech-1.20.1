package com.hbm.port.machine.converters;

import java.util.HashMap;
import java.util.Map;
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
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineFunnel} (164): an 18-slot machine that
 * compresses nine identical items into their 3x3 crafting result, or four into their 2x2 result.
 *
 * <p>Values are the original ones: {@code super(18)} with slots {@code 0..8} as inputs and
 * {@code 9..17} as outputs, and the three modes {@code MODE_ALL = 0} ("3x3 then 2x2"),
 * {@code MODE_3x3 = 1} and {@code MODE_2x2 = 2}. Every tick and every input slot the original first
 * tries the nine-item recipe when the mode allows it and the stack has at least nine items, then
 * falls back to the four-item recipe when the stack has at least four. A match is copied into the
 * matching output slot (or grown there when item, damage and the result's max stack size allow it)
 * and the input is shrunk by 9 or 4.</p>
 *
 * <p>The recipe lookup is the original cache idea: the static {@code from4Cache}/{@code from9Cache}
 * are keyed by item and damage, and the first matching crafting recipe from
 * {@code RecipeManager.getRecipeFor} is used, which is the 1.20.1 equivalent of iterating
 * {@code CraftingManager.getRecipeList()} and taking the first {@code matches}. Sided access is the
 * original {@code getAccessibleSlotsFromSide}/{@code canExtractItem}: the bottom face exposes the
 * outputs, every other face the inputs, the top face cannot extract, and a horizontal face can only
 * extract inputs.</p>
 *
 * <p>Deviations, documented in {@code merge/converters/NOTES.md}: {@code networkPackNT} is replaced
 * by {@link ContainerData} for the mode; {@code SlotCraftingOutput}'s achievement hook and the
 * {@code breakBlock} item scattering are replaced by vanilla slot handling and
 * {@code Containers.dropContents}; the renderer uses a cube model instead of {@code funnel.obj}.</p>
 */
public class MachineFunnelEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    /** {@code super(18)}. */
    public static final int INVENTORY_SIZE = 18;
    /** Slots 0..8 hold the ingredients, 9..17 the compressed results. */
    public static final int INPUT_SLOTS = 9;
    public static final int OUTPUT_OFFSET = 9;

    /** {@code MODE_ALL}. */
    public static final int MODE_ALL = 0;
    /** {@code MODE_3x3}. */
    public static final int MODE_3x3 = 1;
    /** {@code MODE_2x2}. */
    public static final int MODE_2x2 = 2;
    /** {@code mode > 2 -> 0} in {@code receiveControl}. */
    public static final int MODE_COUNT = 3;

    public static final int DATA_MODE = 0;
    public static final int DATA_COUNT = 1;

    public int mode = MODE_ALL;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private final TransientCraftingContainer craftingInventory;
    private LazyOptional<IItemHandlerModifiable>[] itemHandlers = SidedInvWrapper.create(this, Direction.values());

    /** {@code from4Cache}: keyed by item and damage like {@code ComparableStack.makeSingular()}. */
    private static final Map<ItemKey, ItemStack> FROM_4_CACHE = new HashMap<>();
    /** {@code from9Cache}. */
    private static final Map<ItemKey, ItemStack> FROM_9_CACHE = new HashMap<>();

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) { return index == DATA_MODE ? MachineFunnelEntity.this.mode : 0; }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public MachineFunnelEntity(BlockPos pos, BlockState state) {
        super(ConverterRegistration.MACHINE_FUNNEL_ENTITY.get(), pos, state);
        this.craftingInventory = new TransientCraftingContainer(new GridMenu(), 3, 3);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineFunnelEntity funnel) {
        funnel.tick();
    }

    /** {@code TileEntityMachineFunnel.updateEntity}, server side, minus the packet work. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        boolean changed = false;

        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack input = this.items.get(i);
            if (input.isEmpty()) continue;

            int stacksize = 9;
            ItemStack compressed = (this.mode == MODE_2x2 || input.getCount() < 9)
                    ? ItemStack.EMPTY : this.getFrom9(input);
            if (compressed.isEmpty()) {
                compressed = (this.mode == MODE_3x3 || input.getCount() < 4)
                        ? ItemStack.EMPTY : this.getFrom4(input);
                stacksize = 4;
            }
            if (compressed.isEmpty() || input.getCount() < stacksize) continue;

            ItemStack output = this.items.get(i + OUTPUT_OFFSET);
            if (output.isEmpty()) {
                this.items.set(i + OUTPUT_OFFSET, compressed.copy());
                this.removeItem(i, stacksize);
                changed = true;
            } else if (output.getItem() == compressed.getItem()
                    && output.getDamageValue() == compressed.getDamageValue()
                    && output.getCount() + compressed.getCount() <= compressed.getMaxStackSize()) {
                output.grow(compressed.getCount());
                this.removeItem(i, stacksize);
                changed = true;
            }
        }

        if (changed) this.setChanged();
    }

    /// RECIPE LOOKUP ///

    /** {@code getFrom4}: the item in the top-left 2x2 of a 3x3 grid. */
    public ItemStack getFrom4(ItemStack ingredient) {
        ItemKey key = ItemKey.of(ingredient);
        if (FROM_4_CACHE.containsKey(key)) return FROM_4_CACHE.get(key);

        this.craftingInventory.clearContent();
        this.craftingInventory.setItem(0, ingredient.copy());
        this.craftingInventory.setItem(1, ingredient.copy());
        this.craftingInventory.setItem(3, ingredient.copy());
        this.craftingInventory.setItem(4, ingredient.copy());
        ItemStack match = this.getMatch();
        FROM_4_CACHE.put(key, match);
        return match;
    }

    /** {@code getFrom9}: all nine grid slots filled with the same item. */
    public ItemStack getFrom9(ItemStack ingredient) {
        ItemKey key = ItemKey.of(ingredient);
        if (FROM_9_CACHE.containsKey(key)) return FROM_9_CACHE.get(key);

        this.craftingInventory.clearContent();
        for (int i = 0; i < 9; i++) this.craftingInventory.setItem(i, ingredient.copy());
        ItemStack match = this.getMatch();
        FROM_9_CACHE.put(key, match);
        return match;
    }

    /** {@code getMatch(InventoryCrafting)}: first matching recipe, empty when there is none. */
    private ItemStack getMatch() {
        if (this.level == null) return ItemStack.EMPTY;
        CraftingRecipe recipe = this.level.getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, this.craftingInventory, this.level).orElse(null);
        if (recipe == null) return ItemStack.EMPTY;
        return recipe.assemble(this.craftingInventory, this.level.registryAccess());
    }

    /** Test helper: drops both original static caches. */
    public static void clearRecipeCaches() {
        FROM_4_CACHE.clear();
        FROM_9_CACHE.clear();
    }

    public ContainerData data() { return this.data; }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineFunnel"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineFunnelMenu(id, inventory, this, this.data);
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

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** {@code isItemValidForSlot}: outputs no, occupied inputs yes, otherwise only compressible items. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot > INPUT_SLOTS - 1) return false;
        if (!this.items.get(slot).isEmpty()) return true;
        return !this.getFrom9(stack).isEmpty() || !this.getFrom4(stack).isEmpty();
    }

    /** {@code getAccessibleSlotsFromSide}: the bottom face is output-only, the rest is input. */
    @Override public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? new int[]{9, 10, 11, 12, 13, 14, 15, 16, 17}
                : new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8};
    }

    /** {@code canInsertItem}: the normal slot validity, so the output slots never accept. */
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    /** {@code canExtractItem}: bottom outputs, horizontals inputs only, top nothing. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (side == Direction.DOWN) return slot > INPUT_SLOTS - 1;
        return side != Direction.UP && slot < INPUT_SLOTS;
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && capability == ForgeCapabilities.ITEM_HANDLER) {
            return this.itemHandlers[side == null ? 0 : side.ordinal()].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.itemHandlers = SidedInvWrapper.create(this, Direction.values());
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : this.itemHandlers) handler.invalidate();
    }

    /** {@code receiveControl}: {@code mode++}, wrap after 2. */
    public void cycleMode() {
        this.mode++;
        if (this.mode > MODE_2x2) this.mode = MODE_ALL;
        this.setChanged();
    }

    public void setMode(int mode) {
        this.mode = mode < 0 || mode >= MODE_COUNT ? MODE_ALL : mode;
        this.setChanged();
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.items.clear();
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot");
            if (slot >= 0 && slot < INVENTORY_SIZE) this.items.set(slot, ItemStack.of(entry));
        }
        this.mode = tag.getInt("mode");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            ItemStack stack = this.items.get(i);
            if (stack.isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("slot", (byte) i);
            stack.save(entry);
            list.add(entry);
        }
        tag.put("items", list);
        tag.putInt("mode", this.mode);
    }

    /** The original {@code ComparableStack.makeSingular()}: item plus damage, no stack size. */
    private record ItemKey(Item item, int damage) {
        static ItemKey of(ItemStack stack) { return new ItemKey(stack.getItem(), stack.getDamageValue()); }
    }

    /** {@code InventoryCrafting} needs a menu; this one is never displayed. */
    private static final class GridMenu extends AbstractContainerMenu {
        private GridMenu() { super(null, 0); }
        @Override public boolean stillValid(Player player) { return true; }
        @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    }
}
