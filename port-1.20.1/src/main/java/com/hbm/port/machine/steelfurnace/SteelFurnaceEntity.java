package com.hbm.port.machine.steelfurnace;

import com.hbm.port.api.tile.IHeatSource;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.pollution.PollutionSources;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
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

/**
 * Port of {@code TileEntityFurnaceSteel}. The client-side particle block of the original is not
 * ported; pollution is the original {@code SOOT_PER_SECOND * 2} per active lane per 20 ticks.
 * The heat transfer, three processing lanes, vanilla smelting result and ore/log/tar bonus are
 * unchanged.
 */
public class SteelFurnaceEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    /** TileEntityFurnaceSteel.processTime: vanilla furnace rules at 200HU/t for 200 ticks. */
    public static final int PROCESS_TIME = 40_000;
    public static final int MAX_HEAT = 100_000;
    public static final double DIFFUSION = 0.05D;
    /** The original ore dictionary entry "anyTar"; no ported item carries it yet. */
    public static final TagKey<Item> ANY_TAR = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "tar"));

    private final NonNullList<ItemStack> items = NonNullList.withSize(6, ItemStack.EMPTY);
    public final int[] progress = new int[3];
    public final int[] bonus = new int[3];
    private final ItemStack[] lastItems = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
    public int heat;
    public boolean wasOn;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> ShortSync.low(progress[0]);
                case 1 -> ShortSync.high(progress[0]);
                case 2 -> ShortSync.low(progress[1]);
                case 3 -> ShortSync.high(progress[1]);
                case 4 -> ShortSync.low(progress[2]);
                case 5 -> ShortSync.high(progress[2]);
                case 6 -> bonus[0];
                case 7 -> bonus[1];
                case 8 -> bonus[2];
                case 9 -> ShortSync.low(heat);
                case 10 -> ShortSync.high(heat);
                case 11 -> wasOn ? 1 : 0;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 12; }
    };

    public SteelFurnaceEntity(BlockPos pos, BlockState state) { super(SteelFurnaceRegistration.STEEL_FURNACE_ENTITY.get(), pos, state); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SteelFurnaceEntity furnace) { furnace.tick(); }

    /** TileEntityFurnaceSteel.updateEntity, server side. */
    public void tick() {
        tryPullHeat();

        this.wasOn = false;
        int burn = (heat - MAX_HEAT / 3) / 10;

        for (int i = 0; i < 3; i++) {
            ItemStack input = items.get(i);

            if (input.isEmpty() || lastItems[i].isEmpty() || !ItemStack.isSameItem(input, lastItems[i])) {
                progress[i] = 0;
                bonus[i] = 0;
            }

            if (canSmelt(i)) {
                progress[i] += burn;
                heat -= burn;
                this.wasOn = true;
                if (level.getGameTime() % 20 == 0) {
                    PollutionHandler.pollute(level, this.worldPosition, PollutionType.SOOT,
                            PollutionSources.STEEL_FURNACE_SOOT);
                }
            }

            lastItems[i] = input.copy();

            if (progress[i] >= PROCESS_TIME) {
                ItemStack result = smeltResult(input);
                if (!result.isEmpty()) {
                    ItemStack output = items.get(i + 3);
                    if (output.isEmpty()) items.set(i + 3, result.copy());
                    else output.grow(result.getCount());

                    addBonus(input, i);

                    while (bonus[i] >= 100) {
                        ItemStack bonusOutput = items.get(i + 3);
                        bonusOutput.setCount(Math.min(bonusOutput.getMaxStackSize(), bonusOutput.getCount() + result.getCount()));
                        bonus[i] -= 100;
                    }

                    ItemStack consumed = items.get(i);
                    consumed.shrink(1);
                    if (consumed.isEmpty()) items.set(i, ItemStack.EMPTY);
                    progress[i] = 0;
                }
            }
        }

        setChanged();
    }

    /** TileEntityFurnaceSteel.tryPullHeat: 5% of the difference per tick, otherwise heat decay. */
    protected void tryPullHeat() {
        if (heat >= MAX_HEAT) return;

        BlockEntity below = level == null ? null : level.getBlockEntity(worldPosition.below());
        if (below instanceof IHeatSource source) {
            int diff = source.getHeatStored() - heat;
            if (diff == 0) return;

            if (diff > 0) {
                diff = (int) Math.ceil(diff * DIFFUSION);
                source.useUpHeat(diff);
                heat += diff;
                if (heat > MAX_HEAT) heat = MAX_HEAT;
                return;
            }
        }

        heat = Math.max(heat - Math.max(heat / 1000, 1), 0);
    }

    /** TileEntityFurnaceSteel.canSmelt, including the output stack size check. */
    public boolean canSmelt(int index) {
        if (heat < MAX_HEAT / 3) return false;
        ItemStack input = items.get(index);
        if (input.isEmpty()) return false;

        ItemStack result = smeltResult(input);
        if (result.isEmpty()) return false;

        ItemStack output = items.get(index + 3);
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItem(result, output)) return false;
        return result.getCount() + output.getCount() <= output.getMaxStackSize();
    }

    /** TileEntityFurnaceSteel.addBonus: 25 for ores, 50 for logs, 50 for anyTar. */
    protected void addBonus(ItemStack stack, int index) {
        if (isOre(stack)) { bonus[index] += 25; return; }
        if (stack.is(ItemTags.LOGS)) { bonus[index] += 50; return; }
        if (stack.is(ANY_TAR)) bonus[index] += 50;
    }

    private static boolean isOre(ItemStack stack) {
        for (TagKey<Item> tag : stack.getTags().toList()) {
            if (!tag.location().getNamespace().equals("forge")) continue;
            String path = tag.location().getPath();
            if (path.equals("ores") || path.startsWith("ores/")) return true;
        }
        return false;
    }

    @Nullable private SmeltingRecipe recipe(ItemStack stack) {
        if (level == null || stack.isEmpty()) return null;
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SimpleContainer(stack), level).orElse(null);
    }

    private ItemStack smeltResult(ItemStack stack) {
        SmeltingRecipe recipe = recipe(stack);
        if (recipe == null) return ItemStack.EMPTY;
        return recipe.getResultItem(level.registryAccess()).copy();
    }

    public boolean isSmeltable(ItemStack stack) { return recipe(stack) != null; }

    public ItemStack lastItem(int index) { return lastItems[index]; }
    public ContainerData data() { return data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.furnace_steel"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new SteelFurnaceMenu(id, inventory, this, data); }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize()); setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }

    /** TileEntityFurnaceSteel.isItemValidForSlot: inputs only, and only smeltable items. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot < 3 && isSmeltable(stack); }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{0, 1, 2, 3, 4, 5}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot > 2; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);

        int[] savedProgress = tag.getIntArray("progress");
        int[] savedBonus = tag.getIntArray("bonus");
        for (int i = 0; i < 3; i++) {
            progress[i] = i < savedProgress.length ? savedProgress[i] : 0;
            bonus[i] = i < savedBonus.length ? savedBonus[i] : 0;
            lastItems[i] = ItemStack.EMPTY;
        }
        heat = tag.getInt("heat");

        ListTag list = tag.getList("lastItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int index = entry.getByte("lastItem");
            if (index >= 0 && index < 3) lastItems[index] = ItemStack.of(entry);
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putIntArray("progress", progress);
        tag.putIntArray("bonus", bonus);
        tag.putInt("heat", heat);

        ListTag list = new ListTag();
        for (int i = 0; i < lastItems.length; i++) {
            if (lastItems[i].isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("lastItem", (byte) i);
            lastItems[i].save(entry);
            list.add(entry);
        }
        tag.put("lastItems", list);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() { super.reviveCaps(); handlers = SidedInvWrapper.create(this, Direction.values()); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate(); }
}
