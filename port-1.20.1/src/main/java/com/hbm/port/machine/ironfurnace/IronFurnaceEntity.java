package com.hbm.port.machine.ironfurnace;

import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import javax.annotation.Nullable;
import java.util.List;
import com.hbm.port.module.ModuleBurnTime;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.pollution.PollutionSources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

public class IronFurnaceEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IUpgradeInfoProvider {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_FUEL_A = 1;
    public static final int SLOT_FUEL_B = 2;
    public static final int SLOT_OUTPUT = 3;
    public static final int SLOT_UPGRADE = 4;
    /** TileEntityFurnaceIron.baseTime; processingTime() applies the slot-4 speed upgrade. */
    public static final int BASE_TIME = 160;

    private final NonNullList<ItemStack> items = NonNullList.withSize(5, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private static final ModuleBurnTime TOOLTIP_MODULE = createBurnModule();
    public final ModuleBurnTime burnModule = createBurnModule();
    private int burnTime, maxBurnTime, progress;
    private float storedExperience;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) { return switch (index) { case 0 -> burnTime; case 1 -> maxBurnTime; case 2 -> progress; case 3 -> processingTime(); default -> 0; }; }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 4; }
    };

    public IronFurnaceEntity(BlockPos pos, BlockState state) { super(IronFurnaceRegistration.IRON_FURNACE_ENTITY.get(), pos, state); }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.furnace_iron"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new IronFurnaceMenu(id, inventory, this, data); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IronFurnaceEntity furnace) { furnace.tick(level, pos, state); }

    public void tick(Level level, BlockPos pos, BlockState state) {
        // TileEntityFurnaceIron: processingTime = baseTime - (baseTime / 2) * speedLevel / 3 (slot 4).
        boolean wasOn = false;

        if (burnTime <= 0) {
            for (int i = SLOT_FUEL_A; i <= SLOT_FUEL_B; i++) {
                ItemStack stack = items.get(i);
                if (stack.isEmpty()) continue;
                int fuel = burnModule.getBurnTime(stack);
                if (fuel > 0) {
                    maxBurnTime = burnTime = fuel;
                    ItemStack remainder = stack.getCraftingRemainingItem();
                    stack.shrink(1);
                    if (stack.isEmpty()) items.set(i, remainder);
                    break;
                }
            }
        }

        SmeltingRecipe recipe = burnTime > 0 ? smeltingRecipe(level) : null;
        if (recipe != null && canFit(recipe, level)) {
            wasOn = true;
            progress++;
            burnTime--;
            if (level.getGameTime() % 20 == 0) {
                this.emitPollution();
            }
            if (progress % 15 == 0) {
                // Original sound "fire.fire"; 1.20.1 removed that event, the furnace crackle is its replacement.
                level.playSound(null, pos, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 0.5F + level.random.nextFloat() * 0.5F);
            }
            if (progress >= processingTime()) {
                ItemStack result = recipe.assemble(this, level.registryAccess());
                ItemStack output = items.get(SLOT_OUTPUT);
                if (output.isEmpty()) items.set(SLOT_OUTPUT, result.copy());
                else output.grow(result.getCount());
                items.get(SLOT_INPUT).shrink(1);
                storedExperience += recipe.getExperience();
                progress = 0;
                setChanged();
            }
        } else {
            progress = 0;
        }

        if (state.getValue(IronFurnaceBlock.LIT) != wasOn) level.setBlock(pos, state.setValue(IronFurnaceBlock.LIT, wasOn), 3);
        if (wasOn) setChanged();
    }

    /** TileEntityFurnaceIron constructor: the burn time bonuses of the iron furnace. */
    public static ModuleBurnTime createBurnModule() {
        return new ModuleBurnTime()
                .setLigniteTimeMod(1.25)
                .setCoalTimeMod(1.25)
                .setCokeTimeMod(1.5)
                .setSolidTimeMod(2)
                .setRocketTimeMod(2)
                .setBalefireTimeMod(2);
    }

    /** Burn time bonus lines shown over the empty fuel slots, from the same configuration. */
    public static List<Component> fuelBonuses() { return TOOLTIP_MODULE.getTimeDesc(); }

    public int processingTime() {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE, SLOT_UPGRADE);
        int speedLevel = this.upgradeManager.getLevel(UpgradeType.SPEED);
        return BASE_TIME - (BASE_TIME / 2) * speedLevel / 3;
    }
    /** {@code TileEntityFurnaceIron}'s {@code incrementPollution(SOOT, SOOT_PER_SECOND)} hook. */
    public void emitPollution() {
        PollutionHandler.pollute(this.level, this.worldPosition, PollutionType.SOOT, PollutionSources.IRON_FURNACE_SOOT);
    }
    public int burnTime() { return burnTime; }
    public int maxBurnTime() { return maxBurnTime; }
    public int progress() { return progress; }
    public ModuleBurnTime burnModule() { return burnModule; }

    @Nullable private SmeltingRecipe smeltingRecipe(Level level) {
        if (level == null) return null;
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, this, level).orElse(null);
    }

    /** Same checks as TileEntityFurnaceIron.canSmelt, including the burn buffer requirement. */
    public boolean canSmelt(Level level) {
        if (burnTime <= 0) return false;
        SmeltingRecipe recipe = smeltingRecipe(level);
        return recipe != null && canFit(recipe, level);
    }

    private boolean canFit(SmeltingRecipe recipe, Level level) {
        ItemStack result = recipe.getResultItem(level.registryAccess());
        if (result.isEmpty()) return false;
        ItemStack output = items.get(SLOT_OUTPUT);
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItem(result, output)) return false;
        return result.getCount() + output.getCount() <= output.getMaxStackSize();
    }

    public void awardExperience(Player player) {
        if (level instanceof ServerLevel server && storedExperience > 0) {
            int amount = (int) storedExperience;
            if (level.random.nextFloat() < storedExperience - amount) amount++;
            if (amount > 0) ExperienceOrb.award(server, player.position(), amount);
            storedExperience = 0;
            setChanged();
        }
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize()); setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_INPUT) return hasSmeltingRecipe(stack);
        if (slot == SLOT_UPGRADE) return stack.getItem() instanceof com.hbm.port.machine.assembly.MachineUpgradeItem;
        if (slot < SLOT_OUTPUT) return burnModule.getBurnTime(stack) > 0;
        return false;
    }

    private boolean hasSmeltingRecipe(ItemStack stack) {
        return level != null && !level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SimpleContainer(stack), level).isEmpty();
    }

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_INPUT, SLOT_FUEL_A, SLOT_FUEL_B, SLOT_OUTPUT}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_OUTPUT; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        maxBurnTime = tag.getInt("maxBurnTime");
        burnTime = tag.getInt("burnTime");
        progress = tag.getInt("progress");
        storedExperience = tag.getFloat("storedExperience");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("maxBurnTime", maxBurnTime);
        tag.putInt("burnTime", burnTime);
        tag.putInt("progress", progress);
        tag.putFloat("storedExperience", storedExperience);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER)
            return handlers[side == Direction.UP ? 0 : side == Direction.DOWN ? 1 : 2].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() { super.reviveCaps(); handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate(); }
    /** UpgradeManagerNT.getLevel over slots SLOT_UPGRADE..SLOT_UPGRADE. */
    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE, SLOT_UPGRADE);
        return this.upgradeManager.getLevel(type);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.furnace_iron"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (level * 50 / 3) + "%"));
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        return upgrades;
    }

}
