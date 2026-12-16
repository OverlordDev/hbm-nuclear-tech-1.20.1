package com.hbm.port.block.machines5;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.api.fluid.trait.FT_Heatable;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.battery.BatteryEntity;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

final class MachineEntity extends BlockEntity implements IEnergyReceiver, IFluidStandardTransceiver, IFluidCopiable, IPersistentNBT {
    private static final int[] FRACTIONS = {40, 25, 20, 15};
    private static final String[] VACUUM_KEYS = {"input", "heavy", "reformate", "light", "gas"};
    private static final String[] TOWER_KEYS = {"water", "steam"};
    final MachineBlock machine;
    final boolean vacuum, geo;
    final SimpleContainer inventory;
    final HbmFluidTank[] tanks, receiving, sending;
    private final int[] layers = new int[10];
    private long fissureScanTime, power;
    private boolean dirty;
    int bufferedHeat, waterTimer, throughput, audioTime;
    boolean running, playing;
    float rotation;

    MachineEntity(BlockPos pos, BlockState state) {
        super(Machines5Registration.ENTITY.get(), pos, state);
        machine = (MachineBlock) state.getBlock();
        vacuum = state.is(Machines5Registration.VACUUM.get());
        geo = state.is(Machines5Registration.GEO.get());
        inventory = new SimpleContainer(vacuum ? 12 : 0);
        inventory.addListener(c -> setChanged());
        if (vacuum) tanks = new HbmFluidTank[]{new HbmFluidTank(HbmFluids.OIL, 64_000).withPressure(2),
                new HbmFluidTank(HbmFluids.HEAVYOIL_VACUUM, 24_000), new HbmFluidTank(HbmFluids.REFORMATE, 24_000),
                new HbmFluidTank(HbmFluids.LIGHTOIL_VACUUM, 24_000), new HbmFluidTank(HbmFluids.SOURGAS, 24_000)};
        else if (geo) tanks = new HbmFluidTank[]{new HbmFluidTank(HbmFluids.OIL, 24_000), new HbmFluidTank(HbmFluids.HOTOIL, 24_000)};
        else if (machine.height == 1) tanks = HbmFluidTank.EMPTY_ARRAY;
        else {
            int capacity = machine.radius == 4 ? 10_000 : 1_000;
            tanks = new HbmFluidTank[]{new HbmFluidTank(HbmFluids.SPENTSTEAM, capacity), new HbmFluidTank(HbmFluids.WATER, capacity)};
        }
        receiving = tanks.length == 0 ? tanks : new HbmFluidTank[]{tanks[0]};
        sending = tanks.length == 0 ? tanks : Arrays.copyOfRange(tanks, 1, tanks.length);
    }

    @Override public boolean isLoaded() { return level != null && !isRemoved() && level.hasChunkAt(worldPosition); }
    @Override public boolean canConnect(Direction side) { return vacuum && side != null && side != Direction.DOWN; }
    @Override public boolean canConnect(HbmFluid fluid, Direction side) {
        if (vacuum) return canConnect(side);
        return side != null && tanks.length > 0 && (!geo || side.getAxis().isHorizontal());
    }
    @Override public long getPower() { return power; }
    @Override public long getMaxPower() { return vacuum ? 1_000_000 : 0; }
    @Override public void setPower(long value) {
        power = Math.max(0, Math.min(value, getMaxPower()));
        setChanged();
    }
    @Override public HbmFluidTank[] getAllTanks() { return tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return receiving; }
    @Override public HbmFluidTank[] getSendingTanks() { return sending; }

    /// COPY TOOL ///

    /** Only the vacuum distiller and the hephaestus were copiable in the original. */
    private boolean copiableKind() { return vacuum || geo; }

    @Override public int[] getFluidIDToCopy() {
        return copiableKind() ? IFluidCopiable.super.getFluidIDToCopy() : new int[0];
    }

    @Override public HbmFluidTank getTankToPaste() {
        return copiableKind() ? IFluidCopiable.super.getTankToPaste() : null;
    }

