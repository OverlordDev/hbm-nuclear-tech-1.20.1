package com.hbm.port.block.bomb.nuke;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityNukeCustom}, {@code TileEntityNukeFleija}, {@code TileEntityNukeTsar},
 * {@code TileEntityNukePrototype}, {@code TileEntityNukeSolinium}, {@code TileEntityNukeN2} and
 * {@code TileEntityNukeBalefire} in one class, selected by {@link NukeBomb2Kind}.
 *
 * <p>The container behaviour is the original one: no sided automation, every slot accepts any item
 * by hand, the stack limit is 1 only for the Tsar Bomba, and the custom name key is {@code name}.
 * The custom nuke recomputes its seven levels every tick exactly like {@code updateEntity}; the
 * balefire bomb runs the original 18,000 tick default timer, pings once per second, requires the
 * balefire egg plus either spark battery, and clears itself before the 250 block explosion.</p>
 *
 * <p>The 1.7.10 tile entities pushed state to clients with {@code networkPackNT}; the port uses
 * {@link ContainerData} slots, which the menu synchronises while it is open. The custom levels and
 * the balefire timer are also persisted by the port (the original recomputed the levels and did not
 * save the timer, so a reloaded balefire bomb restarted its countdown at zero). Documented in
 * {@code merge/bombs2/NOTES.md}.</p>
 */
public class NukeBomb2Entity extends BlockEntity implements Container, MenuProvider, ContainerData {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    private static final int DATA_SIZE = 10;
    private final NonNullList<ItemStack> items;
    private final NukeBomb2Kind kind;
    private String customName;
    private NukeCustomNuke.Levels levels = NukeCustomNuke.Levels.EMPTY;

    /** {@code TileEntityNukeBalefire.loaded}. */
    public boolean loaded;
    /** {@code TileEntityNukeBalefire.started}. */
    public boolean started;
    /** {@code TileEntityNukeBalefire.timer}, in ticks. */
    public int timer = 18000;

    public NukeBomb2Entity(BlockPos pos, BlockState state) {
        super(NukeBomb2Registration.entityType(kindOf(state)), pos, state);
        this.kind = kindOf(state);
        this.items = NonNullList.withSize(this.kind.slots(), ItemStack.EMPTY);
    }

    private static NukeBomb2Kind kindOf(BlockState state) {
        return state.getBlock() instanceof NukeBomb2Block block ? block.kind() : NukeBomb2Kind.CUSTOM;
    }

    public NukeBomb2Kind kind() { return this.kind; }

    /** {@code isReady} of the six gated bombs; the custom nuke has no arming check. */
    public boolean isReady() { return NukeBomb2Logic.isReady(this.kind, this); }

    /** {@code isFilled()}: Tsar Bomba stage 2 only. */
    public boolean isFilled() { return this.kind == NukeBomb2Kind.TSAR && NukeBomb2Logic.isFilled(this); }

