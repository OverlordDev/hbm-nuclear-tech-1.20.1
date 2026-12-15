package com.hbm.port.block.machines7;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.block.machines7.Machines7Registration.Kind;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.item.ItemStamp;
import com.hbm.port.machine.satellite.SatDockEntity;
import com.hbm.port.machine.satellite.SatelliteBase;
import com.hbm.port.machine.satellite.SatelliteDriveType;
import com.hbm.port.machine.satellite.SatellitePartEntity;
import com.hbm.port.machine.satellite.SatelliteSavedData;
import com.hbm.port.sound.HbmSounds;
import java.lang.reflect.Method;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import net.minecraftforge.registries.ForgeRegistries;

final class MachineEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IEnergyReceiver, IFluidStandardTransceiver, IFluidCopiable{
    final Kind kind;
    final NonNullList<ItemStack> slots;
    final HbmFluidTank[] tanks;
    final int[] exposed;
    long power, maxPower;
    double press, progress;
    int extend, delay, pulse;
    boolean retract, lastState, lock, processing, active;
    String name = "";
    Computation recipe;
    private LazyOptional<IItemHandler> handler = LazyOptional.of(() -> new SidedInvWrapper(this, Direction.UP));

    MachineEntity(BlockPos pos, BlockState state) {
        super(Machines7Registration.ENTITY.get(), pos, state);
        kind = ((MachineBlock) state.getBlock()).kind;
        slots = NonNullList.withSize(kind.slots, ItemStack.EMPTY);
        exposed = IntStream.range(kind == Kind.COMPUTER ? 2 : 0, kind.slots).toArray();
        maxPower = kind == Kind.COMPUTER ? 100000 : kind == Kind.PRESS ? 50000 : 0;
        retract = kind == Kind.INSERTER;
        tanks = switch (kind) {
            case DRUM -> new HbmFluidTank[]{new HbmFluidTank(HbmFluids.WASTEFLUID, 16000), new HbmFluidTank(HbmFluids.WASTEGAS, 16000)};
            case COMPUTER -> new HbmFluidTank[]{new HbmFluidTank(HbmFluids.NONE, 4000), new HbmFluidTank(HbmFluids.NONE, 4000)};
            default -> HbmFluidTank.EMPTY_ARRAY;
        };
    }

