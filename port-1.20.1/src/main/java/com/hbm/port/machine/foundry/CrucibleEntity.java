package com.hbm.port.machine.foundry;

import com.google.gson.JsonObject;
import com.google.gson.stream.JsonWriter;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.api.tile.IHeatSource;
import com.hbm.port.config.IConfigurableMachine;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.pollution.PollutionSources;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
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
 * Port of {@code com.hbm.tileentity.machine.TileEntityCrucible}. Heat, smelting, alloying,
 * the molten buffers, pouring, NBT and the original slot layout are kept. Pollution, particles
 * and the aux-particle network are intentionally absent. The original
 * {@code IConfigurableMachine} hooks are ported ({@code crucible} entry of
 * {@code hbmMachines.json}, see {@code MachineDynConfig}).
 */
public class CrucibleEntity extends BlockEntity implements WorldlyContainer, MenuProvider, FoundryAcceptor, IConfigurableMachine {
    public static int recipeZCapacity = MoltenShapes.BLOCK.q(16);
    public static int wasteZCapacity = MoltenShapes.BLOCK.q(16);
    public static int processTime = 20_000;
    public static double diffusion = 0.25D;
    public static int maxHeat = 100_000;

    @Override public String getConfigName() { return "crucible"; }

    @Override public void readIfPresent(JsonObject obj) { readMachineConfig(obj); }

    @Override public void writeConfig(JsonWriter writer) throws IOException { writeMachineConfig(writer); }

    /** {@code TileEntityCrucible.readIfPresent}: the exact original keys over the static fields. */
    public static void readMachineConfig(JsonObject obj) {
        recipeZCapacity = IConfigurableMachine.grab(obj, "I:recipeCapacity", recipeZCapacity);
        wasteZCapacity = IConfigurableMachine.grab(obj, "I:wasteCapacity", wasteZCapacity);
        processTime = IConfigurableMachine.grab(obj, "I:processHeat", processTime);
        diffusion = IConfigurableMachine.grab(obj, "D:diffusion", diffusion);
        maxHeat = IConfigurableMachine.grab(obj, "I:heatCap", maxHeat);
    }

    /** {@code TileEntityCrucible.writeConfig}: the exact original keys over the static fields. */
    public static void writeMachineConfig(JsonWriter writer) throws IOException {
        writer.name("I:recipeCapacity").value(recipeZCapacity);
        writer.name("I:wasteCapacity").value(wasteZCapacity);
        writer.name("I:processHeat").value(processTime);
        writer.name("D:diffusion").value(diffusion);
        writer.name("I:heatCap").value(maxHeat);
    }

    public int heat;
    public int progress;
    public String recipe = "null";
    public final List<MoltenStack> recipeStack = new ArrayList<>();
    public final List<MoltenStack> wasteStack = new ArrayList<>();

    /** Data slots 0..6 are the original gauges; 7.. carry both full molten stacks. */
    public static final int DATA_RECIPE_STACKS = 7;
    public static final int MAX_SYNCED_STACKS = 64;
    public static final int DATA_STACK_STRIDE = 3;
    public static final int DATA_STACK_BLOCK = MAX_SYNCED_STACKS * DATA_STACK_STRIDE;
    public static final int DATA_WASTE_STACKS = DATA_RECIPE_STACKS + DATA_STACK_BLOCK;
    public static final int DATA_COUNT = DATA_WASTE_STACKS + DATA_STACK_BLOCK;