    /** {@code TileEntityNukeCustom.isFalling}. */
    public boolean isFalling() {
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty() && stack.is(NukeBomb2Registration.CUSTOM_FALL.get())) return true;
        }
        return false;
    }

    /** Live custom levels; the original recomputed them in {@code updateEntity}. */
    public NukeCustomNuke.Levels levels() { return this.levels; }

    public NukeCustomNuke.Levels recompute() {
        this.levels = NukeCustomNuke.compute(this);
        return this.levels;
    }

    /** {@code isLoaded()} of the balefire bomb. */
    public boolean isLoaded() { return this.hasEgg() && this.getBattery() > 0; }

    public boolean hasEgg() {
        return this.getItem(0).is(NukeBomb2Registration.EGG_BALEFIRE.get());
    }

    /** {@code getBattery}: spark 1, trixite 2, anything else 0. */
    public int getBattery() {
        if (this.getItem(1).is(NukeBomb2Registration.BATTERY_SPARK.get())) return 1;
        if (this.getItem(1).is(NukeBomb2Registration.BATTERY_TRIXITE.get())) return 2;
        return 0;
    }

    /** The block entity ticker; only the custom nuke and the balefire bomb had tick logic. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (this.kind == NukeBomb2Kind.CUSTOM) {
            this.recompute();
        } else if (this.kind == NukeBomb2Kind.BALEFIRE) {
            this.tickBalefire();
        }
    }

    private void tickBalefire() {
        this.loaded = this.isLoaded();
        if (!this.loaded) {
            this.started = false;
            return;
        }
        if (!this.started) return;
        this.timer--;
        if (this.timer % 20 == 0) {
            this.level.playSound(null, this.worldPosition, NukeBomb2Registration.FSTBMB_PING, SoundSource.BLOCKS, 5F, 1F);
            // The balefire countdown font reads timer/loaded on the client (RenderNukeFstbmb).
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
        if (this.timer <= 0) this.explode();
    }

    /** {@code handleButtonPacket(value, meta)}: start the countdown or set 1..999 seconds. */
    public boolean button(int id) {
        if (this.kind != NukeBomb2Kind.BALEFIRE) return false;
        if (id == 0) {
            if (!this.isLoaded()) return false;
            if (this.level != null) {
                this.level.playSound(null, this.worldPosition, NukeBomb2Registration.FSTBMB_START,
                        SoundSource.BLOCKS, 5F, 1F);
            }
            this.started = true;
            if (this.level != null && !this.level.isClientSide) {
                this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
            }
            return true;
        }
        if (id >= 1001 && id <= 1999) {
            this.timer = (id - 1000) * 20;
            if (this.level != null && !this.level.isClientSide) {
                this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
            }
            return true;
        }
        return false;
    }

    /** {@code TileEntityNukeBalefire.explode()}. */
    public void explode() {
        this.explodeWithEffects();
    }

    /** The same explosion, returning the spawned entities for the contract tests. */
    public List<Entity> explodeWithEffects() {
        for (int i = 0; i < this.items.size(); i++) this.items.set(i, ItemStack.EMPTY);
        List<Entity> spawned = List.of();
        if (this.level != null && !this.level.isClientSide) {
            this.level.removeBlock(this.worldPosition, false);
            spawned = NukeBomb2Effects.balefire(this.level, this.worldPosition.getX() + 0.5D,
                    this.worldPosition.getY() + 0.5D, this.worldPosition.getZ() + 0.5D,
                    NukeCustomNuke.BALEFIRE_RADIUS);
        }
        this.setChanged();
        return spawned;
    }

    /** {@code getMinutes()}: {@code timer / 1200} padded to two digits. */
    public String getMinutes() {
        String mins = "" + (this.timer / 1200);
        return mins.length() == 1 ? "0" + mins : mins;
    }

    /** {@code getSeconds()}: {@code (timer / 20) % 60} padded to two digits. */
    public String getSeconds() {
        String mins = "" + ((this.timer / 20) % 60);
        return mins.length() == 1 ? "0" + mins : mins;
    }

    public String customName() { return this.customName; }
    public void setCustomName(String name) { this.customName = name; this.setChanged(); }

    /** {@code clearSlots}. */
    public void clearSlots() {
        for (int i = 0; i < this.items.size(); i++) this.items.set(i, ItemStack.EMPTY);
        this.setChanged();
    }

    /* ------------------------------------------------------------------ container */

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

    /** {@code getInventoryStackLimit}: 1 for the Tsar Bomba, 64 otherwise. */
    @Override public int getMaxStackSize() { return this.kind.stackLimit(); }

    /**
     * The GUI must accept components. 1.20.1 routes slot validation through
     * {@code Container.canPlaceItem}, while 1.7.10 kept {@code isItemValidForSlot} for hoppers only;
     * automation stays locked out because the port exposes no item handler capability.
     */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return true; }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.clearSlots(); }

    /* ------------------------------------------------------------------ menu */

    @Override public Component getDisplayName() {
        return this.customName != null && !this.customName.isEmpty()
                ? Component.literal(this.customName)
                : Component.translatable(this.kind.titleKey());
    }

    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new NukeBomb2Menu(id, inventory, this, this.kind, this);
    }

    /* ------------------------------------------------------------------ data slots */

    @Override public int getCount() { return DATA_SIZE; }

    @Override public int get(int index) {
        return switch (index) {
            case 0 -> Float.floatToRawIntBits(this.levels.tnt());
            case 1 -> Float.floatToRawIntBits(this.levels.nuke());
            case 2 -> Float.floatToRawIntBits(this.levels.hydro());
            case 3 -> Float.floatToRawIntBits(this.levels.amat());
            case 4 -> Float.floatToRawIntBits(this.levels.dirty());
            case 5 -> Float.floatToRawIntBits(this.levels.schrab());
            case 6 -> Float.floatToRawIntBits(this.levels.euph());
            case 7 -> this.timer;
            case 8 -> this.started ? 1 : 0;
            case 9 -> this.loaded ? 1 : 0;
            default -> 0;
        };
    }

    @Override public void set(int index, int value) { }

    /* ------------------------------------------------------------------ nbt */

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        if (this.customName != null) tag.putString("name", this.customName);
        tag.putInt("timer", this.timer);
        tag.putBoolean("started", this.started);
        tag.putBoolean("loaded", this.loaded);
        tag.putFloat("tnt", this.levels.tnt());
        tag.putFloat("nuke", this.levels.nuke());
        tag.putFloat("hydro", this.levels.hydro());
        tag.putFloat("amat", this.levels.amat());
        tag.putFloat("dirty", this.levels.dirty());
        tag.putFloat("schrab", this.levels.schrab());
        tag.putFloat("euph", this.levels.euph());
    }

    /** The persistent save doubles as the client sync tag (balefire timer/loaded/started). */
    @Override public CompoundTag getUpdateTag() { return this.saveWithoutMetadata(); }

    @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.customName = tag.contains("name") ? tag.getString("name") : null;
        this.timer = tag.contains("timer") ? tag.getInt("timer") : 18000;
        this.started = tag.getBoolean("started");
        this.loaded = tag.getBoolean("loaded");
        if (this.kind == NukeBomb2Kind.CUSTOM) this.recompute();
    }
}