    static void tick(Level l, BlockPos p, BlockState s, MachineEntity m) {
        if (l.isClientSide) {
            if (m.kind == Kind.SIREN) SirenSound.update(m);
            return;
        }
        switch (m.kind) {
            case PRESS -> ConveyorPress.run(m, l, p);
            case DRUM -> Drum.run(m, l, p, l.random);
            case COMPUTER -> Computation.run(m, l.random);
            case INSERTER -> m.insert();
            case SIREN -> m.siren(l.hasNeighborSignal(p));
            case TAPE -> {
                if (l.getGameTime() % 10 != 0) return;
                BlockEntity adjacent = l.getBlockEntity(p.relative(s.getValue(MachineBlock.FACE).getOpposite()));
                if (adjacent instanceof SatellitePartEntity part) adjacent = part.coreEntity();
                if (adjacent instanceof SatDockEntity dock) m.exchange(dock.linkedSatellite());
            }
        }
    }
    void exchange(SatelliteBase satellite) {
        if (satellite == null || !satellite.hasData(level)) return;
        for (int i = 0; i < 12; i++) {
            if (!(getItem(i).getItem() instanceof Media.Drive d)) continue;
            SatelliteDriveType out = satellite.getOutputData(SatelliteDriveType.byOrdinal(d.type.ordinal()));
            if (out == null) continue;
            satellite.consumeData();
            setItem(i, Media.values()[out.ordinal()].stack(1));
            SatelliteSavedData.get(level).setDirty();
            return;
        }
    }
    Track track() { return getItem(0).getItem() instanceof Track.Cassette c ? c.track : null; }
    void siren(boolean powered) {
        Track t = track();
        boolean old = active;
        active = t != null && t.type.equals("LOOP") && powered;
        if (t != null && !t.type.equals("LOOP")) {
            if (!lock && powered) { pulse++; setChanged(); }
            lock = powered;
        }
        if (old != active) setChanged();
    }
    void signal() {
        BlockPos front = worldPosition.relative(getBlockState().getValue(MachineBlock.FACE));
        if (level.getBlockState(front).isRedstoneConductor(level, front)) return;
        boolean high = level.hasNeighborSignal(worldPosition);
        if (high && !lastState && extend <= 0) retract = false;
        if (high != lastState) { lastState = high; setChanged(); }
    }
    void insert() {
        if (delay > 0) { delay--; return; }
        if (retract) {
            if (extend <= 0) return;
            extend--;
        } else if (++extend >= 25) {
            HbmSounds.play(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), "block.pressOperate", 1, 1.5F);
            Direction d = getBlockState().getValue(MachineBlock.FACE);
            BlockPos target = worldPosition.relative(d, 2);
            if (!isEmpty() && pushChannel(level.getBlockState(target).getBlock(), target, d)) removeItem(0, 1);
            retract = true;
            delay = 5;
        }
        setChanged();
    }
    // Channel's public insertion API is on a package-private block class in the pile slice.
    private boolean pushChannel(Block b, BlockPos target, Direction d) {
        if (!b.getClass().getPackageName().equals("com.hbm.port.block.pile")) return false;
        try {
            Method push = b.getClass().getMethod("insertItem", Level.class, BlockPos.class, Direction.class, ItemStack.class);
            push.setAccessible(true);
            return (boolean) push.invoke(b, level, target, d, getItem(0));
        } catch (NoSuchMethodException ignored) { return false; }
        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    @Override public boolean isLoaded() { return level != null && !isRemoved() && level.hasChunkAt(worldPosition); }
    @Override public boolean canConnect(Direction side) { return kind == Kind.COMPUTER || kind == Kind.PRESS && side != Direction.DOWN; }
    @Override public boolean canConnect(HbmFluid type, Direction side) { return tanks.length != 0; }
    @Override public long getPower() { return power; }
    @Override public long getMaxPower() { return maxPower; }
    @Override public void setPower(long value) { power = Math.max(0, Math.min(value, maxPower)); setChanged(); }
    @Override public HbmFluidTank[] getAllTanks() { return tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return kind == Kind.COMPUTER ? new HbmFluidTank[]{tanks[0]} : HbmFluidTank.EMPTY_ARRAY; }
    @Override public HbmFluidTank[] getSendingTanks() { return kind == Kind.COMPUTER ? new HbmFluidTank[]{tanks[1]} : tanks; }

    /// COPY TOOL ///

    /** Only the storage drum was copiable in the original, and paste was a no-op (sender). */
    @Override public int[] getFluidIDToCopy() {
        return kind == Kind.DRUM ? IFluidCopiable.super.getFluidIDToCopy() : new int[0];
    }

    @Override public HbmFluidTank getTankToPaste() { return null; }

    @Override public CompoundTag getSettings(Level level, BlockPos pos) {
        return kind == Kind.DRUM ? IFluidCopiable.super.getSettings(level, pos) : null;
    }
    @Override public long transferFluid(HbmFluid type, int pressure, long amount) {
        long left = IFluidStandardTransceiver.super.transferFluid(type, pressure, amount);
        if (left != amount) setChanged();
        return left;
    }
    @Override public void useUpFluid(HbmFluid type, int pressure, long amount) {
        IFluidStandardTransceiver.super.useUpFluid(type, pressure, amount);
        setChanged();
    }
    @Override public int getContainerSize() { return slots.size(); }
    @Override public int getMaxStackSize() { return kind == Kind.TAPE || kind == Kind.DRUM || kind == Kind.INSERTER ? 1 : 64; }
    @Override public boolean isEmpty() { return slots.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return slots.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack s = ContainerHelper.removeItem(slots, slot, count);
        if (!s.isEmpty()) setChanged();
        return s;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(slots, slot); }
    @Override public void setItem(int slot, ItemStack s) {
        if (s.getCount() > getMaxStackSize()) s.setCount(getMaxStackSize());
        slots.set(slot, s);
        setChanged();
    }
    @Override public void clearContent() { slots.clear(); setChanged(); }
    @Override public boolean stillValid(Player player) {
        return kind != Kind.INSERTER && Container.stillValidBlockEntity(this, player, kind == Kind.SIREN ? 8 : 12);
    }
    @Override public int[] getSlotsForFace(Direction side) { return exposed; }
    @Override public boolean canPlaceItem(int i, ItemStack s) {
        return switch (kind) {
            case PRESS -> s.getItem() instanceof ItemStamp;
            case COMPUTER -> i == 0 ? s.getItem() instanceof IBatteryItem : i == 1 ? s.is(ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "blueprints")))
                    : recipe != null && recipe.accepts(i, s);
            case DRUM -> Drum.rule(s) != null && Drum.rule(s).automated();
            case TAPE -> s.getItem() instanceof Media.Drive;
            case SIREN -> false;
            case INSERTER -> true;
        };
    }
    @Override public boolean canPlaceItemThroughFace(int i, ItemStack s, Direction d) { return canPlaceItem(i, s); }
    @Override public boolean canTakeItemThroughFace(int i, ItemStack s, Direction d) {
        return switch (kind) {
            case COMPUTER -> i >= 5 || i >= 2 && !s.isEmpty() && !canPlaceItem(i, s);
            case DRUM -> Drum.extract(s);
            case TAPE -> Media.indicator(s) != 2;
            case INSERTER -> true;
            default -> false;
        };
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        return cap == ForgeCapabilities.ITEM_HANDLER && !isRemoved() ? handler.cast() : super.getCapability(cap, side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); handler.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); handler = LazyOptional.of(() -> new SidedInvWrapper(this, Direction.UP)); }
    @Override public Component getDisplayName() { return name.isEmpty() ? kind.block().getName() : Component.literal(name); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) { return new MachineMenu(id, inv, this); }
    @Override public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide && !isRemoved()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (kind == Kind.INSERTER) {
            tag.putInt("extend", extend);
            tag.putBoolean("retract", retract);
            tag.putBoolean("state", lastState);
            if (!isEmpty()) tag.put("stack", getItem(0).save(new CompoundTag()));
        } else ContainerHelper.saveAllItems(tag, slots);
        if (!name.isEmpty()) tag.putString("name", name);
        if (maxPower > 0) tag.putLong("power", power);
        if (kind == Kind.PRESS) tag.putDouble("press", press);
        if (kind == Kind.COMPUTER) {
            tag.putLong("maxPower", maxPower);
            tag.putDouble("progress0", progress);
            tag.putString("recipe0", recipe == null ? "null" : recipe.name());
            tag.putBoolean("restrictedMode", false);
        }
        if (tanks.length > 0) {
            tanks[0].writeToNBT(tag, kind == Kind.DRUM ? "liquid" : "i");
            tanks[1].writeToNBT(tag, kind == Kind.DRUM ? "gas" : "o");
        }
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        slots.clear();
        if (kind == Kind.INSERTER) {
            extend = tag.getInt("extend");
            retract = tag.getBoolean("retract");
            lastState = tag.getBoolean("state");
            if (tag.contains("stack")) slots.set(0, ItemStack.of(tag.getCompound("stack")));
        } else ContainerHelper.loadAllItems(tag, slots);
        name = tag.getString("name");
        power = tag.getLong("power");
        press = tag.getDouble("press");
        if (kind == Kind.COMPUTER) {
            maxPower = tag.getLong("maxPower");
            progress = tag.getDouble("progress0");
            recipe = Computation.RECIPES.stream().filter(r -> r.name().equals(tag.getString("recipe0"))).findFirst().orElse(null);
        }
        if (tanks.length > 0) {
            tanks[0].readFromNBT(tag, kind == Kind.DRUM ? "liquid" : "i");
            tanks[1].readFromNBT(tag, kind == Kind.DRUM ? "gas" : "o");
        }
        active = tag.getBoolean("active");
        processing = tag.getBoolean("processing");
        pulse = tag.getInt("pulse");
    }
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = saveWithoutMetadata();
        tag.putBoolean("active", active);
        tag.putBoolean("processing", processing);
        tag.putInt("pulse", pulse);
        return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public AABB getRenderBoundingBox() {
        return switch (kind) {
            case COMPUTER -> new AABB(worldPosition).inflate(8);
            case PRESS -> new AABB(worldPosition).expandTowards(0, 2, 0).inflate(1, 0, 1);
            case INSERTER -> new AABB(worldPosition).minmax(new AABB(worldPosition.relative(getBlockState().getValue(MachineBlock.FACE))));
            default -> new AABB(worldPosition);
        };
    }
}