    private final NonNullList<ItemStack> items = NonNullList.withSize(10, ItemStack.EMPTY);
    private LazyOptional<IItemHandlerModifiable>[] itemHandlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);

    private static int stackSlot(List<MoltenStack> stacks, int local) {
        int entry = local / DATA_STACK_STRIDE;
        if (entry >= stacks.size()) return 0;
        MoltenStack stack = stacks.get(entry);
        return switch (local % DATA_STACK_STRIDE) {
            case 0 -> stack.material.id() + 1;
            case 1 -> ShortSync.low(stack.amount);
            default -> ShortSync.high(stack.amount);
        };
    }

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index < DATA_RECIPE_STACKS) {
                return switch (index) {
                    case 0 -> progress;
                    case 1 -> heat;
                    case 2 -> CrucibleRecipes.indexOf(getLoadedRecipe());
                    case 3 -> total(recipeStack);
                    case 4 -> total(wasteStack);
                    case 5 -> firstId(recipeStack);
                    case 6 -> firstId(wasteStack);
                    default -> 0;
                };
            }
            if (index < DATA_WASTE_STACKS) return stackSlot(recipeStack, index - DATA_RECIPE_STACKS);
            if (index < DATA_COUNT) return stackSlot(wasteStack, index - DATA_WASTE_STACKS);
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public CrucibleEntity(BlockPos pos, BlockState state) {
        super(FoundryRegistration.CRUCIBLE_ENTITY, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CrucibleEntity entity) {
        entity.tickServer(level);
    }

    public void tickServer(Level level) {
        tryPullHeat();
        if (level.getGameTime() % 5 == 0) collectItems(level);

        int totalCap = recipeZCapacity + wasteZCapacity;
        int totalMass = total(recipeStack) + total(wasteStack);
        double level0 = ((double) totalMass / (double) totalCap) * 0.875D;
        List<LivingEntity> living = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                        worldPosition.getX() + 0.5, worldPosition.getY() + 0.5 + level0, worldPosition.getZ() + 0.5)
                        .inflate(1.0D, 0.0D, 1.0D));
        for (LivingEntity entity : living) {
            entity.hurt(level.damageSources().lava(), 5.0F);
            entity.setSecondsOnFire(5);
        }

        if (!trySmelt()) progress = 0;
        tryRecipe();

        if (!wasteStack.isEmpty()) {
            pour(level, wasteStack, true);
            PollutionHandler.pollute(level, this.worldPosition, PollutionType.SOOT, PollutionSources.CRUCIBLE_SOOT);
        }
        if (!recipeStack.isEmpty()) {
            List<MoltenStack> toCast = new ArrayList<>();
            CrucibleRecipe loaded = getLoadedRecipe();
            if (loaded == null) {
                toCast.addAll(recipeStack);
            } else {
                for (MoltenStack stack : recipeStack) {
                    for (MoltenStack output : loaded.output) {
                        if (stack.material == output.material) { toCast.add(stack); break; }
                    }
                }
            }
            pour(level, toCast, false);
            PollutionHandler.pollute(level, this.worldPosition, PollutionType.SOOT, PollutionSources.CRUCIBLE_SOOT);
        }

        recipeStack.removeIf(stack -> stack.amount <= 0);
        wasteStack.removeIf(stack -> stack.amount <= 0);
        if (level.getGameTime() % 20 == 0) setChanged();
    }

    private void pour(Level level, List<MoltenStack> stacks, boolean waste) {
        Direction dir = getBlockState().getValue(CrucibleBlock.FACING);
        FoundryUtil.pourFullStack(level,
                worldPosition.getX() + 0.5D + dir.getStepX() * 1.875D,
                worldPosition.getY() + 0.25D,
                worldPosition.getZ() + 0.5D + dir.getStepZ() * 1.875D,
                6, true, stacks, MoltenShapes.NUGGET.q(3));
    }

    private void collectItems(Level level) {
        AABB box = new AABB(worldPosition.getX() - 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() - 0.5,
                worldPosition.getX() + 1.5, worldPosition.getY() + 1, worldPosition.getZ() + 1.5);
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (entity.isRemoved()) continue;
            ItemStack stack = entity.getItem();
            if (!isItemSmeltable(stack)) continue;
            for (int slot = 1; slot < 10; slot++) {
                if (items.get(slot).isEmpty()) {
                    items.set(slot, stack.copyWithCount(1));
                    stack.shrink(1);
                    if (stack.isEmpty()) entity.discard();
                    setChanged();
                    break;
                }
            }
        }
    }

    protected void tryPullHeat() {
        if (heat >= maxHeat) return;
        BlockEntity below = level == null ? null : level.getBlockEntity(worldPosition.below());
        if (below instanceof IHeatSource source) {
            int diff = source.getHeatStored() - heat;
            if (diff == 0) return;
            diff = Math.min(diff, maxHeat - heat);
            if (diff > 0) {
                diff = (int) Math.ceil(diff * diffusion);
                source.useUpHeat(diff);
                heat += diff;
                if (heat > maxHeat) heat = maxHeat;
                return;
            }
        }
        heat = Math.max(heat - Math.max(heat / 1000, 1), 0);
    }

    protected boolean trySmelt() {
        if (heat < maxHeat / 2) return false;
        int slot = getFirstSmeltableSlot();
        if (slot == -1) return false;

        int delta = (int) ((heat - (maxHeat / 2)) * 0.05D);
        progress += delta;
        heat -= delta;

        if (progress >= processTime) {
            progress = 0;
            List<MoltenStack> materials = MoltenMaterials.getSmeltingMaterials(items.get(slot));
            CrucibleRecipe loaded = getLoadedRecipe();
            for (MoltenStack material : materials) {
                boolean recipeMaterial = loaded != null
                        && (getQuantaFromType(loaded.input, material.material) > 0
                        || getQuantaFromType(loaded.output, material.material) > 0);
                addToStack(recipeMaterial ? recipeStack : wasteStack, material);
            }
            removeItem(slot, 1);
            setChanged();
        }
        return true;
    }

    protected void tryRecipe() {
        CrucibleRecipe loaded = getLoadedRecipe();
        if (loaded == null) return;
        if (level == null || level.getGameTime() % loaded.frequency > 0) return;

        for (MoltenStack stack : loaded.input) {
            if (getQuantaFromType(recipeStack, stack.material) < stack.amount) return;
        }
        for (MoltenStack stack : recipeStack) {
            stack.amount -= getQuantaFromType(loaded.input, stack.material);
        }
        outer:
        for (MoltenStack out : loaded.output) {
            for (MoltenStack stack : recipeStack) {
                if (stack.material == out.material) {
                    stack.amount += out.amount;
                    continue outer;
                }
            }
            recipeStack.add(out.copy());
        }
        setChanged();
    }

    protected int getFirstSmeltableSlot() {
        for (int slot = 1; slot < 10; slot++) {
            ItemStack stack = items.get(slot);
            if (!stack.isEmpty() && isItemSmeltable(stack)) return slot;
        }
        return -1;
    }

    public boolean isItemSmeltable(ItemStack stack) {
        List<MoltenStack> materials = MoltenMaterials.getSmeltingMaterials(stack);
        if (materials.isEmpty()) return false;
        CrucibleRecipe loaded = getLoadedRecipe();
        boolean matchesRecipe = loaded == null;
        int recipeContent = loaded != null ? loaded.inputAmount() : 0;
        int recipeAmount = getQuantaFromType(recipeStack, null);
        int wasteAmount = getQuantaFromType(wasteStack, null);

        for (MoltenStack material : materials) {
            int recipeInputRequired = loaded != null ? getQuantaFromType(loaded.input, material.material) : 0;
            if (loaded != null && getQuantaFromType(loaded.output, material.material) > 0) {
                recipeAmount += material.amount;
                matchesRecipe = true;
                continue;
            }
            if (recipeInputRequired == 0) {
                wasteAmount += material.amount;
            } else {
                int matMaximum = recipeInputRequired * recipeZCapacity / recipeContent;
                int amountStored = getQuantaFromType(recipeStack, material.material);
                matchesRecipe = true;
                recipeAmount += material.amount;
                if (loaded != null && amountStored + material.amount > matMaximum) return false;
            }
        }
        return recipeAmount <= recipeZCapacity && wasteAmount <= wasteZCapacity && matchesRecipe;
    }

    public void addToStack(List<MoltenStack> stack, MoltenStack materialStack) {
        for (MoltenStack entry : stack) {
            if (entry.material == materialStack.material) {
                entry.amount += materialStack.amount;
                return;
            }
        }
        stack.add(materialStack.copy());
    }

    @Nullable
    public CrucibleRecipe getLoadedRecipe() { return CrucibleRecipes.byName(recipe); }

    public int getQuantaFromType(MoltenStack[] stacks, @Nullable MoltenMaterial material) {
        for (MoltenStack stack : stacks) {
            if (material == null || stack.material == material) return stack.amount;
        }
        return 0;
    }

    public int getQuantaFromType(List<MoltenStack> stacks, @Nullable MoltenMaterial material) {
        int sum = 0;
        for (MoltenStack stack : stacks) {
            if (stack.material == material) return stack.amount;
            if (material == null) sum += stack.amount;
        }
        return sum;
    }

    private static int total(List<MoltenStack> stacks) {
        int sum = 0;
        for (MoltenStack stack : stacks) sum += stack.amount;
        return sum;
    }

    private static int firstId(List<MoltenStack> stacks) {
        return stacks.isEmpty() ? 0 : stacks.get(0).material.id() + 1;
    }

    public void setRecipe(String name) {
        this.recipe = name == null || name.isEmpty() ? "null" : name;
        setChanged();
    }

    /** GUI recipe button: advance through "no recipe" and every registered recipe. */
    public void cycleRecipe() {
        int index = CrucibleRecipes.indexOf(getLoadedRecipe());
        if (index + 1 >= CrucibleRecipes.ALL.size()) {
            recipe = "null";
        } else {
            recipe = CrucibleRecipes.ALL.get(index + 1).name;
        }
        setChanged();
    }

    public ContainerData data() { return data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machine_crucible"); }

    @Nullable @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CrucibleMenu(id, inventory, this, data);
    }

    /// INVENTORY ///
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
    @Override public int getMaxStackSize() { return 1; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot > 0 && isItemSmeltable(stack); }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot > 0; }

    /// NBT ///
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        recipe = tag.getString("recipe");
        if (recipe.isEmpty()) recipe = "null";
        recipeStack.clear();
        wasteStack.clear();
        readStacks(tag.getIntArray("rec"), recipeStack);
        readStacks(tag.getIntArray("was"), wasteStack);
        progress = tag.getInt("progress");
        heat = tag.getInt("heat");
    }

    private static void readStacks(int[] values, List<MoltenStack> stacks) {
        for (int i = 0; i + 1 < values.length; i += 2) {
            MoltenMaterial material = MoltenMaterials.byId(values[i]);
            if (material != null) stacks.add(new MoltenStack(material, values[i + 1]));
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putString("recipe", recipe);
        tag.putIntArray("rec", writeStacks(recipeStack));
        tag.putIntArray("was", writeStacks(wasteStack));
        tag.putInt("progress", progress);
        tag.putInt("heat", heat);
    }

    private static int[] writeStacks(List<MoltenStack> stacks) {
        int[] values = new int[stacks.size() * 2];
        for (int i = 0; i < stacks.size(); i++) {
            values[i * 2] = stacks.get(i).material.id();
            values[i * 2 + 1] = stacks.get(i).amount;
        }
        return values;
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

    /// CRUCIBLE ACCEPTOR ///
    @Override public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        CrucibleRecipe loaded = getLoadedRecipe();
        if (loaded == null) return getQuantaFromType(wasteStack, null) < wasteZCapacity;
        int recipeContent = loaded.inputAmount();
        int recipeInputRequired = getQuantaFromType(loaded.input, stack.material);
        int matMaximum = recipeInputRequired * recipeZCapacity / recipeContent;
        int amountStored = getQuantaFromType(recipeStack, stack.material);
        return amountStored < matMaximum && getQuantaFromType(recipeStack, null) < recipeZCapacity;
    }

    @Override public MoltenStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        CrucibleRecipe loaded = getLoadedRecipe();
        if (loaded == null) {
            int amount = getQuantaFromType(wasteStack, null);
            if (amount + stack.amount <= wasteZCapacity) {
                addToStack(wasteStack, stack.copy());
                setChanged();
                return null;
            }
            int toAdd = wasteZCapacity - amount;
            addToStack(wasteStack, new MoltenStack(stack.material, toAdd));
            setChanged();
            return new MoltenStack(stack.material, stack.amount - toAdd);
        }

        int recipeContent = loaded.inputAmount();
        int recipeInputRequired = getQuantaFromType(loaded.input, stack.material);
        int matMaximum = recipeInputRequired * recipeZCapacity / recipeContent;
        int amount = getQuantaFromType(recipeStack, stack.material);
        int amountTotal = getQuantaFromType(recipeStack, null);
        int toAdd = Math.min(matMaximum - amount, recipeZCapacity - amountTotal);
        toAdd = Math.min(toAdd, stack.amount);
        if (toAdd <= 0) return stack;
        addToStack(recipeStack, new MoltenStack(stack.material, toAdd));
        setChanged();
        return toAdd < stack.amount ? new MoltenStack(stack.material, stack.amount - toAdd) : null;
    }

    @Override public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MoltenStack stack) { return false; }
    @Override public MoltenStack flow(Level level, BlockPos pos, Direction side, MoltenStack stack) { return null; }
}