    @Override public CompoundTag getSettings(Level level, BlockPos pos) {
        return copiableKind() ? IFluidCopiable.super.getSettings(level, pos) : null;
    }
    @Override public long transferFluid(HbmFluid type, int pressure, long amount) {
        long left = IFluidStandardTransceiver.super.transferFluid(type, pressure, amount);
        if (left != amount) setChanged();
        return left;
    }
    @Override public void useUpFluid(HbmFluid type, int pressure, long amount) {
        IFluidStandardTransceiver.super.useUpFluid(type, pressure, amount);
        if (amount > 0) setChanged();
    }

    @Override public void setChanged() {
        dirty = true;
        super.setChanged();
    }

    void tick() {
        if (vacuum) processRefinery();
        else if (geo) {
            long time = level.getGameTime();
            scan(time);
            heatFluid();
        } else if (tanks.length > 0) condense();
        if (dirty) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            dirty = false;
        }
    }

    void condense() {
        if (waterTimer > 0) waterTimer--;
        throughput = Math.min(tanks[0].getFill(), tanks[1].getMaxFill() - tanks[1].getFill());
        if (throughput == 0) return;
        tanks[0].setFill(tanks[0].getFill() - throughput);
        tanks[1].setFill(tanks[1].getFill() + throughput);
        waterTimer = 20;
        setChanged();
    }

    private NonNullList<ItemStack> slots() {
        var slots = NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < slots.size(); i++) slots.set(i, inventory.getItem(i));
        return slots;
    }

    private void processRefinery() {
        var slots = slots();
        long charged = BatteryEntity.chargeTEFromItems(slots, 0, power, getMaxPower());
        if (charged != power) setPower(charged);
        if (slots.get(11).getItem() instanceof ItemFluidIdentifier) select(0, ItemFluidIdentifier.getPrimary(slots.get(11)));
        if (FluidContainerSlots.drainInto(tanks[0], slots, 1, 2)) setChanged();
        boolean previous = running;
        running = refine();
        if (previous != running) dirty = true;
        for (int i = 1; i < 5; i++) {
            if (FluidContainerSlots.fillFrom(tanks[i], slots, 2 * i + 1, 2 * i + 2)) setChanged();
        }
        for (int i = 0; i < slots.size(); i++) if (slots.get(i) != inventory.getItem(i)) inventory.setItem(i, slots.get(i));
    }

    private void select(int i, HbmFluid type) {
        if (tanks[i].getTankType() == type) return;
        tanks[i].setTankType(type);
        setChanged();
    }

    boolean refine() {
        var input = tanks[0].getTankType();
        if (input != HbmFluids.OIL && input != HbmFluids.OIL_DS) {
            for (int i = 1; i < 5; i++) select(i, HbmFluids.NONE);
            return false;
        }
        select(1, HbmFluids.HEAVYOIL_VACUUM);
        select(2, HbmFluids.REFORMATE);
        select(3, HbmFluids.LIGHTOIL_VACUUM);
        select(4, input == HbmFluids.OIL ? HbmFluids.SOURGAS : HbmFluids.REFORMGAS);
        if (power < 10_000 || tanks[0].getFill() < 100) return false;
        for (int i = 0; i < 4; i++) if (sending[i].getFill() + FRACTIONS[i] > sending[i].getMaxFill()) return false;
        power -= 10_000;
        tanks[0].setFill(tanks[0].getFill() - 100);
        for (int i = 0; i < 4; i++) sending[i].setFill(sending[i].getFill() + FRACTIONS[i]);
        setChanged();
        return true;
    }

    void scan(long time) {
        int index = (int) (time % 10);
        int y = worldPosition.getY() - 1 - index;
        layers[index] = 0;
        if (y >= 0) {
            var pos = new BlockPos.MutableBlockPos();
            for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
                var block = level.getBlockState(pos.set(worldPosition.getX() + x, y, worldPosition.getZ() + z)).getBlock();
                if (block == Blocks.LAVA) layers[index] += 5;
                else if (!block.defaultBlockState().isAir()) {
                    var key = ForgeRegistries.BLOCKS.getKey(block);
                    if (key == null || !key.getNamespace().equals("hbm")) continue;
                    switch (key.getPath()) {
                        case "volcanic_lava_block", "rad_lava_block" -> layers[index] += 150;
                        case "ore_volcano" -> {
                            fissureScanTime = time;
                            layers[index] += 300;
                        }
                    }
                }
            }
        }
        int heat = 0;
        for (int layer : layers) heat += layer;
        if (time - fissureScanTime < 20) heat *= 3;
        if (bufferedHeat != heat) dirty = true;
        bufferedHeat = heat;
    }

    void heatFluid() {
        var input = tanks[0].getTankType();
        var trait = input.getTrait(FT_Heatable.class);
        var step = trait != null && trait.getEfficiency(FT_Heatable.HeatingType.HEATEXCHANGER) > 0 ? trait.getFirstStep() : null;
        // These two original steps are missing from the shared fluid catalog.
        if (trait == null && input == HbmFluids.CRACKOIL) step = new FT_Heatable.HeatingStep(1, 10, HbmFluids.HOTCRACKOIL, 1);
        if (trait == null && input == HbmFluids.BLOOD) step = new FT_Heatable.HeatingStep(1, 500, HbmFluids.BLOOD_HOT, 1);
        if (step == null) {
            select(0, HbmFluids.NONE);
            select(1, HbmFluids.NONE);
            return;
        }
        select(1, step.typeProduced);
        int ops = Math.min(bufferedHeat / step.heatReq, Math.min(tanks[0].getFill() / step.amountReq,
                (tanks[1].getMaxFill() - tanks[1].getFill()) / step.amountProduced));
        if (ops == 0) return;
        tanks[0].setFill(tanks[0].getFill() - step.amountReq * ops);
        tanks[1].setFill(tanks[1].getFill() + step.amountProduced * ops);
        setChanged();
    }

    /// PERSISTENT ITEM NBT ///

    /**
     * {@code TileEntityMachineVacuumDistill.writeNBT} (vacuum kind only): the five tanks
     * under numeric keys, nothing carried while all five are empty.
     */
    @Override public void writePersistentNBT(CompoundTag nbt) {
        if (!vacuum) return;
        boolean empty = true;
        for (HbmFluidTank tank : tanks) if (tank.getFill() > 0) empty = false;
        if (empty) return;
        CompoundTag data = new CompoundTag();
        for (int i = 0; i < tanks.length; i++) tanks[i].writeToNBT(data, Integer.toString(i));
        nbt.put(NBT_PERSISTENT_KEY, data);
    }

    @Override public void readPersistentNBT(CompoundTag nbt) {
        if (!vacuum) return;
        CompoundTag data = nbt.getCompound(NBT_PERSISTENT_KEY);
        readTanks(data);
        setChanged();
    }

    void writeTanks(CompoundTag tag) {
        for (int i = 0; i < tanks.length; i++) tanks[i].writeToNBT(tag, Integer.toString(i));
    }
    void readTanks(CompoundTag tag) {
        for (int i = 0; i < tanks.length; i++) tanks[i].readFromNBT(tag, Integer.toString(i));
    }
    private String tankKey(int index) {
        return vacuum ? VACUUM_KEYS[index] : geo ? Integer.toString(index) : TOWER_KEYS[index];
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < tanks.length; i++) tanks[i].writeToNBT(tag, tankKey(i));
        if (vacuum) {
            tag.putLong("power", power);
            ContainerHelper.saveAllItems(tag, slots());
        }
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < tanks.length; i++) tanks[i].readFromNBT(tag, tankKey(i));
        if (vacuum) {
            power = tag.getLong("power");
            var slots = NonNullList.withSize(12, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag, slots);
            for (int i = 0; i < 12; i++) inventory.setItem(i, slots.get(i));
        }
    }
    @Override public CompoundTag getUpdateTag() {
        var tag = new CompoundTag();
        writeTanks(tag);
        tag.putLong("power", power);
        tag.putBoolean("running", running);
        tag.putInt("heat", bufferedHeat);
        tag.putInt("timer", waterTimer);
        return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void handleUpdateTag(CompoundTag tag) {
        readTanks(tag);
        power = tag.getLong("power");
        running = tag.getBoolean("running");
        bufferedHeat = tag.getInt("heat");
        waterTimer = tag.getInt("timer");
    }
    @Override public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet) {
        handleUpdateTag(packet.getTag());
    }
    @Override public AABB getRenderBoundingBox() {
        int r = geo ? 3 : machine.radius;
        return new AABB(worldPosition.offset(-r, 0, -r), worldPosition.offset(r + 1, machine.radius == 2 ? 20 : machine.height, r + 1));
    }
}
