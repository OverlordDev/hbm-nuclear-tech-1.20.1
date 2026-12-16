package com.hbm.port.machine.ammopress;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.machine.ShortSync;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.TransientCraftingContainer;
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
 * Port of {@code TileEntityMachineAutocrafter}.
 *
 * <p>Slots: 0..8 template ghost slots, 9 recipe preview, 10..18 recipe grid, 19 output, 20 battery.
 * The machine collects every vanilla crafting recipe that matches the template grid, cycles them
 * with a right click on the preview, and crafts the selected one from the 3 x 3 recipe grid for
 * {@code consumption = 100} HE. Storage is {@code maxPower = consumption * 100 = 10,000} HE.</p>
 *
 * <p>{@code Library.chargeTEFromItems(slots, 20, ...)} runs through {@link BatterySlots} at the
 * head of the tick, before the recipe/power gate, exactly like the original. The
 * {@code ModulePatternMatcher} port is {@link AutocrafterPattern}. The power port subscription of
 * the original is replaced by {@link IEnergyReceiver}, as in the rest of the port.</p>
 */
public class AutocrafterEntity extends BlockEntity implements IEnergyReceiver, WorldlyContainer, MenuProvider {
    public static final int SLOT_COUNT = 21;
    public static final int TEMPLATE_SLOT = 0;
    public static final int PREVIEW_SLOT = 9;
    public static final int RECIPE_SLOT = 10;
    public static final int OUTPUT_SLOT = 19;
    public static final int BATTERY_SLOT = 20;
    public static final int TEMPLATE_SLOTS = 9;
    public static final int CONSUMPTION = 100;
    public static final long MAX_POWER = CONSUMPTION * 100L;
    private static final int[] ACCESS = {10, 11, 12, 13, 14, 15, 16, 17, 18, 19};

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final AutocrafterPattern pattern = new AutocrafterPattern(TEMPLATE_SLOTS);
    private List<CraftingRecipe> recipes = new ArrayList<>();
    private int recipeIndex;
    private int recipeCount;
    private long power;
    private boolean loaded = true;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int p = (int) Math.max(0L, Math.min(power, MAX_POWER));
            return switch (index) {
                case 0 -> ShortSync.low(p);
                case 1 -> ShortSync.high(p);
                case 2 -> recipeIndex;
                case 3 -> recipeCount;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 4; }
    };

    public AutocrafterEntity(BlockPos pos, BlockState state) { super(AmmoPressRegistration.AUTOCRAFTER_ENTITY.get(), pos, state); }

    public static void tick(Level level, BlockPos pos, BlockState state, AutocrafterEntity crafter) {
        if (!level.isClientSide) crafter.serverTick();
    }

    public void serverTick() {
        if (level == null) return;
        // Library.chargeTEFromItems(slots, 20, power, maxPower): before the recipe gate, like the original.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, BATTERY_SLOT, this.power, MAX_POWER);
        if (this.power != powerBeforeBattery) this.setChanged();
        if (recipes.isEmpty() || power < CONSUMPTION) return;
        int index = Math.min(recipeIndex, recipes.size() - 1);
        CraftingRecipe recipe = recipes.get(index);
        TransientCraftingContainer grid = recipeGrid();
        ItemStack result;
        try {
            if (!recipe.matches(grid, level)) return;
            result = recipe.assemble(grid, level.registryAccess());
        } catch (RuntimeException ex) {
            return;
        }
        if (result.isEmpty() || !canOutput(result)) return;
        ItemStack output = items.get(OUTPUT_SLOT);
        if (output.isEmpty()) items.set(OUTPUT_SLOT, result.copy());
        else output.grow(result.getCount());
        consumeIngredients();
        power -= CONSUMPTION;
        setChanged();
    }

    private boolean canOutput(ItemStack result) {
        ItemStack output = items.get(OUTPUT_SLOT);
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(output, result)) return false;
        return output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private void consumeIngredients() {
        for (int i = RECIPE_SLOT; i < OUTPUT_SLOT; i++) {
            ItemStack ingredient = items.get(i);
            if (ingredient.isEmpty()) continue;
            ItemStack remaining = ingredient.getCraftingRemainingItem();
            ingredient.shrink(1);
            if (ingredient.isEmpty()) items.set(i, remaining.isEmpty() ? ItemStack.EMPTY : remaining);
        }
    }

    public void nextTemplate() {
        if (level != null && level.isClientSide) return;
        if (recipes.isEmpty()) {
            items.set(PREVIEW_SLOT, ItemStack.EMPTY);
            return;
        }
        recipeIndex = (recipeIndex + 1) % recipes.size();
        items.set(PREVIEW_SLOT, preview());
        setChanged();
    }

    public void updateTemplateGrid() {
        recipes = getMatchingRecipes();
        recipeCount = recipes.size();
        recipeIndex = 0;
        items.set(PREVIEW_SLOT, preview());
        setChanged();
    }

    public void nextMode(int slot) {
        pattern.nextMode(items.get(slot), slot);
        setChanged();
    }

    public void templateChanged(int slot) {
        pattern.initPatternSmart(level, items.get(slot), slot);
        updateTemplateGrid();
    }

    public List<CraftingRecipe> getMatchingRecipes() {
        List<CraftingRecipe> matches = new ArrayList<>();
        if (level == null) return matches;
        TransientCraftingContainer grid = templateGrid();
        for (CraftingRecipe recipe : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            try {
                if (recipe.matches(grid, level) && !recipe.assemble(grid, level.registryAccess()).isEmpty()) matches.add(recipe);
            } catch (RuntimeException ignored) {
                // A special recipe can reject the synthetic grid; it cannot be automated.
            }
        }
        return matches;
    }

    private ItemStack preview() {
        if (recipes.isEmpty() || level == null) return ItemStack.EMPTY;
        int index = Math.min(recipeIndex, recipes.size() - 1);
        try {
            return recipes.get(index).assemble(templateGrid(), level.registryAccess());
        } catch (RuntimeException ex) {
            return ItemStack.EMPTY;
        }
    }

    public TransientCraftingContainer templateGrid() { return grid(TEMPLATE_SLOT); }
    public TransientCraftingContainer recipeGrid() { return grid(RECIPE_SLOT); }

    private TransientCraftingContainer grid(int start) {
        TransientCraftingContainer grid = new TransientCraftingContainer(DUMMY_MENU, 3, 3);
        for (int i = 0; i < 9; i++) grid.setItem(i, items.get(start + i).copy());
        return grid;
    }

    private static final AbstractContainerMenu DUMMY_MENU = new AbstractContainerMenu(null, -1) {
        @Override public boolean stillValid(Player player) { return false; }
        @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    };

    public AutocrafterPattern pattern() { return pattern; }
    public List<CraftingRecipe> recipes() { return recipes; }
    public int recipeIndex() { return recipeIndex; }
    public int recipeCount() { return recipeCount; }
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
                && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 400D;
    }

    @Override public void clearContent() { items.clear(); setChanged(); }

    /** Original {@code isItemValidForSlot}; only the nine recipe slots accept automation input. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (stack.getCount() > 1 && (stack.isDamageableItem() || !stack.getCraftingRemainingItem().isEmpty())) return false;
        if (slot < RECIPE_SLOT || slot >= OUTPUT_SLOT) return false;
        ItemStack filter = items.get(slot - RECIPE_SLOT);
        if (filter.isEmpty()) return false;
        if (!items.get(slot).isEmpty() && items.get(slot).getCount() + stack.getCount() > 4) return false;
        if (stack.getCount() > 4) return false;
        List<Integer> validSlots = new ArrayList<>();
        for (int i = 0; i < TEMPLATE_SLOTS; i++) {
            ItemStack template = items.get(i);
            if (template.isEmpty() || pattern.mode(i) == null) continue;
            if (pattern.isValidForFilter(template, i, stack)) {
                validSlots.add(i + RECIPE_SLOT);
                if (i + RECIPE_SLOT == slot && items.get(slot).isEmpty()) return true;
            }
        }
        if (!validSlots.contains(slot)) return false;
        int size = items.get(slot).getCount();
        for (int validSlot : validSlots) {
            ItemStack valid = items.get(validSlot);
            if (valid.isEmpty()) return false;
            if (!valid.getItem().equals(stack.getItem())) continue;
            if (valid.getCount() < size) return false;
        }
        return stack.getCraftingRemainingItem().isEmpty();
    }

    @Override public int[] getSlotsForFace(Direction side) { return ACCESS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }

    /** Original {@code canExtractItem}: the output, plus filtered recipe slots that no longer match. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (slot == OUTPUT_SLOT) return true;
        if (slot >= RECIPE_SLOT && slot < OUTPUT_SLOT) {
            ItemStack filter = items.get(slot - RECIPE_SLOT);
            int index = slot - RECIPE_SLOT;
            if (filter.isEmpty() || pattern.mode(index) == null || pattern.mode(index).isEmpty()) return true;
            return !pattern.isValidForFilter(filter, index, stack);
        }
        return false;
    }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.autocrafter"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new AutocrafterMenu(id, inventory, this, data); }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        power = tag.getLong("power");
        pattern.read(tag);
        recipes = getMatchingRecipes();
        recipeCount = recipes.size();
        recipeIndex = recipes.isEmpty() ? 0 : Math.max(0, Math.min(tag.getInt("rec"), recipes.size() - 1));
        items.set(PREVIEW_SLOT, preview());
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putLong("power", power);
        pattern.write(tag);
        tag.putInt("rec", recipeIndex);
    }

    @Override public long getPower() { return power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, MAX_POWER)); }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public boolean isLoaded() { return loaded && !isRemoved() && level != null; }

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
