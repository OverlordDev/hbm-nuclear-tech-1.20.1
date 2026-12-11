package com.hbm.port.machine;

import com.hbm.port.HbmPort;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

public class BrickFurnaceEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    private final NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
    private int burnTime, maxBurnTime, progress, woodAsh, coalAsh, miscAsh;
    private float storedExperience;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) { return switch (index) { case 0 -> burnTime; case 1 -> maxBurnTime; case 2 -> progress; default -> 0; }; }
        @Override public void set(int index, int value) { switch (index) { case 0 -> burnTime = value; case 1 -> maxBurnTime = value; case 2 -> progress = value; } }
        @Override public int getCount() { return 3; }
    };

    public BrickFurnaceEntity(BlockPos pos, BlockState state) { super(HbmPort.BRICK_FURNACE_ENTITY.get(), pos, state); }
    @Override public Component getDisplayName() { return Component.translatable("container.hbm.furnace_brick"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new BrickFurnaceMenu(id, inventory, this, data); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BrickFurnaceEntity furnace) {
        boolean wasBurning = furnace.burnTime > 0;
        if (furnace.burnTime > 0) furnace.burnTime--;
        SmeltingRecipe recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, furnace, level).orElse(null);
        boolean canSmelt = furnace.canSmelt(recipe);
        if (furnace.burnTime == 0 && canSmelt) {
            ItemStack fuel = furnace.items.get(1);
            int fuelTime = ForgeHooks.getBurnTime(fuel, RecipeType.SMELTING);
            if (fuelTime > 0) {
                furnace.maxBurnTime = furnace.burnTime = fuelTime;
                furnace.addAsh(fuel, fuelTime);
                ItemStack remainder = fuel.getCraftingRemainingItem();
                fuel.shrink(1);
                if (fuel.isEmpty()) furnace.items.set(1, remainder);
                furnace.setChanged();
            }
        }
        if (furnace.burnTime > 0 && canSmelt) {
            ItemStack input = furnace.items.get(0);
            int speed = input.is(Items.CLAY_BALL) || input.is(HbmPort.BALL_FIRECLAY.get()) || input.is(Items.NETHERRACK) ? 4
                    : input.is(Items.COBBLESTONE) || input.is(Items.SAND) || input.is(ItemTags.LOGS) ? 2 : 1;
            furnace.progress += speed;
            if (furnace.progress >= 200) {
                ItemStack result = recipe.assemble(furnace, level.registryAccess());
                ItemStack output = furnace.items.get(2);
                if (output.isEmpty()) furnace.items.set(2, result.copy()); else output.grow(result.getCount());
                input.shrink(1);
                furnace.storedExperience += recipe.getExperience();
                furnace.progress = 0;
                furnace.setChanged();
            }
        } else furnace.progress = 0;
        boolean burning = furnace.burnTime > 0;
        if (burning != wasBurning) level.setBlock(pos, state.setValue(BrickFurnaceBlock.LIT, burning), 3);
        if (burning || burning != wasBurning) furnace.setChanged();
    }

    private boolean canSmelt(@Nullable SmeltingRecipe recipe) {
        if (recipe == null || items.get(0).isEmpty() || level == null) return false;
        ItemStack result = recipe.assemble(this, level.registryAccess());
        if (result.isEmpty()) return false;
        ItemStack output = items.get(2);
        if (result.getCount() > Math.min(result.getMaxStackSize(), getMaxStackSize())) return false;
        return output.isEmpty() || (ItemStack.isSameItemSameTags(output, result) && output.getCount() + result.getCount() <= Math.min(output.getMaxStackSize(), getMaxStackSize()));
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

    private void addAsh(ItemStack fuel, int amount) {
        Item ash;
        boolean coal = fuel.is(Items.COAL) || fuel.is(Items.COAL_BLOCK) || fuel.is(HbmPort.LIGNITE.get())
                || fuel.is(HbmPort.POWDER_LIGNITE.get()) || fuel.getTags().anyMatch(tag -> {
                    String path = tag.location().getPath();
                    return path.contains("coal") || path.contains("coke") || path.contains("lignite");
                });
        boolean wood = fuel.is(Items.CHARCOAL) || fuel.is(ItemTags.LOGS) || fuel.is(ItemTags.PLANKS)
                || fuel.is(ItemTags.SAPLINGS) || fuel.getTags().anyMatch(tag -> {
                    String path = tag.location().getPath();
                    return path.contains("wood") || path.contains("sapling") || path.contains("logs");
                });
        if (fuel.is(Items.CHARCOAL) || !coal && wood) {
            woodAsh += amount;
            if (woodAsh >= 2000 && insertAsh(HbmPort.ASH_WOOD.get())) woodAsh -= 2000;
        } else if (coal) {
            coalAsh += amount;
            if (coalAsh >= 2000 && insertAsh(HbmPort.ASH_COAL.get())) coalAsh -= 2000;
        } else {
            miscAsh += amount;
            if (miscAsh >= 2000 && insertAsh(HbmPort.ASH_MISC.get())) miscAsh -= 2000;
        }
    }
    private boolean insertAsh(Item ash) {
        ItemStack stack = items.get(3);
        if (stack.isEmpty()) { items.set(3, new ItemStack(ash)); return true; }
        if (stack.is(ash) && stack.getCount() < stack.getMaxStackSize()) { stack.grow(1); return true; }
        return false;
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize()); setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == 0 || slot == 1 && ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0; }
    @Override public int[] getSlotsForFace(Direction side) { return side == Direction.UP ? new int[]{0} : side == Direction.DOWN ? new int[]{2, 1, 3} : new int[]{1}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot >= 2; }
    @Override public void load(CompoundTag tag) {
        super.load(tag); ContainerHelper.loadAllItems(tag, items);
        burnTime = tag.getInt("BurnTime"); maxBurnTime = tag.getInt("MaxBurnTime"); progress = tag.getInt("Progress");
        woodAsh = tag.getInt("WoodAsh"); coalAsh = tag.getInt("CoalAsh"); miscAsh = tag.getInt("MiscAsh"); storedExperience = tag.getFloat("StoredExperience");
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag); ContainerHelper.saveAllItems(tag, items);
        tag.putInt("BurnTime", burnTime); tag.putInt("MaxBurnTime", maxBurnTime); tag.putInt("Progress", progress);
        tag.putInt("WoodAsh", woodAsh); tag.putInt("CoalAsh", coalAsh); tag.putInt("MiscAsh", miscAsh); tag.putFloat("StoredExperience", storedExperience);
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER)
            return handlers[side == Direction.UP ? 0 : side == Direction.DOWN ? 1 : 2].cast();
        return super.getCapability(capability, side);
    }
    @Override public void reviveCaps() { super.reviveCaps(); handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate(); }
}
