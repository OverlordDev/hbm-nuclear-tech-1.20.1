package com.hbm.port.block.pa;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.block.pa.PARegistration.Coil;
import com.hbm.port.block.pa.PARegistration.Kind;
import com.hbm.port.block.pa.Particle.PAState;
import com.hbm.port.block.pa.Particle.Recipe;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.battery.BatteryEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class PAEntity extends BlockEntity implements MenuProvider, WorldlyContainer, IEnergyReceiver, IFluidStandardTransceiver {
    public static final int momentumGain = 100, defocusGain = 100, focusGain = 100;
    public static final float KELVIN = 273, temperature_target = KELVIN - 150, temp_change_per_mb = 0.5F,
            temp_passive_heating = 2.5F, temp_change_max = 5 + temp_passive_heating;
    public final Kind kind;
    public final HbmFluidTank[] coolantTanks;
    final NonNullList<ItemStack> items;
    public long power;
    public float temperature = KELVIN + 20;
    public int dirLower, dirUpper, dirRedstone, threshold, lastSpeed, debugSpeed;
    public boolean window, didPass;
    public float light, prevLight;
    public PAState state = PAState.IDLE;
    public Particle particle;

    public PAEntity(BlockPos pos, BlockState block) {
        super(((PABlock) block.getBlock()).kind.entity.get(), pos, block);
        kind = ((PABlock) block.getBlock()).kind;
        items = NonNullList.withSize(kind.slots, ItemStack.EMPTY);
        coolantTanks = kind == Kind.BEAMLINE ? HbmFluidTank.EMPTY_ARRAY : new HbmFluidTank[]{
                new HbmFluidTank(HbmFluids.PERFLUOROMETHYL_COLD, 4000), new HbmFluidTank(HbmFluids.PERFLUOROMETHYL, 4000)};
    }

    @Override public long getPower() { return power; }
    @Override public void setPower(long value) { power = value; setChanged(); }
    @Override public long getMaxPower() { return kind.capacity; }
    @Override public boolean isLoaded() { return level != null && !isRemoved(); }
    @Override public boolean canConnect(Direction side) {
        return kind != Kind.BEAMLINE && side != null && (kind != Kind.DIPOLE || side.getAxis().isVertical());
    }
    @Override public boolean canConnect(HbmFluid type, Direction side) { return canConnect(side); }
    @Override public HbmFluidTank[] getAllTanks() { return coolantTanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return kind == Kind.BEAMLINE ? coolantTanks : new HbmFluidTank[]{coolantTanks[0]}; }
    @Override public HbmFluidTank[] getSendingTanks() { return kind == Kind.BEAMLINE ? coolantTanks : new HbmFluidTank[]{coolantTanks[1]}; }
    public boolean isCool() { return temperature <= temperature_target; }
    public Direction beam() { return getBlockState().getValue(PABlock.FACING).getCounterClockWise(); }

    void tick() {
        if (kind == Kind.BEAMLINE) {
            if (level.isClientSide) {
                prevLight = light;
                if (light > 0) light -= 0.25F;
            } else if (didPass) {
                level.blockEvent(worldPosition, getBlockState().getBlock(), 1, 0);
                didPass = false;
            }
            return;
        }
        if (level.isClientSide) return;
        long before = power;
        float heat = temperature;
        power = BatteryEntity.chargeTEFromItems(items, 0, power, getMaxPower());
        if (kind == Kind.SOURCE) runSource();
        temperature = Math.min(KELVIN + 20, temperature + temp_passive_heating);
        if (!isCool()) {
            int cycles = Mth.ceil(Math.min(temperature - temperature_target, temp_change_max) / temp_change_per_mb);
            HbmFluidTank cold = coolantTanks[0], warm = coolantTanks[1];
            cycles = Math.min(cycles, Math.min(cold.getFill(), warm.getMaxFill() - warm.getFill()));
            cold.setFill(cold.getFill() - cycles);
            warm.setFill(warm.getFill() + cycles);
            temperature -= temp_change_per_mb * cycles;
            if (cycles > 0) setChanged();
        }
        if (before != power || heat != temperature) setChanged();
    }

    @Override public boolean triggerEvent(int id, int data) {
        if (kind != Kind.BEAMLINE || id != 1) return super.triggerEvent(id, data);
        light = 2;
        return true;
    }

    void runSource() {
        int steps = particle == null ? 1 : 1 + Mth.clamp(particle.momentum / 1000, 0, 9);
        for (int i = 0; i < steps; i++) {
            if (particle == null) {
                if (power >= kind.usage && !items.get(1).isEmpty() && !items.get(2).isEmpty()) tryRun();
                break;
            }
            state = PAState.RUNNING;
            steppy();
            debugSpeed = particle.momentum;
            if (particle.invalid) particle = null;
            setChanged();
        }
    }

    public void tryRun() {
        if (!isCool()) return;
        for (int i = 1; i <= 2; i++) if (items.get(i).hasCraftingRemainingItem() && !items.get(i + 2).isEmpty()) return;
        for (int i = 1; i <= 2; i++) if (items.get(i).hasCraftingRemainingItem()) items.set(i + 2, items.get(i).getCraftingRemainingItem());
        power -= kind.usage;
        particle = new Particle(this, worldPosition.relative(beam(), 5), beam(), items.get(1), items.get(2));
        items.set(1, ItemStack.EMPTY);
        items.set(2, ItemStack.EMPTY);
        setChanged();
    }

    public void steppy() {
        if (!level.hasChunkAt(particle.pos)) { state = PAState.PAUSE_UNLOADED; return; }
        PAEntity tile = PABlock.resolve(level, particle.pos);
        if (tile == null || tile.kind == Kind.SOURCE) { particle.crash(PAState.CRASH_DERAIL); return; }
        if (!tile.canParticleEnter(particle.dir, particle.pos)) { particle.crash(PAState.CRASH_CANNOT_ENTER); return; }
        tile.onEnter(particle, particle.dir);
        BlockPos exit = tile.getExitPos(particle);
        if (exit != null) particle.move(exit);
    }

    public boolean canParticleEnter(Direction direction, BlockPos pos) {
        if (kind == Kind.DIPOLE) return pos.getY() == worldPosition.getY() && (pos.getX() == worldPosition.getX() || pos.getZ() == worldPosition.getZ());
        return kind != Kind.SOURCE && direction == beam() && pos.equals(worldPosition.relative(beam(), -kind.length));
    }

    public BlockPos getExitPos(Particle p) {
        if (kind == Kind.DETECTOR || kind == Kind.SOURCE) return null;
        if (kind == Kind.DIPOLE) p.dir = getExitDir(p);
        return worldPosition.relative(kind == Kind.DIPOLE ? p.dir : beam(), kind.length + 1);
    }

    public static Direction ditToForgeDir(int dir) {
        return switch (dir) { case 1 -> Direction.EAST; case 2 -> Direction.SOUTH; case 3 -> Direction.WEST; default -> Direction.NORTH; };
    }
    public static String dirToName(int dir) { return ditToForgeDir(dir).getName(); }
    public static int nameToDir(String name) {
        for (int i = 0; i < 4; i++) if (dirToName(i).equals(name)) return i;
        return -1;
    }
    public Direction getExitDir(Particle p) {
        return ditToForgeDir(p.momentum < threshold ? dirLower : checkRedstone() ? dirRedstone : dirUpper);
    }
    public boolean checkRedstone() {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = worldPosition.relative(d);
            if (level.hasNeighborSignal(p.above(2)) || level.hasNeighborSignal(p.below(2))) return true;
        }
        return false;
    }
    public Coil coil() {
        if (kind.slots == 2) for (Coil c : Coil.values()) if (items.get(1).is(c.item.get())) return c;
        return null;
    }

    public void onEnter(Particle p, Direction direction) {
        if (kind == Kind.BEAMLINE) { p.addDistance(3); didPass = true; return; }
        if (kind == Kind.DETECTOR) { detect(p); return; }
        boolean inline = kind == Kind.DIPOLE && direction == getExitDir(p);
        Coil coil = coil();
        int mult = 1;
        if (coil != null && !inline) {
            if (p.momentum < coil.min) mult *= 10;
            if (kind == Kind.DIPOLE && p.distanceTraveled < coil.distance) mult *= 10;
        }
        if (!isCool()) p.crash(PAState.CRASH_NOCOOL);
        if (power < kind.usage * mult) p.crash(PAState.CRASH_NOPOWER);
        if (kind.slots == 2 && coil == null) p.crash(PAState.CRASH_NOCOIL);
        if (coil != null && !inline && coil.max < p.momentum) p.crash(PAState.CRASH_OVERSPEED);
        if (p.invalid) return;
        if (kind == Kind.DIPOLE && !inline) p.resetDistance();
        else p.addDistance(2 * kind.length + 1);
        if (kind == Kind.QUADRUPOLE) p.focus(focusGain);
        if (kind == Kind.RFC) {
            p.momentum += momentumGain;
            p.defocus(defocusGain);
        }
        power -= kind.usage * mult;
        setChanged();
    }

    private void detect(Particle p) {
        p.invalid = true;
        if (p.defocus > 0) { p.crash(PAState.CRASH_DEFOCUS); return; }
        if (power < kind.usage) { p.crash(PAState.CRASH_NOPOWER); return; }
        if (!isCool()) { p.crash(PAState.CRASH_NOCOOL); return; }
        power -= kind.usage;
        setChanged();
        Recipe recipe = Recipe.match(p);
        if (recipe == null) { p.crash(PAState.CRASH_NORECIPE); return; }
        if (p.momentum < recipe.momentum()) { p.crash(PAState.CRASH_UNDERSPEED); return; }
        ItemStack first = Recipe.stack(recipe.output1()), second = Recipe.stack(recipe.output2());
        if (checkSlot(first, 1, 3) && checkSlot(second, 2, 4)) {
            produce(first, 1);
            produce(second, 2);
        }
        // Legacy detector marks a matching collision successful even if the output slots were blocked.
        p.crash(PAState.SUCCESS);
    }

    public boolean checkSlot(ItemStack output, int containerSlot, int outputSlot) {
        if (output.isEmpty()) return true;
        ItemStack existing = items.get(outputSlot);
        if (!existing.isEmpty() && (!existing.is(output.getItem()) || existing.getCount() + output.getCount() > output.getMaxStackSize())) return false;
        return !output.hasCraftingRemainingItem() || items.get(containerSlot).is(output.getCraftingRemainingItem().getItem());
    }
    private void produce(ItemStack output, int index) {
        if (output.isEmpty()) return;
        if (output.hasCraftingRemainingItem()) items.get(index).shrink(1);
        if (items.get(index + 2).isEmpty()) items.set(index + 2, output);
        else items.get(index + 2).grow(output.getCount());
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (kind == Kind.BEAMLINE) { tag.putBoolean("window", window); return; }
        ContainerHelper.saveAllItems(tag, items);
        coolantTanks[0].writeToNBT(tag, "t0");
        coolantTanks[1].writeToNBT(tag, "t1");
        tag.putFloat("temperature", temperature);
        tag.putLong("power", power);
        if (particle != null) tag.put("particle", particle.save());
        if (kind == Kind.DIPOLE) {
            tag.putInt("dirLower", dirLower);
            tag.putInt("dirUpper", dirUpper);
            tag.putInt("dirRedstone", dirRedstone);
            tag.putInt("threshold", threshold);
        }
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        if (kind == Kind.BEAMLINE) { window = tag.getBoolean("window"); return; }
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
        coolantTanks[0].readFromNBT(tag, "t0");
        coolantTanks[1].readFromNBT(tag, "t1");
        temperature = tag.getFloat("temperature");
        power = tag.getLong("power");
        particle = tag.contains("particle") ? Particle.load(this, tag.getCompound("particle")) : null;
        dirLower = tag.getInt("dirLower");
        dirUpper = tag.getInt("dirUpper");
        dirRedstone = tag.getInt("dirRedstone");
        threshold = tag.getInt("threshold");
    }

    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) { return new PAMenu(id, inv, this); }
    @Override public int getContainerSize() { return items.size(); }
    @Override public int getMaxStackSize() { return kind == Kind.SOURCE ? 1 : WorldlyContainer.super.getMaxStackSize(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { setChanged(); return ContainerHelper.removeItem(items, slot, count); }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); setChanged(); }
    @Override public void clearContent() { items.clear(); setChanged(); }
    @Override public boolean stillValid(Player player) { return !isRemoved() && player.distanceToSqr(worldPosition.getCenter()) <= 64; }
    @Override public int[] getSlotsForFace(Direction side) {
        return switch (kind) { case SOURCE -> new int[]{3, 4}; case DETECTOR -> new int[]{1, 2, 3, 4}; default -> new int[0]; };
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == 1 || slot == 2; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == 3 || slot == 4; }
}
