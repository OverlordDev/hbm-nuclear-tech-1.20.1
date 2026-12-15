package com.hbm.port.block.pile;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class DeviceEntity extends BlockEntity implements WorldlyContainer, IFluidStandardReceiver {
    final HbmFluidTank tank = new HbmFluidTank(HbmFluids.AIR, 4000).withPressure(1);
    ItemStack stack = ItemStack.EMPTY;
    double travel, target;
    double previous;
    float fan, lastFan;
    boolean loading, wasRedstone, active;
    int delay;

    DeviceEntity(BlockPos p, BlockState s) { super(PileRegistration.MACHINE.get(), p, s); }
    int type() { return getBlockState().getValue(PileDevice.META) / 4; }
    Direction facing() { return Direction.from3DDataValue(getBlockState().getValue(PileDevice.META) % 4 + 2); }

    void tick() {
        if (level.isClientSide) {
            lastFan = fan;
            if (active) fan += 45;
            if (fan >= 360) {
                lastFan -= 360;
                fan -= 360;
            }
            previous = travel;
            travel = target;
            return;
        }
        boolean oldActive = active, oldPower = wasRedstone;
        double oldTravel = travel;
        Direction d = facing();
        BlockPos p = type() == 2 ? worldPosition.below() : worldPosition.relative(d.getOpposite());
        Simulation sim = level.getBlockEntity(p) instanceof PileEntity e ? e.controller() : null;
        Simulation.Bore bore = sim == null ? null : sim.find(type(), p);
        boolean powered = level.hasSignal(worldPosition.relative(d), d.getOpposite());
        if (type() == 0) {
            if (powered && !wasRedstone && delay <= 0 && travel <= 0) loading = true;
            if (delay > 0) delay--;
            else if (loading) {
                if (travel == 0) bolt(1);
                travel += 1D / 7;
                if (travel >= 1) {
                    travel = 1;
                    loading = false;
                    delay = 5;
                }
            } else {
                if (travel == 1) {
                    bolt(0.75F);
                    if (bore != null) {
                        bore.push(stack);
                        stack = ItemStack.EMPTY;
                    }
                }
                travel = Math.max(0, travel - 1D / 7);
            }
        } else if (type() == 1) {
            int amount = bore == null ? 0 : Math.min(tank.getFill(), 1000 - bore.air);
            active = amount > 0;
            if (active) {
                tank.setFill(tank.getFill() - amount);
                bore.air += amount;
                sim.owner.setChanged();
            }
        } else {
            if (bore != null) {
                bore.control = travel;
                travel += Mth.clamp(target - travel, -1D / 60, 1D / 60);
                sim.owner.setChanged();
            }
            if (powered != wasRedstone) target = powered ? 1 : 0;
        }
        wasRedstone = powered;
        if (oldTravel != travel || oldActive != active) sync();
        else if (oldPower != powered || delay > 0 || active) setChanged();
    }

    void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag() {
        CompoundTag n = new CompoundTag();
        n.putDouble("motion", travel);
        n.putBoolean("active", active);
        if (!stack.isEmpty()) n.put("stack", stack.save(new CompoundTag()));
        return n;
    }

    private void bolt(float pitch) {
        HbmSounds.play(level, worldPosition.getX()+0.5, worldPosition.getY()+0.5, worldPosition.getZ()+0.5, "weapon.reload.boltOpen", 1, pitch);
    }

    @Override public boolean isLoaded() { return !isRemoved(); }
    @Override public boolean canConnect(HbmFluid fluid, Direction side) { return type() == 1 && fluid == HbmFluids.AIR && side == facing(); }
    @Override public HbmFluidTank[] getAllTanks() { return type() == 1 ? new HbmFluidTank[]{tank} : HbmFluidTank.EMPTY_ARRAY; }
    @Override public HbmFluidTank[] getReceivingTanks() { return getAllTanks(); }
    @Override public long transferFluid(HbmFluid fluid, int pressure, long amount) {
        long remaining = IFluidStandardReceiver.super.transferFluid(fluid, pressure, amount);
        if (remaining != amount) setChanged();
        return remaining;
    }
    @Override public int getContainerSize() { return type() == 0 ? 1 : 0; }
    @Override public int getMaxStackSize() { return 1; }
    @Override public int[] getSlotsForFace(Direction d) { return type() == 0 ? new int[]{0} : new int[0]; }
    @Override public boolean canPlaceItem(int i, ItemStack s) { return type() == 0 && s.getItem() instanceof Rod.RodItem; }
    @Override public boolean canPlaceItemThroughFace(int i, ItemStack s, Direction d) { return canPlaceItem(i, s); }
    @Override public boolean canTakeItemThroughFace(int i, ItemStack s, Direction d) { return false; }
    @Override public boolean stillValid(Player player) { return false; }
    @Override public boolean isEmpty() { return stack.isEmpty(); }
    @Override public ItemStack getItem(int i) { return stack; }
    @Override public void setItem(int i, ItemStack s) { stack = s; sync(); }
    @Override public ItemStack removeItem(int i, int count) { return count == 1 ? stack.split(1) : ItemStack.EMPTY; }
    @Override public ItemStack removeItemNoUpdate(int i) { return ItemStack.EMPTY; }
    @Override public void clearContent() { setItem(0, ItemStack.EMPTY); }

    @Override protected void saveAdditional(CompoundTag n) {
        super.saveAdditional(n);
        if (type() == 1) tank.writeToNBT(n, "t");
        else {
            n.putDouble("level", travel);
            n.putBoolean("wasRedstone", wasRedstone);
            if (type() == 2) n.putDouble("targetLevel", target);
            else {
                n.putBoolean("loading", loading);
                n.putInt("delay", delay);
                if (!stack.isEmpty()) n.put("stack", stack.save(new CompoundTag()));
            }
        }
    }

    @Override public void load(CompoundTag n) {
        super.load(n);
        if (n.contains("motion")) {
            target = n.getDouble("motion");
            active = n.getBoolean("active");
            stack = n.contains("stack") ? ItemStack.of(n.getCompound("stack")) : ItemStack.EMPTY;
            return;
        }
        if (type() == 1) tank.readFromNBT(n, "t");
        travel = n.getDouble("level");
        target = n.getDouble("targetLevel");
        wasRedstone = n.getBoolean(n.contains("wasRedstone") ? "wasRedstone" : "redstone");
        loading = n.getBoolean("loading");
        delay = n.getInt("delay");
        stack = n.contains("stack") ? ItemStack.of(n.getCompound("stack")) : ItemStack.EMPTY;
    }
}
