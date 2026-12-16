package com.hbm.port.missile;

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
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code com.hbm.tileentity.bomb.TileEntityLaunchPadRusted}: the "Old Launch Pad" found in
 * the silo worldgen structure.
 *
 * <p>The original is the odd one out among the pads: four slots (released missile, launch code,
 * launch key, designator), no energy buffer, no fuel tanks and no loading sequence. A redstone
 * rising edge calls {@code launch()}, and {@code launch()} only passes when the missile is locked
 * in place ({@code missileLoaded}), the launch code and key are inserted and the designator item
 * in slot 3 reports ready coordinates. {@code missileLoaded} is never set by the block itself: the
 * silo worldgen set it while building the structure, which the port exposes through
 * {@link #setMissileLoaded(boolean)} so the same state can be created with a spawn egg, a command
 * block or a game test.</p>
 *
 * <p>Deviations, documented in {@code merge/missile3/NOTES.md}: the original launched
 * {@code EntityMissileDoomsdayRusted}, a tier 4 nuclear warhead that this stage explicitly does not
 * port. The gate below is complete and observable through {@link Result#PAYLOAD_NOT_PORTED}, but no
 * entity is spawned and nothing is consumed. The release control clears the lock only, because the
 * {@code missile_doomsday_rusted} item is not registered either. The launch smoke particles and
 * the render bounding box of the original are omitted with the other client-only effects.</p>
 */
public class LaunchPadRustedEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    public static final int SLOT_RELEASED = 0;
    public static final int SLOT_CODE = 1;
    public static final int SLOT_KEY = 2;
    public static final int SLOT_DESIGNATOR = 3;
    public static final int SLOT_COUNT = 4;
    public static final int DATA_COUNT = 1;

    /** Outcome of {@code launch()}; the first two mirror {@code BombReturnCode}. */
    public enum Result {
        /** The original would have spawned the doomsday missile. */
        LAUNCHED,
        /** Original {@code BombReturnCode.ERROR_MISSING_COMPONENT}. */
        MISSING_COMPONENT,
        /** The gate passed, but the tier 4 payload is outside this port. */
        PAYLOAD_NOT_PORTED
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private boolean missileLoaded;
    private int redstonePower;
    private int prevRedstonePower;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) { return index == 0 ? (LaunchPadRustedEntity.this.missileLoaded ? 1 : 0) : 0; }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public LaunchPadRustedEntity(BlockPos pos, BlockState state) {
        super(Missile3Registration.LAUNCH_PAD_RUSTED_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LaunchPadRustedEntity entity) {
        entity.tick();
    }

    /** {@code TileEntityLaunchPadRusted.updateEntity} server branch. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        int signal = this.redstoneSignal();
        if (signal > 0 && this.prevRedstonePower <= 0) this.launch();
        this.prevRedstonePower = signal;
        this.redstonePower = signal;
    }

    private int redstoneSignal() {
        int signal = 0;
        if (this.level.hasNeighborSignal(this.worldPosition)) signal++;
        for (int i = 0; i < PadPartBlock.count(false); i++) {
            BlockPos part = this.worldPosition.offset(PadPartBlock.offsetX(false, i), 0, PadPartBlock.offsetZ(false, i));
            if (this.level.hasNeighborSignal(part)) signal++;
        }
        return signal;
    }

    /**
     * Original {@code launch()}: launch code, launch key, designator and a locked missile, then the
     * tier 4 doomsday missile this stage does not port.
     */
    public Result launch() {
        if (!this.missileLoaded) return Result.MISSING_COMPONENT;
        if (!this.items.get(SLOT_CODE).is(Missile3Registration.LAUNCH_CODE.get())) return Result.MISSING_COMPONENT;
        if (!this.items.get(SLOT_KEY).is(Missile3Registration.LAUNCH_KEY.get())) return Result.MISSING_COMPONENT;
        ItemStack designator = this.items.get(SLOT_DESIGNATOR);
        if (!(designator.getItem() instanceof Designator item) || !item.isReady(designator)) return Result.MISSING_COMPONENT;
        int targetX = item.targetX(designator);
        int targetZ = item.targetZ(designator);
        if (this.level == null) return Result.MISSING_COMPONENT;
        MissileEntity missile = new MissileEntity(this.level, this.worldPosition.getX() + 0.5D,
                this.worldPosition.getY() + 1D, this.worldPosition.getZ() + 0.5D, targetX, targetZ,
                com.hbm.port.missile.MissileSpecialType.DOOMSDAY_RUSTED);
        this.level.addFreshEntity(missile);
        if (this.level instanceof net.minecraft.server.level.ServerLevel server) {
            com.hbm.port.sound.HbmSounds.play(server, this.worldPosition.getX() + 0.5D, this.worldPosition.getY(),
                    this.worldPosition.getZ() + 0.5D, "weapon.missileTakeOff", 2F, 1F);
        }
        this.missileLoaded = false;
        this.removeItem(SLOT_CODE, 1);
        this.setChanged();
        return Result.LAUNCHED;
    }

    /** Original {@code receiveControl("release")}: unlocks and returns the damaged doomsday missile. */
    public boolean release() {
        if (!this.missileLoaded || !this.items.get(SLOT_RELEASED).isEmpty()) return false;
        this.missileLoaded = false;
        this.items.set(SLOT_RELEASED, new ItemStack(Missile3Registration.MISSILE_DOOMSDAY_RUSTED.get()));
        this.setChanged();
        return true;
    }

    public boolean isMissileLoaded() { return this.missileLoaded; }

    public void setMissileLoaded(boolean loaded) {
        this.missileLoaded = loaded;
        this.setChanged();
    }

    public int redstonePower() { return this.redstonePower; }
    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.launch_pad_rusted"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new LaunchPadRustedMenu(id, inventory, this, this.data); }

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

    /** Original slot rules: code, key and designator only; the released-missile slot is output only. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case SLOT_CODE -> stack.is(Missile3Registration.LAUNCH_CODE.get());
            case SLOT_KEY -> stack.is(Missile3Registration.LAUNCH_KEY.get());
            case SLOT_DESIGNATOR -> stack.getItem() instanceof Designator;
            default -> false;
        };
    }

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_CODE, SLOT_KEY, SLOT_DESIGNATOR}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_RELEASED; }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.missileLoaded = tag.getBoolean("missileLoaded");
        this.redstonePower = tag.getInt("redstonePower");
        this.prevRedstonePower = tag.getInt("prevRedstonePower");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putBoolean("missileLoaded", this.missileLoaded);
        tag.putInt("redstonePower", this.redstonePower);
        tag.putInt("prevRedstonePower", this.prevRedstonePower);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            return this.handlers[side.ordinal()].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() { super.reviveCaps(); this.handlers = SidedInvWrapper.create(this, Direction.values()); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : this.handlers) handler.invalidate(); }
}
