package com.hbm.port.block.dfc;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.block.dfc.DfcRegistration.Role;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

abstract class DfcEntity extends BlockEntity implements MenuProvider {
    final Role role;
    final SimpleContainer inventory;
    final HbmFluidTank[] tanks;
    long power, joules, prev;
    int beam, watts;
    boolean isOn;

    static DfcEntity create(Role role, BlockPos pos, BlockState state) {
        return switch (role) {
            case CORE -> new DfcCore(pos, state);
            case EMITTER -> new DfcLaser.Emitter(pos, state);
            case RECEIVER -> new DfcLaser.Receiver(pos, state);
            case INJECTOR -> new Injector(pos, state);
            case STABILIZER -> new Stabilizer(pos, state);
        };
    }

    DfcEntity(Role role, BlockPos pos, BlockState state, HbmFluidTank... tanks) {
        super(role.type.get(), pos, state);
        this.role = role;
        this.tanks = tanks;
        inventory = new SimpleContainer(role.slots);
        inventory.addListener(c -> setChanged());
    }

    static HbmFluidTank[] fuels() {
        return new HbmFluidTank[]{new HbmFluidTank(HbmFluids.DEUTERIUM, 128000), new HbmFluidTank(HbmFluids.TRITIUM, 128000)};
    }

    abstract void tick();
    private CompoundTag lastVisual;

    void serverTick() {
        tick();
        if (isRemoved() || role == Role.RECEIVER) return;
        CompoundTag visual = getUpdateTag();
        if (!visual.equals(lastVisual)) {
            lastVisual = visual;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("beam", beam);
        if (this instanceof DfcCore core) {
            tag.putInt("heat", core.lastHeat);
            tag.putInt("color", core.color);
            tag.putBoolean("meltdown", core.meltdownTick);
        }
        if (tanks.length == 2) for (int i = 0; i < 2; i++) tanks[i].writeToNBT(tag, key(i));
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        beam = tag.getInt("beam");
        if (this instanceof DfcCore core) {
            core.lastHeat = tag.getInt("heat");
            core.color = tag.getInt("color");
            core.meltdownTick = tag.getBoolean("meltdown");
        }
        if (tanks.length == 2) for (int i = 0; i < 2; i++) tanks[i].readFromNBT(tag, key(i));
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) handleUpdateTag(packet.getTag());
    }
    @Override public AABB getRenderBoundingBox() {
        return role == Role.CORE ? new AABB(worldPosition).inflate(4) : INFINITE_EXTENT_AABB;
    }
    Direction facing() { return getBlockState().getValue(BlockStateProperties.FACING); }
    public boolean isLoaded() { return level != null && !isRemoved() && level.hasChunkAt(worldPosition); }
    public long getPower() { return power; }
    public void setPower(long value) { power = value; setChanged(); }
    public HbmFluidTank[] getAllTanks() { return tanks; }
    public HbmFluidTank[] getReceivingTanks() { return tanks; }
    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public DfcMenu createMenu(int id, Inventory inv, Player player) { return new DfcMenu(id, inv, role, this); }

    DfcCore target() {
        beam = 0;
        for (int i = 1; i <= 15; i++) {
            BlockPos pos = worldPosition.relative(facing(), i);
            if (level.getBlockEntity(pos) instanceof DfcCore core) {
                beam = i;
                return core;
            }
            if (!level.isEmptyBlock(pos)) break;
        }
        return null;
    }

    private String key(int i) { return tanks.length == 1 ? "tank" : "fuel" + (i + 1); }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        NonNullList<ItemStack> items = NonNullList.withSize(role.slots, ItemStack.EMPTY);
        for (int i = 0; i < role.slots; i++) items.set(i, inventory.getItem(i));
        ContainerHelper.saveAllItems(tag, items, false);
        for (int i = 0; i < tanks.length; i++) tanks[i].writeToNBT(tag, key(i));
        if (role != Role.CORE && role != Role.INJECTOR) tag.putLong("power", power);
        if (role == Role.EMITTER || role == Role.STABILIZER) tag.putInt("watts", watts);
        if (this instanceof DfcLaser) tag.putLong("joules", joules);
        if (role == Role.EMITTER) {
            tag.putLong("prev", prev);
            tag.putBoolean("isOn", isOn);
        }
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        NonNullList<ItemStack> items = NonNullList.withSize(role.slots, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        for (int i = 0; i < role.slots; i++) inventory.setItem(i, items.get(i));
        for (int i = 0; i < tanks.length; i++) tanks[i].readFromNBT(tag, key(i));
        power = tag.getLong("power");
        watts = tag.getInt("watts");
        joules = tag.getLong("joules");
        prev = tag.getLong("prev");
        isOn = tag.getBoolean("isOn");
    }

    static final class Injector extends DfcEntity implements IFluidStandardReceiver {
        Injector(BlockPos pos, BlockState state) { super(Role.INJECTOR, pos, state, fuels()); }

        @Override void tick() {
            for (int i = 0; i < 2; i++) {
                ItemStack input = inventory.getItem(i * 2);
                if (!(input.getItem() instanceof ItemFluidIdentifier) || !inventory.getItem(i * 2 + 1).isEmpty()) continue;
                HbmFluid type = ItemFluidIdentifier.getPrimary(input);
                if (type != tanks[i].getTankType()) {
                    tanks[i].setTankType(type);
                    inventory.setItem(i * 2 + 1, inventory.removeItemNoUpdate(i * 2));
                }
            }
            DfcCore core = target();
            if (core != null) {
                for (int i = 0; i < 2; i++) {
                    HbmFluidTank to = core.tanks[i], from = tanks[i];
                    if (to.getFill() == 0) to.setTankType(from.getTankType());
                    if (to.getTankType() != from.getTankType()) continue;
                    int amount = Math.min(from.getFill(), to.getMaxFill() - to.getFill());
                    from.setFill(from.getFill() - amount);
                    to.setFill(to.getFill() + amount);
                    core.setChanged();
                }
            }
            setChanged();
        }
    }

    static final class Stabilizer extends DfcEntity implements IEnergyReceiver {
        static final long LENS_LIMIT = 432000000L;
        Stabilizer(BlockPos pos, BlockState state) { super(Role.STABILIZER, pos, state); }
        @Override public long getMaxPower() { return 2500000000L; }

        @Override void tick() {
            watts = Mth.clamp(watts, 1, 100);
            int demand = (int) Math.pow(watts, 4);
            beam = 0;
            ItemStack lens = inventory.getItem(0);
            if (power < demand || !lens.is(DfcRegistration.PARTS.get("ams_lens").get())) return;
            long damage = lens.getOrCreateTag().getLong("damage");
            if (damage >= LENS_LIMIT) return;
            DfcCore core = target();
            if (core == null) return;
            core.field = Math.max(core.field, watts);
            core.setChanged();
            setPower(power - demand);
            if (damage + watts >= LENS_LIMIT) inventory.setItem(0, ItemStack.EMPTY);
            else lens.getOrCreateTag().putLong("damage", damage + watts);
        }
    }
}
