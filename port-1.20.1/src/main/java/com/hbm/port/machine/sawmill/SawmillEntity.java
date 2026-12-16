package com.hbm.port.machine.sawmill;

import com.hbm.port.api.tile.IHeatSource;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code TileEntitySawmill}. The sawblade projectile, the overspeed damage and the
 * particles/sounds of the original are not ported, so {@link #hasBlade} stays true unless NBT
 * says otherwise; it is kept for compatibility. Heat is the per-tick TU/t of the original and
 * is cleared at the end of every tick, exactly like {@code updateEntity}.
 */
public class SawmillEntity extends BlockEntity implements WorldlyContainer {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 1, worldPosition.getY(), worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 2, worldPosition.getZ() + 2);
    }

    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int SLOT_SECONDARY = 2;
    public static final int PROCESSING_TIME = 600;
    public static final double DIFFUSION = 0.1D;

    private final NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
    public int heat;
    public int progress;
    public boolean hasBlade = true;
    private int warnCooldown;
    private int overspeed;
    /** Client-side saw animation (original {@code spin}/{@code lastSpin}). */
    public float spin;
    public float lastSpin;
    private int syncedHeat;
    private final CraftingContainer craftingInventory = new SingleSlotCrafting();
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    public SawmillEntity(BlockPos pos, BlockState state) { super(SawmillRegistration.SAWMILL_ENTITY.get(), pos, state); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SawmillEntity sawmill) { sawmill.tick(); }

    public static void clientTick(Level level, BlockPos pos, BlockState state, SawmillEntity sawmill) { sawmill.clientTick(); }

    /** Original client {@code updateEntity} branch: momentum from the synced heat, wrapped 360. */
    public void clientTick() {
        float momentum = this.heat * 25F / 300F;
        this.lastSpin = this.spin;
        this.spin += momentum;
        if (this.spin >= 360F) {
            this.spin -= 360F;
            this.lastSpin -= 360F;
        }
    }

    /** TileEntitySawmill.updateEntity, server side. */
    public void tick() {
        if (hasBlade) {
            tryPullHeat();
            if (warnCooldown > 0) warnCooldown--;

            if (heat >= 100) {
                ItemStack result = getOutput(items.get(SLOT_INPUT));

                if (!result.isEmpty()) {
                    progress += heat / 10;

                    if (progress >= PROCESSING_TIME) {
                        progress = 0;
                        items.set(SLOT_INPUT, ItemStack.EMPTY);
                        items.set(SLOT_OUTPUT, result);

                        if (level != null && level.random.nextFloat() < sawdustChance(result)) {
                            items.set(SLOT_SECONDARY, new ItemStack(SawmillRegistration.POWDER_SAWDUST.get()));
                        }

                        setChanged();
                    }
                } else {
                    this.progress = 0;
                }
            } else {
                this.progress = 0;
            }

            if (heat > 300) {
                overspeed++;
                if (overspeed > 60 && warnCooldown == 0) {
                    warnCooldown = 100;
                    if (level != null) {
                        com.hbm.port.sound.HbmSounds.play(level, worldPosition.getX() + 0.5D,
                                worldPosition.getY() + 1D, worldPosition.getZ() + 0.5D,
                                "block.warnOverspeed", 2F, 1F);
                    }
                }
                if (overspeed > 300) {
                    hasBlade = false;
                    if (level != null) {
                        double x = worldPosition.getX() + 0.5D, y = worldPosition.getY() + 1D,
                                z = worldPosition.getZ() + 0.5D;
                        level.explode(null, x, y, z, 5F, false, Level.ExplosionInteraction.NONE);
                        Direction facing = getBlockState().hasProperty(SawmillBlock.FACING)
                                ? getBlockState().getValue(SawmillBlock.FACING) : Direction.NORTH;
                        int orientation = facing.ordinal();
                        com.hbm.port.entity.fx.SawbladeEntity blade = new com.hbm.port.entity.fx.SawbladeEntity(
                                level, x + facing.getStepX(), y, z + facing.getStepZ()).setOrientation(orientation);
                        Direction rot = facing.getCounterClockWise();
                        blade.setDeltaMovement(rot.getStepX(), 1D + (heat - 100) * 0.0001D, rot.getStepZ());
                        level.addFreshEntity(blade);
                    }
                    setChanged();
                }
            } else {
                overspeed = 0;
            }
        } else {
            overspeed = 0;
            warnCooldown = 0;
        }

        if (level != null && !level.isClientSide && (this.heat != 0 || this.syncedHeat != 0)) {
            this.syncedHeat = this.heat;
            level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
        this.heat = 0;
    }

    /** TileEntitySawmill.tryPullHeat: 10% of the stored heat, otherwise the decay. */
    protected void tryPullHeat() {
        BlockEntity below = level == null ? null : level.getBlockEntity(worldPosition.below());

        if (below instanceof IHeatSource source) {
            int heatSrc = (int) (source.getHeatStored() * DIFFUSION);

            if (heatSrc > 0) {
                source.useUpHeat(heatSrc);
                this.heat += heatSrc;
                return;
            }
        }

        this.heat = Math.max(this.heat - Math.max(this.heat / 1000, 1), 0);
    }

    /**
     * TileEntitySawmill.getOutput: stickWood becomes sawdust, logWood is sawed with the 1 x 1
     * crafting recipes (4 planks become 6), plankWood becomes 6 sticks, treeSapling one stick.
     */
    public ItemStack getOutput(ItemStack input) {
        if (input.isEmpty()) return ItemStack.EMPTY;

        if (input.is(Tags.Items.RODS_WOODEN)) return new ItemStack(SawmillRegistration.POWDER_SAWDUST.get());

        if (input.is(ItemTags.LOGS)) {
            craftingInventory.setItem(0, input);
            if (level != null) {
                CraftingRecipe recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, craftingInventory, level).orElse(null);
                if (recipe != null) {
                    ItemStack out = recipe.assemble(craftingInventory, level.registryAccess()).copy();
                    if (!out.isEmpty()) {
                        out.setCount(out.getCount() * 6 / 4);
                        return out;
                    }
                }
            }
        }

        if (input.is(ItemTags.PLANKS)) return new ItemStack(Items.STICK, 6);
        if (input.is(ItemTags.SAPLINGS)) return new ItemStack(Items.STICK, 1);

        return ItemStack.EMPTY;
    }

    /** The original bonus roll: 10% for sticks, 50% for anything else, none for sawdust itself. */
    public static float sawdustChance(ItemStack result) {
        if (result.is(SawmillRegistration.POWDER_SAWDUST.get())) return 0F;
        return result.is(Items.STICK) ? 0.1F : 0.5F;
    }

    /**
     * MachineSawmill.onBlockActivated: refit a missing blade, hand out the two output slots, or
     * insert a single valid item into the input slot.
     */
    public static InteractionResult interact(SawmillEntity sawmill, Player player, InteractionHand hand) {
        Level level = sawmill.level;
        if (level == null) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);

        if (!sawmill.hasBlade && held.is(SawmillRegistration.SAWBLADE.get())) {
            if (!level.isClientSide) {
                held.shrink(1);
                if (held.isEmpty()) player.setItemInHand(hand, ItemStack.EMPTY);
                sawmill.hasBlade = true;
                sawmill.setChanged();
                sawmill.level.sendBlockUpdated(sawmill.worldPosition, sawmill.getBlockState(), sawmill.getBlockState(), 2);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!sawmill.items.get(SLOT_OUTPUT).isEmpty() || !sawmill.items.get(SLOT_SECONDARY).isEmpty()) {
            if (!level.isClientSide) {
                for (int i = SLOT_OUTPUT; i <= SLOT_SECONDARY; i++) {
                    ItemStack stack = sawmill.items.get(i);
                    if (stack.isEmpty()) continue;
                    if (!player.getInventory().add(stack.copy())) player.drop(stack.copy(), false);
                    sawmill.items.set(i, ItemStack.EMPTY);
                }
                player.inventoryMenu.broadcastChanges();
                sawmill.setChanged();
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (sawmill.items.get(SLOT_INPUT).isEmpty() && !held.isEmpty() && !sawmill.getOutput(held).isEmpty()) {
            if (!level.isClientSide) {
                ItemStack input = held.copy();
                input.setCount(1);
                sawmill.items.set(SLOT_INPUT, input);
                held.shrink(1);
                if (held.isEmpty()) player.setItemInHand(hand, ItemStack.EMPTY);
                player.inventoryMenu.broadcastChanges();
                sawmill.setChanged();
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize()); setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }

    /** TileEntitySawmill.isItemValidForSlot: input only, single item, empty machine, valid output. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_INPUT && items.get(SLOT_INPUT).isEmpty() && items.get(SLOT_OUTPUT).isEmpty()
                && items.get(SLOT_SECONDARY).isEmpty() && stack.getCount() == 1 && !getOutput(stack).isEmpty();
    }

    /** TileEntitySawmill.canExtractItem: slots 1 and 2 only. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_INPUT, SLOT_OUTPUT, SLOT_SECONDARY}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot > SLOT_INPUT; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        this.heat = tag.getInt("heat");
        this.progress = tag.getInt("progress");
        this.hasBlade = tag.getBoolean("hasBlade");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("heat", heat);
        tag.putInt("progress", progress);
        tag.putBoolean("hasBlade", hasBlade);
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.load(packet.getTag());
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() { super.reviveCaps(); handlers = SidedInvWrapper.create(this, Direction.values()); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate(); }

    /** InventoryCraftingAuto(1, 1) of the original; only the one slot that matching reads. */
    private static final class SingleSlotCrafting implements CraftingContainer {
        private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);

        @Override public int getWidth() { return 1; }
        @Override public int getHeight() { return 1; }
        @Override public List<ItemStack> getItems() { return items; }
        @Override public int getContainerSize() { return 1; }
        @Override public boolean isEmpty() { return items.get(0).isEmpty(); }
        @Override public ItemStack getItem(int slot) { return items.get(slot); }
        @Override public ItemStack removeItem(int slot, int count) { return ContainerHelper.removeItem(items, slot, count); }
        @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
        @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); }
        @Override public void setChanged() { }
        @Override public boolean stillValid(Player player) { return true; }
        @Override public void clearContent() { items.clear(); }
        @Override public void fillStackedContents(StackedContents contents) { contents.accountSimpleStack(items.get(0)); }
    }
}
